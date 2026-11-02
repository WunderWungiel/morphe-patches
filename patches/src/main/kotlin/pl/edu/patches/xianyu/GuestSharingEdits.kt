package pl.edu.patches.xianyu

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.BuilderOffsetInstruction
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction20t
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction31c
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableStringReference

internal object GuestSharingEdits {
    const val routeClass = "Lcom/taobao/idlefish/router/interrupter/pre/NavInterrupterFunShare;"
    const val activityClass = "Lcom/taobao/idlefish/preinstall/glue/weex/activity/FunShareActivity;"
    val originalUrls = listOf(
        "https://h5.wapa.goofish.com/wow/moyu/test/stable/moyu-project/idle-moyu-share/pages/share?kun=true&needLogin=true&wh_ttid=native&opaque=false",
        "https://h5.m.goofish.com/wow/moyu/moyu-project/idle-moyu-share/pages/share?kun=true&needLogin=true&wh_ttid=native&opaque=false",
    )

    fun apply(route: MutableClass, activity: MutableClass) {
        requireTarget(route.type == routeClass && activity.type == activityClass)
        val routing = method(route, "checkInterrupt", listOf(
            "Landroid/content/Context;", "Ljava/lang/String;",
            "Lcom/taobao/idlefish/protocol/nav/IRouteRequest;",
        ), "Z")
        val startup = method(activity, "onCreate", listOf("Landroid/os/Bundle;"), "V")
        val routeBody = routing.implementation ?: throw PatchException("Missing share route body.")
        val startupBody = startup.implementation ?: throw PatchException("Missing share activity body.")

        // Resolve every edit first, so a missing fallback gate cannot leave half of the change.
        val urlEdits = originalUrls.map { url ->
            val index = routeBody.instructions.indices.singleOrNull { i ->
                val instruction = routeBody.instructions[i]
                instruction.opcode in setOf(Opcode.CONST_STRING, Opcode.CONST_STRING_JUMBO) &&
                    ((instruction as? ReferenceInstruction)?.reference as? StringReference)?.string == url
            } ?: throw PatchException("Missing or ambiguous share page URL.")
            val register = (routeBody.instructions[index] as OneRegisterInstruction).registerA
            index to BuilderInstruction31c(Opcode.CONST_STRING_JUMBO, register,
                ImmutableStringReference(url.replace("needLogin=true", "needLogin=false")))
        }
        val check = startupBody.instructions.indices.singleOrNull { i ->
            val reference = (startupBody.instructions[i] as? ReferenceInstruction)?.reference as? MethodReference
            reference?.definingClass == "Lcom/taobao/idlefish/protocol/login/LoginInfo;" &&
                reference.name == "isLogin" && reference.parameterTypes.isEmpty() && reference.returnType == "Z"
        } ?: throw PatchException("Missing or ambiguous share activity login check.")
        requireTarget(startupBody.instructions.getOrNull(check + 1)?.opcode == Opcode.MOVE_RESULT)
        val branch = startupBody.instructions.getOrNull(check + 2) as? BuilderOffsetInstruction
            ?: throw PatchException("Missing share activity branch.")
        requireTarget(branch.opcode == Opcode.IF_NEZ)
        val checkedRegister = (startupBody.instructions[check + 1] as OneRegisterInstruction).registerA
        requireTarget((branch as OneRegisterInstruction).registerA == checkedRegister)
        // The original true branch exits after setup. Do not skip superclass initialization or
        // leave the guest's login()/finish() pair executing after hiding its dialog.
        requireTarget(branch.target.location.instruction?.opcode == Opcode.RETURN_VOID)
        requireTarget(startupBody.instructions.count { instruction ->
            val reference = (instruction as? ReferenceInstruction)?.reference as? MethodReference
            reference?.definingClass == "Lcom/taobao/idlefish/protocol/login/LoginOperation;" && reference.name == "login"
        } == 1)

        urlEdits.forEach { (index, replacement) -> routeBody.replaceInstruction(index, replacement) }
        startupBody.replaceInstruction(check + 2, BuilderInstruction20t(Opcode.GOTO_16, branch.target))
    }

    private fun method(type: MutableClass, name: String, parameters: List<String>, returns: String): MutableMethod =
        type.methods.singleOrNull {
            it.name == name && it.parameterTypes.map(CharSequence::toString) == parameters && it.returnType == returns
        } ?: throw PatchException("Missing or ambiguous share method: ${type.type}->$name")

    private fun requireTarget(condition: Boolean) {
        if (!condition) throw PatchException("Unexpected Xianyu sharing control flow; no edits were applied.")
    }
}
