package io.github.wunderwungiel.patches.xianyu

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction11x
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21t
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction35c
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference

internal object GuestSharingEdits {
    const val helperClass = "Lio/github/wunderwungiel/patches/xianyu/runtime/LocalItemShare;"
    const val routeClass = "Lcom/taobao/idlefish/router/interrupter/pre/NavInterrupterFunShare;"
    const val activityClass = "Lcom/taobao/idlefish/preinstall/glue/weex/activity/FunShareActivity;"
    val originalUrls = listOf(
        "https://h5.wapa.goofish.com/wow/moyu/test/stable/moyu-project/idle-moyu-share/pages/share?kun=true&needLogin=true&wh_ttid=native&opaque=false",
        "https://h5.m.goofish.com/wow/moyu/moyu-project/idle-moyu-share/pages/share?kun=true&needLogin=true&wh_ttid=native&opaque=false",
    )

    fun apply(route: MutableClass) {
        requireTarget(route.type == routeClass)
        val routing = method(route, "checkInterrupt", listOf(
            "Landroid/content/Context;", "Ljava/lang/String;",
            "Lcom/taobao/idlefish/protocol/nav/IRouteRequest;",
        ), "Z")
        val routeBody = routing.implementation ?: throw PatchException("Missing share route body.")
        // The outer patch also verifies the exact original classes9 hash.
        requireTarget(routeBody.registerCount == 10)
        originalUrls.forEach { url ->
            requireTarget(routeBody.instructions.count {
                ((it as? ReferenceInstruction)?.reference as? StringReference)?.string == url
            } == 1)
        }
        val insertion = routeBody.instructions.indices.firstOrNull { i ->
            val instruction = routeBody.instructions[i]
            val ref = (instruction as? ReferenceInstruction)?.reference as? MethodReference
            ref?.definingClass == "Landroid/net/Uri;" && ref.name == "parse" &&
                (instruction as? FiveRegisterInstruction)?.registerC == 8
        } ?: throw PatchException("Missing original share route entry.")
        requireTarget(routeBody.instructions.none {
            ((it as? ReferenceInstruction)?.reference as? MethodReference)?.definingClass == helperClass
        })
        // Here v7/v8/v9 are context/raw route/request. v0 still holds the original release/prerelease
        // selector, so the hook uses v4 and v1, which are first assigned after this point.
        // Fall through to the untouched publisher flow for unrecognized non-item shares.
        val original = routeBody.newLabelForIndex(insertion)
        val hook = listOf(
            BuilderInstruction35c(Opcode.INVOKE_INTERFACE, 1, 9, 0, 0, 0, 0,
                ImmutableMethodReference("Lcom/taobao/idlefish/protocol/nav/IRouteRequest;", "getExtras",
                    emptyList(), "Landroid/os/Bundle;")),
            BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT, 4),
            BuilderInstruction35c(Opcode.INVOKE_STATIC, 3, 7, 8, 4, 0, 0,
                ImmutableMethodReference(helperClass, "open", listOf(
                    "Landroid/content/Context;", "Ljava/lang/String;", "Landroid/os/Bundle;"), "Z")),
            BuilderInstruction11x(Opcode.MOVE_RESULT, 1),
            BuilderInstruction21t(Opcode.IF_EQZ, 1, original),
            BuilderInstruction11x(Opcode.RETURN, 1),
        )
        // Labels stay attached to the original instruction as the hook is inserted.
        hook.asReversed().forEach { routeBody.addInstruction(insertion, it) }
    }

    private fun method(type: MutableClass, name: String, parameters: List<String>, returns: String): MutableMethod =
        type.methods.singleOrNull {
            it.name == name && it.parameterTypes.map(CharSequence::toString) == parameters && it.returnType == returns
        } ?: throw PatchException("Missing or ambiguous share method: ${type.type}->$name")

    private fun requireTarget(condition: Boolean) {
        if (!condition) throw PatchException("Unexpected Xianyu sharing control flow; no edits were applied.")
    }
}
