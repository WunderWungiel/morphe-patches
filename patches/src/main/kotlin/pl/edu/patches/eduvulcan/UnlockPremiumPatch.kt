package pl.edu.patches.eduvulcan

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.rawResourcePatch

@Suppress("unused")
val unlockPremiumPatch = rawResourcePatch(
    name = "Unlock local premium features",
    description = "Enable local premium capabilities, Messages, push display and widgets in the supported eduVULCAN builds.",
) {
    compatibleWith(Compatibility(
        packageName = "pl.edu.vulcan.hebe.ce",
        name = "eduVULCAN",
        apkFileType = ApkFileType.XAPK,
        description = "Use the complete original ARM64 XAPK, including native libraries. A base APK alone is insufficient.",
        targets = PremiumNativePatch.builds.groupBy { it.version }.map { (version, builds) ->
            AppTarget(
                version = version,
                versionCodes = builds.associate { it.abi to it.versionCode },
                minSdk = builds.minOf { it.minSdk },
                description = "Complete original ARM64 XAPK; the native library must match an analyzed build.",
            )
        },
    ))

    execute {
        val library = get("lib/arm64-v8a/libapp.so")
        if (!library.isFile) {
            throw PatchException("ARM64 libapp.so is missing. Select the complete XAPK or a merged APK, not the base split.")
        }
        library.writeBytes(PremiumNativePatch.apply(library.readBytes()))
    }
}
