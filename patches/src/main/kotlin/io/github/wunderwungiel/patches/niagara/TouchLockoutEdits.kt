package io.github.wunderwungiel.patches.niagara

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction35c
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference
import org.w3c.dom.Document
import org.w3c.dom.Element

internal object TouchLockoutEdits {
    const val homeActivityName = "bitpit.launcher.ui.HomeActivity"
    const val homeActivityType = "Lbitpit/launcher/ui/HomeActivity;"
    const val releaseActivityName = "io.github.wunderwungiel.patches.niagara.runtime.TouchReleaseActivity"
    private const val SERVICE_TYPE = "Lbitpit/launcher/lock_screen/LockScreenService;"
    private const val RUNTIME_PACKAGE = "Lio/github/wunderwungiel/patches/niagara/runtime/"
    private const val RELEASE_ACTIVITY_TYPE = "${RUNTIME_PACKAGE}TouchReleaseActivity;"
    private const val OVERLAY_TYPE = "${RUNTIME_PACKAGE}TouchOverlay;"
    private const val ACTIVITY_TYPE = "Landroid/app/Activity;"
    private const val ACCESSIBILITY_TYPE = "Landroid/accessibilityservice/AccessibilityService;"
    private const val INTENT_TYPE = "Landroid/content/Intent;"
    private val hooks = listOf(
        Hook(homeActivityType, "onNewIntent", listOf(INTENT_TYPE), "V", ACTIVITY_TYPE, RELEASE_ACTIVITY_TYPE, "onHomeIntent"),
        Hook(homeActivityType, "onWindowFocusChanged", listOf("Z"), "V", ACTIVITY_TYPE, OVERLAY_TYPE, "onHomeFocusChanged"),
        Hook(homeActivityType, "onPause", emptyList(), "V", ACTIVITY_TYPE, OVERLAY_TYPE, "onHomePause"),
        Hook(SERVICE_TYPE, "onServiceConnected", emptyList(), "V", ACCESSIBILITY_TYPE, OVERLAY_TYPE, "onServiceConnected"),
        Hook(SERVICE_TYPE, "onUnbind", listOf(INTENT_TYPE), "Z", ACCESSIBILITY_TYPE, OVERLAY_TYPE, "onServiceUnbind"),
    )
    const val settingsPermission = "android.permission.WRITE_SECURE_SETTINGS"
    private const val ANDROID_NS = "http://schemas.android.com/apk/res/android"

    /** Declares the invisible activity. It only works in a task of its own, hence the separate affinity. */
    fun addActivity(manifest: Document) {
        val nodes = manifest.getElementsByTagName("activity")
        val activities = (0 until nodes.length).map { nodes.item(it) as Element }
        val names = activities.map { it.getAttributeNS(ANDROID_NS, "name") }
        if (names.count { it == homeActivityName } != 1 || releaseActivityName in names) {
            throw PatchException("Unexpected Niagara manifest; the input is not the analyzed original.")
        }
        val element = manifest.createElement("activity")
        mapOf(
            "name" to releaseActivityName,
            "exported" to "false",
            "excludeFromRecents" to "true",
            "launchMode" to "singleTask",
            "screenOrientation" to "behind",
            "taskAffinity" to "io.github.wunderwungiel.patches.niagara.touchrelease",
            "theme" to "@android:style/Theme.Translucent.NoTitleBar",
        ).forEach { (name, value) -> element.setAttributeNS(ANDROID_NS, "android:$name", value) }
        activities.single { it.getAttributeNS(ANDROID_NS, "name") == homeActivityName }.parentNode.appendChild(element)
    }

    /** Declares the permission that ending the closing animation needs. Android only lets adb grant it. */
    fun addSettingsPermission(manifest: Document) {
        val nodes = manifest.getElementsByTagName("uses-permission")
        val names = (0 until nodes.length).map { (nodes.item(it) as Element).getAttributeNS(ANDROID_NS, "name") }
        if (settingsPermission in names) {
            throw PatchException("Unexpected Niagara manifest; the input is not the analyzed original.")
        }
        val element = manifest.createElement("uses-permission")
        element.setAttributeNS(ANDROID_NS, "android:name", settingsPermission)
        manifest.documentElement.insertBefore(element, manifest.documentElement.firstChild)
    }

    /** Starts each hooked method with a static helper call that receives `this` and the original arguments. */
    fun hookTouches(lookup: (String) -> MutableClass) {
        val types = hooks.map { it.owner }.distinct().associateWith(lookup)
        // Check every target before the first edit.
        val bodies = hooks.map { target(types.getValue(it.owner), it) }
        hooks.zip(bodies).forEach { (hook, body) ->
            val count = hook.parameters.size + 1
            val first = body.registerCount - count
            body.addInstruction(0, BuilderInstruction35c(
                Opcode.INVOKE_STATIC, count, first, if (count > 1) first + 1 else 0, 0, 0, 0,
                ImmutableMethodReference(hook.helper, hook.helperMethod, listOf(hook.receiver) + hook.parameters, "V"),
            ))
        }
    }

    private fun target(type: MutableClass, hook: Hook): MutableMethodImplementation {
        if (type.type != hook.owner) throw failure(hook)
        val method = type.methods.singleOrNull {
            it.name == hook.method && it.returnType == hook.returns &&
                it.parameterTypes.map { parameter -> parameter.toString() } == hook.parameters
        } ?: throw failure(hook)
        val body = method.implementation as? MutableMethodImplementation ?: throw failure(hook)
        // invoke-static encodes registers in four bits; `this` and the arguments are the last registers.
        if (body.registerCount !in hook.parameters.size + 1..16) throw failure(hook)
        val alreadyHooked = body.instructions.any {
            ((it as? ReferenceInstruction)?.reference as? MethodReference)?.definingClass?.startsWith(RUNTIME_PACKAGE) == true
        }
        if (alreadyHooked) throw PatchException("Niagara is already patched; the input is not the analyzed original.")
        return body
    }

    private fun failure(hook: Hook) =
        PatchException("Unexpected Niagara ${hook.owner}->${hook.method}; no hooks were applied.")

    /** [parameters] are all single-register types. */
    private class Hook(
        val owner: String,
        val method: String,
        val parameters: List<String>,
        val returns: String,
        val receiver: String,
        val helper: String,
        val helperMethod: String,
    )
}
