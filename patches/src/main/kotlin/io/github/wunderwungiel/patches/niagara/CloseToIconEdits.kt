package io.github.wunderwungiel.patches.niagara

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import com.android.tools.smali.dexlib2.iface.ClassDef
import org.w3c.dom.Document
import org.w3c.dom.Element

internal object CloseToIconEdits {
    const val iconViewType = "Lbitpit/launcher/ui/CloseAppAnimationView;"
    const val shizukuPermission = "moe.shizuku.manager.permission.API_V23"
    const val shizukuProvider = "rikka.shizuku.ShizukuProvider"
    private const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
    private const val HELPER = "${MethodHooks.RUNTIME_PACKAGE}CloseToIcon;"
    private const val ACTIVITY_TYPE = "Landroid/app/Activity;"
    private const val INTENT_TYPE = "Landroid/content/Intent;"
    private val closingApp = listOf("Landroid/content/ComponentName;", "Landroid/os/UserHandle;")
    private val hooks = listOf(
        MethodHook(TouchLockoutEdits.homeActivityType, "onNewIntent", listOf(INTENT_TYPE), "V", ACTIVITY_TYPE, HELPER, "onHomeIntent"),
        MethodHook(TouchLockoutEdits.homeActivityType, "onWindowFocusChanged", listOf("Z"), "V", ACTIVITY_TYPE, HELPER, "onHomeFocusChanged"),
    )

    /** Declares what an app needs to be a Shizuku client. */
    fun addShizuku(manifest: Document) {
        val application = manifest.getElementsByTagName("application").let { if (it.length == 1) it.item(0) else null }
        val names = listOf("uses-permission", "provider").flatMap { tag ->
            val nodes = manifest.getElementsByTagName(tag)
            (0 until nodes.length).map { (nodes.item(it) as Element).getAttributeNS(ANDROID_NS, "name") }
        }
        if (application == null || shizukuPermission in names || shizukuProvider in names) {
            throw PatchException("Unexpected Niagara manifest; the input is not the analyzed original.")
        }
        fun element(tag: String, vararg attributes: Pair<String, String>) = manifest.createElement(tag).apply {
            attributes.forEach { (name, value) -> setAttributeNS(ANDROID_NS, "android:$name", value) }
        }
        manifest.documentElement.insertBefore(
            element("uses-permission", "name" to shizukuPermission), manifest.documentElement.firstChild,
        )
        application.appendChild(element("meta-data", "name" to "moe.shizuku.client.V3_SUPPORT", "value" to "true"))
        // Only the shell user and the system hold this permission.
        application.appendChild(element(
            "provider",
            "name" to shizukuProvider,
            "authorities" to "${NiagaraBuild.packageName}.shizuku",
            "enabled" to "true",
            "exported" to "true",
            "multiprocess" to "false",
            "permission" to "android.permission.INTERACT_ACROSS_USERS_FULL",
        ))
    }

    fun hookHome(lookup: (String) -> MutableClass) = MethodHooks.apply(hooks, lookup)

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
        if (searches != 1 || fields[TouchLockoutEdits.homeActivityType] != 1 ||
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
