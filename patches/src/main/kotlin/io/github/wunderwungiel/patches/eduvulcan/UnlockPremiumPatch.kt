package io.github.wunderwungiel.patches.eduvulcan

import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.rawResourcePatch

@Suppress("unused")
val unlockPremiumPatch = rawResourcePatch(
    name = "Unlock premium",
    description = "Enable local premium capabilities, Messages, push display and widgets, and hide the purchase menu entry in the supported eduVULCAN builds.",
) {
    compatibleWith(Compatibility(
        packageName = "pl.edu.vulcan.hebe.ce",
        name = "eduVULCAN",
        description = null,
        targets = PremiumNativePatch.builds.groupBy { it.version }.map { (version, builds) ->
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
            throw PatchException("ARM64 libapp.so is missing. Select a complete original app containing the ARM64 native libraries.")
        }
        library.writeBytes(PremiumNativePatch.apply(library.readBytes()))
    }
}
