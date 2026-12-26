package io.github.wunderwungiel.patches.niagara

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.patch.PatchException
import com.android.tools.smali.dexlib2.iface.ClassDef

internal object CloseToIconEdits {
    const val iconViewType = "Lbitpit/launcher/ui/CloseAppAnimationView;"
    private val closingApp = listOf("Landroid/content/ComponentName;", "Landroid/os/UserHandle;")

    fun hookHome() {
        val helper = "$RUNTIME_PACKAGE/CloseToIcon;"
        HomeNewIntentFingerprint.method.addInstruction(
            0, "invoke-static { p0, p1 }, $helper->onHomeIntent(Landroid/app/Activity;Landroid/content/Intent;)V",
        )
        HomeFocusChangedFingerprint.method.addInstruction(
            0, "invoke-static { p0, p1 }, $helper->onHomeFocusChanged(Landroid/app/Activity;Z)V",
        )
    }

    /** The runtime finds the members of Niagara's icon search by type, so their types must be unambiguous. */
    fun checkIconSearch(lookup: (String) -> ClassDef?) {
        val view = lookup(iconViewType) ?: throw failure()
        val fields = view.fields.groupingBy { it.type }.eachCount()
        val searches = fields.keys.count { type ->
            type.startsWith("L") && constructors(lookup(type)).any { parameters ->
                parameters.size == 2 && parameters[1] == "Landroid/os/Message;" &&
                    closingApp in constructors(lookup(parameters[0]))
            }
        }
        if (searches != 1 || fields[HOME_ACTIVITY_TYPE] != 1 ||
            fields["Landroid/widget/ImageView;"] != 1 || fields["Landroid/graphics/RectF;"] != 2 ||
            listOf("Landroid/content/Context;") !in constructors(view) ||
            view.methods.none { it.name == "onGlobalLayout" && it.parameterTypes.isEmpty() }) {
            throw failure()
        }
    }

    private fun constructors(type: ClassDef?): List<List<String>> =
        type?.methods?.filter { it.name == "<init>" }.orEmpty().map { it.parameterTypes.map(CharSequence::toString) }

    private fun failure() = PatchException("Unexpected Niagara icon search; no hooks were applied.")
}
