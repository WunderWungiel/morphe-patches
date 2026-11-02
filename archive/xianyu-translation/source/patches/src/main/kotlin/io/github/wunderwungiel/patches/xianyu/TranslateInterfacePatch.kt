package io.github.wunderwungiel.patches.xianyu

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import io.github.wunderwungiel.patches.xianyu.runtime.TranslationTable
import io.github.wunderwungiel.patches.shared.native.NativePatcher
import java.util.logging.Logger

@Suppress("unused")
val translateInterfacePatch = bytecodePatch(
    name = "Translate interface to English",
    description = "Translate Xianyu's interface text (tabs, buttons, search, filters, dialogs, toasts) to English. Product content is not translated; some text drawn in images or by Flutter stays Chinese.",
    default = false,
) {
    compatibleWith(XianyuBuild.compatibility)
    extendWith("extensions/xianyu/runtime.rve")
    dependsOn(resourcePatch {
        execute {
            XianyuBuild.validate(packageMetadata)
            XianyuBuild.dexSha256ByName.forEach { (name, hash) ->
                val dex = get(name)
                if (!dex.isFile || NativePatcher.sha256(dex.readBytes()) != hash) {
                    throw PatchException("Xianyu translation requires the original analyzed $name.")
                }
            }
            val dictionary = TranslateInterfaceDictionary.read()
            get(TranslateInterfaceDictionary.assetPath).apply { parentFile.mkdirs() }.writeBytes(dictionary)

            val table = TranslationTable.parse(dictionary.inputStream())
            val values = listDecodableFiles("res/values*/*.xml")
            val layouts = listOf("res/layout*/*.xml", "res/menu*/*.xml", "res/xml*/*.xml").flatMap { listDecodableFiles(it) }
            var edits = 0
            values.forEach { path -> document(path).use { edits += ResourceTextEdits.translateValues(it, table) } }
            layouts.forEach { path -> document(path).use { edits += ResourceTextEdits.translateAttributes(it, table) } }
            Logger.getLogger("TranslateInterface").info("Translated $edits resource texts in ${values.size + layouts.size} files")
        }
    })

    execute {
        XianyuBuild.validate(packageMetadata)
        val superclasses = HashMap<String, String?>()
        classDefForEach { superclasses[it.type] = it.superclass }
        val hierarchy = ClassHierarchy { superclasses[it] }
        val candidates = ArrayList<com.android.tools.smali.dexlib2.iface.ClassDef>()
        classDefForEach { if (TextSinkEdits.hasSink(it, hierarchy)) candidates += it }
        val rewritten = candidates.sumOf { TextSinkEdits.apply(mutableClassDefBy(it), hierarchy) }
        if (rewritten == 0) throw PatchException("No interface text calls were found to redirect.")
    }
}

internal object TranslateInterfaceDictionary {
    const val assetPath = "assets/morphe/xianyu/en.tsv"
    private const val resource = "xianyu/translations/en.tsv"

    fun read(): ByteArray = TranslateInterfaceDictionary::class.java.classLoader.getResourceAsStream(resource)
        ?.use { it.readBytes() } ?: throw PatchException("Missing bundled translation dictionary.")
}
