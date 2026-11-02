package io.github.wunderwungiel.patches.stepsapp

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.rawResourcePatch
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import java.io.ByteArrayInputStream
import java.util.function.Supplier

@Suppress("unused")
val removePairipPatch = bytecodePatch(
    name = "Restore StepsApp without PairIP",
    description = "Restores protected constants, lifecycle methods, SDK callbacks and the original Cloudy native dependency.",
    default = false,
) {
    compatibleWith(StepsAppBuild.compatibility)
    var asset = byteArrayOf()
    var recoveredDex = byteArrayOf()
    dependsOn(rawResourcePatch {
        execute {
            asset = byteArrayOf()
            recoveredDex = byteArrayOf()
            StepsAppBuild.validate(packageMetadata)
            StepsAppBuild.inputHashes.forEach { (path, hash) ->
                val input = get(path)
                if (!input.isFile) throw PatchException("Missing StepsApp original entry: $path")
                StepsAppBuild.requireHash(input.readBytes(), hash, path)
            }
            val architectures = listApkEntries("lib/").filter { it.endsWith(".so") }.map { it.split('/')[1] }.toSet()
            if (architectures != setOf("arm64-v8a")) throw PatchException("Only the analyzed ARM64 StepsApp split set is accepted.")
            asset = get(StepsAppBuild.startupAsset).readBytes()
            recoveredDex = PairipStrings.recoverDex(asset)
            val stock = StepsAppBuild::class.java.getResourceAsStream("/stepsapp/librenderscript-toolkit.so")
                ?.use { it.readBytes() } ?: throw PatchException("Missing the official Cloudy 0.7.1 native dependency.")
            StepsAppBuild.requireHash(stock, StepsAppBuild.stockNativeSha256, "Cloudy replacement")
            val magic = byteArrayOf(0, 73, 65, 80, 2)
            val programs = listApkEntries("assets/").filter { path ->
                path.count { it == '/' } == 1 && get(path).inputStream().use { input ->
                    val header = ByteArray(magic.size)
                    input.read(header) == header.size && header.contentEquals(magic)
                }
            }
            if (programs.size != 26) throw PatchException("StepsApp's protected program inventory differs from the analyzed build.")
            get(StepsAppBuild.nativePath).writeBytes(stock)
            delete("lib/arm64-v8a/libpairipcore.so")
            programs.forEach { delete(it) }
        }
    })
    extendWithAll { listOf(Supplier { ByteArrayInputStream(recoveredDex) }) }
    extendWith("extensions/stepsapp/runtime.rve")
    execute {
        StepsAppBuild.validate(packageMetadata)
        PairipRestoration.apply(asset, ::mutableClassDefBy)
        SdkCallbacks.apply(::mutableClassDefBy)
        val remaining = mutableListOf<String>()
        classDefForEach { type ->
            if (!type.type.startsWith("Lcom/pairip/")) type.methods.forEach { method ->
                if (method.implementation?.instructions?.any {
                        val reference = (it as? ReferenceInstruction)?.reference as? MethodReference
                        reference?.definingClass == "Lcom/pairip/VMRunner;" && reference.name == "invoke"
                    } == true) remaining += method.toString()
            }
        }
        if (remaining.isNotEmpty()) throw PatchException("Unrestored StepsApp VM callers remain: ${remaining.joinToString()}")
    }
}

@Suppress("unused")
val unlockPremiumPatch = bytecodePatch(
    name = "Unlock StepsApp Premium",
    description = "Makes local subscription state consistently report Ultra with lifetime access, including after billing refresh.",
    default = false,
) {
    compatibleWith(StepsAppBuild.compatibility)
    dependsOn(removePairipPatch)
    execute {
        StepsAppBuild.validate(packageMetadata)
        PremiumEdits.apply(::mutableClassDefBy)
    }
}
