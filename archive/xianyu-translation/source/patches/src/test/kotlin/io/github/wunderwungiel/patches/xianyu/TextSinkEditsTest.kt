package io.github.wunderwungiel.patches.xianyu

import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.Instruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.immutable.ImmutableClassDef
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodImplementation
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodParameter
import com.android.tools.smali.dexlib2.immutable.instruction.*
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TextSinkEditsTest {
    private val cs = "Ljava/lang/CharSequence;"
    private val customText = "Lcom/example/FishText;"
    private val notAView = "Lcom/example/Formatter;"
    private val graph = mapOf(
        customText to "Landroid/widget/TextView;",
        "Lcom/example/Deeper;" to customText,
        notAView to "Ljava/lang/Object;",
    )
    private val hierarchy = ClassHierarchy { graph[it] }

    private fun ref(owner: String, name: String, params: List<String>, returns: String = "V") =
        ImmutableMethodReference(owner, name, params, returns)

    private fun call(opcode: Opcode, reference: ImmutableMethodReference, vararg registers: Int): Instruction {
        val padded = registers.toList() + List(5 - registers.size) { 0 }
        return ImmutableInstruction35c(opcode, registers.size, padded[0], padded[1], padded[2], padded[3], padded[4], reference)
    }

    private fun cls(name: String, vararg body: Instruction) = MutableClass(ImmutableClassDef(
        name, 1, "Ljava/lang/Object;", emptyList(), null, emptySet(), emptyList(),
        listOf<Method>(ImmutableMethod(name, "run", listOf(ImmutableMethodParameter("Ljava/lang/Object;", emptySet(), null)),
            "V", 1, emptySet(), emptySet(), ImmutableMethodImplementation(6, body.toList() + ImmutableInstruction10x(Opcode.RETURN_VOID),
                emptyList(), emptyList()))),
    ))

    private fun instructions(type: MutableClass) = type.methods.single().implementation!!.instructions.toList()

    private fun target(instruction: Instruction) = (instruction as ReferenceInstruction).reference as MethodReference

    @Test
    fun `text view calls on framework and subclassed owners are redirected with the same registers`() {
        val type = cls("Lcom/example/Screen;",
            call(Opcode.INVOKE_VIRTUAL, ref("Landroid/widget/TextView;", "setText", listOf(cs)), 1, 2),
            call(Opcode.INVOKE_VIRTUAL, ref(customText, "setText", listOf(cs)), 3, 4),
            call(Opcode.INVOKE_VIRTUAL, ref("Lcom/example/Deeper;", "setHint", listOf(cs)), 3, 4),
            call(Opcode.INVOKE_VIRTUAL, ref("Landroid/widget/Button;", "setText", listOf(cs, "Landroid/widget/TextView\$BufferType;")), 1, 2, 3),
        )
        assertEquals(4, TextSinkEdits.apply(type, hierarchy))
        val body = instructions(type)
        body.take(4).forEach {
            assertEquals(Opcode.INVOKE_STATIC, it.opcode)
            assertEquals(TextSinkEdits.helperClass, target(it).definingClass)
        }
        assertEquals(listOf("setText", "setText", "setHint", "setText"), body.take(4).map { target(it).name })
        assertEquals(listOf("Landroid/widget/TextView;", cs), target(body[0]).parameterTypes.map(CharSequence::toString))
        assertEquals(listOf(3, 4), (body[1] as FiveRegisterInstruction).let { listOf(it.registerC, it.registerD) })
        assertEquals(3, (body[3] as FiveRegisterInstruction).registerCount)
        assertEquals(Opcode.RETURN_VOID, body[4].opcode)
    }

    @Test
    fun `range invokes become static range invokes`() {
        val type = cls("Lcom/example/Screen;", ImmutableInstruction3rc(Opcode.INVOKE_VIRTUAL_RANGE, 2, 2,
            ref("Landroid/widget/TextView;", "setText", listOf(cs))))
        assertEquals(1, TextSinkEdits.apply(type, hierarchy))
        val rewritten = instructions(type).first()
        assertEquals(Opcode.INVOKE_STATIC_RANGE, rewritten.opcode)
        assertEquals(2, (rewritten as RegisterRangeInstruction).startRegister)
        assertEquals(2, rewritten.registerCount)
    }

    @Test
    fun `unrelated setText methods super calls and non-text owners are left alone`() {
        val before = listOf(
            call(Opcode.INVOKE_VIRTUAL, ref(notAView, "setText", listOf(cs)), 1, 2),
            call(Opcode.INVOKE_SUPER, ref("Landroid/widget/TextView;", "setText", listOf(cs)), 1, 2),
            call(Opcode.INVOKE_VIRTUAL, ref("Landroid/widget/TextView;", "setText", listOf("I")), 1, 2),
            call(Opcode.INVOKE_VIRTUAL, ref("Landroid/widget/TextView;", "getText", emptyList(), cs), 1),
            call(Opcode.INVOKE_VIRTUAL, ref("Landroid/view/accessibility/AccessibilityNodeInfo;", "setContentDescription", listOf(cs)), 1, 2),
            call(Opcode.INVOKE_STATIC, ref("Landroid/widget/TextView;", "setText", listOf(cs)), 1, 2),
        )
        val type = cls("Lcom/example/Screen;", *before.toTypedArray())
        val snapshot = instructions(type)
        assertEquals(before.size + 1, snapshot.size)
        assertEquals(0, TextSinkEdits.apply(type, hierarchy))
        assertEquals(snapshot, instructions(type))
        assertTrue(snapshot.dropLast(1).none { target(it).definingClass == TextSinkEdits.helperClass })
    }

    @Test
    fun `view content descriptions and toasts are redirected`() {
        val type = cls("Lcom/example/Screen;",
            call(Opcode.INVOKE_VIRTUAL, ref("Landroid/widget/ImageView;", "setContentDescription", listOf(cs)), 1, 2),
            call(Opcode.INVOKE_STATIC, ref("Landroid/widget/Toast;", "makeText",
                listOf("Landroid/content/Context;", cs, "I"), "Landroid/widget/Toast;"), 1, 2, 3),
            call(Opcode.INVOKE_VIRTUAL, ref("Landroid/widget/Toast;", "setText", listOf(cs)), 1, 2),
        )
        assertEquals(3, TextSinkEdits.apply(type, hierarchy))
        val body = instructions(type)
        assertEquals(listOf("setContentDescription", "makeText", "setToastText"), body.take(3).map { target(it).name })
        assertEquals("Landroid/widget/Toast;", target(body[1]).returnType)
    }

    @Test
    fun `runtime helper classes are never rewritten and a second pass changes nothing`() {
        val sink = call(Opcode.INVOKE_VIRTUAL, ref("Landroid/widget/TextView;", "setText", listOf(cs)), 1, 2)
        val helper = cls(TextSinkEdits.runtimePackage + "TextSinks;", sink)
        assertEquals(0, TextSinkEdits.apply(helper, hierarchy))
        assertEquals(Opcode.INVOKE_VIRTUAL, instructions(helper).first().opcode)
        val type = cls("Lcom/example/Screen;", sink)
        assertEquals(1, TextSinkEdits.apply(type, hierarchy))
        assertEquals(0, TextSinkEdits.apply(type, hierarchy))
    }

    @Test
    fun `class hierarchy recognises only text and view derived classes`() {
        assertTrue(hierarchy.isTextView("Lcom/example/Deeper;"))
        assertTrue(hierarchy.isView("Lcom/example/Deeper;"))
        assertFalse(hierarchy.isTextView(notAView))
        assertFalse(hierarchy.isView("Landroid/view/accessibility/AccessibilityNodeInfo;"))
        assertFalse(hierarchy.isTextView("Landroid/widget/ImageView;"))
    }
}
