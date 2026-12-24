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
    private const val RELEASE_ACTIVITY_TYPE = "Lio/github/wunderwungiel/patches/niagara/runtime/TouchReleaseActivity;"
    private const val INTENT_TYPE = "Landroid/content/Intent;"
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

    /** Inserts `TouchReleaseActivity.onHomeIntent(this, intent)` at the start of `HomeActivity.onNewIntent`. */
    fun hookOnNewIntent(lookup: (String) -> MutableClass) {
        val type = lookup(homeActivityType)
        if (type.type != homeActivityType) throw failure()
        val method = type.methods.singleOrNull {
            it.name == "onNewIntent" && it.returnType == "V" &&
                it.parameterTypes.map { parameter -> parameter.toString() } == listOf(INTENT_TYPE)
        } ?: throw failure()
        val body = method.implementation as? MutableMethodImplementation ?: throw failure()
        // invoke-static encodes registers in four bits; `this` and the intent are the last two registers.
        if (body.registerCount !in 2..16) throw failure()
        val alreadyHooked = body.instructions.any {
            ((it as? ReferenceInstruction)?.reference as? MethodReference)?.definingClass == RELEASE_ACTIVITY_TYPE
        }
        if (alreadyHooked) throw PatchException("Niagara is already patched; the input is not the analyzed original.")
        body.addInstruction(0, BuilderInstruction35c(
            Opcode.INVOKE_STATIC, 2, body.registerCount - 2, body.registerCount - 1, 0, 0, 0,
            ImmutableMethodReference(RELEASE_ACTIVITY_TYPE, "onHomeIntent",
                listOf("Landroid/app/Activity;", INTENT_TYPE), "V"),
        ))
    }

    private fun failure() = PatchException("Unexpected Niagara HomeActivity.onNewIntent; no edits were applied.")
}
