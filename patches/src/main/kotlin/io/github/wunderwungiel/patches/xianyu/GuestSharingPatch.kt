package io.github.wunderwungiel.patches.xianyu

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.rawResourcePatch
import io.github.wunderwungiel.patches.shared.native.NativePatcher

@Suppress("unused")
val guestSharingPatch = bytecodePatch(
    name = "Allow guest link sharing",
    description = "Share recognized item links locally using the Android share sheet, with scoped SecurityGuard signing compatibility.",
    default = true,
) {
    compatibleWith(XianyuBuild.compatibility)
    dependsOn(signingCompatibilityPatch)
    dependsOn(rawResourcePatch {
        execute {
            XianyuBuild.validate(packageMetadata)
            val dex = get(XianyuBuild.sharingDex)
            if (!dex.isFile || NativePatcher.sha256(dex.readBytes()) != XianyuBuild.dexSha256) {
                throw PatchException("Xianyu sharing requires the original analyzed ${XianyuBuild.sharingDex}.")
            }
            val native = get("lib/arm64-v8a/libapp.so")
            if (!native.isFile || NativePatcher.sha256(native.readBytes()) !in
                setOf(XianyuBuild.nativeSha256, XianyuBuild.searchNativeSha256)) {
                throw PatchException("Xianyu sharing requires the analyzed ARM64 native library.")
            }
        }
    })

    execute {
        XianyuBuild.validate(packageMetadata)
        GuestSharingEdits.apply(
            mutableClassDefBy(GuestSharingEdits.routeClass),
        )
    }
}
