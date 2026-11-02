package io.github.wunderwungiel.patches.xianyu

import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.BuilderInstruction
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction35c
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction3rc
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.Instruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference

/** Resolves whether a class derives from a framework text or view class, using the app's own class graph. */
internal class ClassHierarchy(private val superclassOf: (String) -> String?) {
    fun isTextView(type: String) = reaches(type) { it in textViewFramework }

    fun isView(type: String) = reaches(type) {
        (it.startsWith("Landroid/widget/") || it.startsWith("Landroid/view/")) &&
            !it.startsWith("Landroid/view/accessibility/")
    }

    // Walks upwards until a class outside the app (no superclass found) decides the answer.
    private fun reaches(start: String, framework: (String) -> Boolean): Boolean {
        var current: String? = start
        repeat(64) {
            val type = current ?: return false
            if (framework(type)) return true
            current = superclassOf(type)
        }
        return false
    }

    private companion object {
        val textViewFramework = setOf(
            "Landroid/widget/TextView;", "Landroid/widget/Button;", "Landroid/widget/EditText;",
            "Landroid/widget/CheckBox;", "Landroid/widget/RadioButton;", "Landroid/widget/ToggleButton;",
            "Landroid/widget/Switch;", "Landroid/widget/CompoundButton;", "Landroid/widget/CheckedTextView;",
            "Landroid/widget/AutoCompleteTextView;", "Landroid/widget/MultiAutoCompleteTextView;",
            "Landroid/widget/TextClock;", "Landroid/widget/Chronometer;",
        )
    }
}

/**
 * Redirects calls that put text on screen to [helperClass], which translates plain strings first.
 * Each rewritten instruction keeps its registers and position, so control flow and other code are untouched.
 */
internal object TextSinkEdits {
    const val helperClass = "Lio/github/wunderwungiel/patches/xianyu/runtime/TextSinks;"
    const val runtimePackage = "Lio/github/wunderwungiel/patches/xianyu/runtime/"

    private const val CS = "Ljava/lang/CharSequence;"
    private const val TEXT_VIEW = "Landroid/widget/TextView;"
    private const val BUFFER_TYPE = "Landroid/widget/TextView\$BufferType;"
    private const val VIEW = "Landroid/view/View;"
    private const val TOAST = "Landroid/widget/Toast;"
    private const val CONTEXT = "Landroid/content/Context;"

    private enum class Owner { TEXT_VIEW, VIEW, EXACT_TOAST, STATIC_TOAST }

    private class Rule(
        val owner: Owner,
        val name: String,
        val params: List<String>,
        val returns: String,
        val helperName: String,
        val helperParams: List<String>,
    )

    private val rules = listOf(
        Rule(Owner.TEXT_VIEW, "setText", listOf(CS), "V", "setText", listOf(TEXT_VIEW, CS)),
        Rule(Owner.TEXT_VIEW, "setText", listOf(CS, BUFFER_TYPE), "V", "setText", listOf(TEXT_VIEW, CS, BUFFER_TYPE)),
        Rule(Owner.TEXT_VIEW, "setHint", listOf(CS), "V", "setHint", listOf(TEXT_VIEW, CS)),
        Rule(Owner.VIEW, "setContentDescription", listOf(CS), "V", "setContentDescription", listOf(VIEW, CS)),
        Rule(Owner.EXACT_TOAST, "setText", listOf(CS), "V", "setToastText", listOf(TOAST, CS)),
        Rule(Owner.STATIC_TOAST, "makeText", listOf(CONTEXT, CS, "I"), TOAST, "makeText", listOf(CONTEXT, CS, "I")),
    )

    /** Returns how many call sites were redirected in [type]. Runtime helper classes are never touched. */
    fun apply(type: MutableClass, hierarchy: ClassHierarchy): Int {
        if (type.type.startsWith(runtimePackage)) return 0
        var rewritten = 0
        for (method in type.methods) {
            val body = method.implementation ?: continue
            for (index in body.instructions.indices) {
                val instruction = body.instructions[index]
                val (rule, reference) = ruleFor(instruction, hierarchy) ?: continue
                body.replaceInstruction(index, redirect(rule, instruction, reference))
                rewritten++
            }
        }
        return rewritten
    }

    /** Read-only check, so classes with nothing to change are never copied into the output. */
    fun hasSink(definition: ClassDef, hierarchy: ClassHierarchy): Boolean =
        !definition.type.startsWith(runtimePackage) && definition.methods.any { method ->
            method.implementation?.instructions?.any { ruleFor(it, hierarchy) != null } == true
        }

    private fun ruleFor(instruction: Instruction, hierarchy: ClassHierarchy): Pair<Rule, MethodReference>? {
        val reference = (instruction as? ReferenceInstruction)?.reference as? MethodReference ?: return null
        val rule = rules.firstOrNull { matches(it, instruction, reference, hierarchy) } ?: return null
        return rule to reference
    }

    /** Cheap name/prototype pre-check without class lookups. */
    fun mayContainSink(instruction: Instruction): Boolean {
        val reference = (instruction as? ReferenceInstruction)?.reference as? MethodReference ?: return false
        return rules.any { it.name == reference.name && it.params == reference.parameterTypes.map(CharSequence::toString) }
    }

    private fun matches(rule: Rule, instruction: Instruction, reference: MethodReference, hierarchy: ClassHierarchy): Boolean {
        if (reference.name != rule.name || reference.returnType != rule.returns ||
            reference.parameterTypes.map(CharSequence::toString) != rule.params) return false
        val opcode = instruction.opcode
        val virtualCall = opcode == Opcode.INVOKE_VIRTUAL || opcode == Opcode.INVOKE_VIRTUAL_RANGE
        val staticCall = opcode == Opcode.INVOKE_STATIC || opcode == Opcode.INVOKE_STATIC_RANGE
        val owner = reference.definingClass
        return when (rule.owner) {
            Owner.TEXT_VIEW -> virtualCall && hierarchy.isTextView(owner)
            Owner.VIEW -> virtualCall && hierarchy.isView(owner)
            Owner.EXACT_TOAST -> virtualCall && owner == TOAST
            Owner.STATIC_TOAST -> staticCall && owner == TOAST
        }
    }

    private fun redirect(rule: Rule, instruction: Instruction, original: MethodReference): BuilderInstruction {
        val target = ImmutableMethodReference(
            helperClass, rule.helperName, rule.helperParams,
            if (rule.owner == Owner.STATIC_TOAST) TOAST else original.returnType,
        )
        return when (instruction) {
            is FiveRegisterInstruction -> BuilderInstruction35c(
                Opcode.INVOKE_STATIC, instruction.registerCount, instruction.registerC, instruction.registerD,
                instruction.registerE, instruction.registerF, instruction.registerG, target,
            )
            is RegisterRangeInstruction -> BuilderInstruction3rc(
                Opcode.INVOKE_STATIC_RANGE, instruction.startRegister, instruction.registerCount, target,
            )
            else -> error("Unexpected invoke format ${instruction.opcode}")
        }
    }
}
