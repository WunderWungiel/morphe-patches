package io.github.wunderwungiel.patches.xianyu

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.rawResourcePatch

@Suppress("unused")
val guestSearchPatch = rawResourcePatch(
    name = "Suppress search login popup",
    description = "Suppress Xianyu's delayed extra-login prompt from search activity and suggestions, with scoped SecurityGuard signing compatibility. Authenticated APIs still require login.",
    default = true,
) {
    compatibleWith(XianyuBuild.compatibility)
    dependsOn(signingCompatibilityPatch)

    execute {
        XianyuBuild.validate(packageMetadata)
        val library = get("lib/arm64-v8a/libapp.so")
        if (!library.isFile) {
            throw PatchException("ARM64 libapp.so is missing. Select the complete analyzed Xianyu build containing the ARM64 native libraries.")
        }
        library.writeBytes(SearchLoginNativePatch.apply(library.readBytes()))
    }
}
