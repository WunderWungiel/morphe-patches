package pl.edu.patches.eduvulcan

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.rawResourcePatch

@Suppress("unused")
val amoledThemePatch = rawResourcePatch(
    name = "AMOLED dark theme",
    description = "Replace the dark theme background with pure black. Enable dark mode in the app settings.",
    default = false,
) {
    compatibleWith(Compatibility(
        packageName = "pl.edu.vulcan.hebe.ce",
        name = "eduVULCAN",
        apkFileType = ApkFileType.XAPK,
        description = null,
        targets = AmoledNativePatch.builds.groupBy { it.version }.map { (version, builds) ->
            AppTarget(
                version = version,
                versionCodes = builds.associate { it.abi to it.versionCode },
                minSdk = builds.minOf { it.minSdk },
                description = null,
            )
        },
    ))

    execute {
        val library = get("lib/arm64-v8a/libapp.so")
        if (!library.isFile) {
            throw PatchException("ARM64 libapp.so is missing. Select the complete XAPK or a merged APK, not the base split.")
        }
        library.writeBytes(AmoledNativePatch.apply(library.readBytes()))
    }
}
