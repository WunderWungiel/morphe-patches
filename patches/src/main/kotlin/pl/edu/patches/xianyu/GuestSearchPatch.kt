package pl.edu.patches.xianyu

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.rawResourcePatch

@Suppress("unused")
val guestSearchPatch = rawResourcePatch(
    name = "Suppress search login popup",
    description = "Suppress Xianyu's delayed extra-login prompt from search activity and suggestions, with scoped SecurityGuard signing compatibility. Experimental; authenticated APIs still require login.",
    default = false,
) {
    compatibleWith(XianyuBuild.compatibility)
    dependsOn(signingCompatibilityPatch)

    execute {
        XianyuBuild.validate(packageMetadata)
        val library = get("lib/arm64-v8a/libapp.so")
        if (!library.isFile) {
            throw PatchException("Select the complete analyzed ARM64 Xianyu APKM, including its native split.")
        }
        library.writeBytes(SearchLoginNativePatch.apply(library.readBytes()))
    }
}
