package pl.edu.patches.xianyu

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.rawResourcePatch
import pl.edu.patches.eduvulcan.NativePatcher

@Suppress("unused")
val guestSharingPatch = bytecodePatch(
    name = "Allow guest link sharing",
    description = "Remove two local share-page login gates, with scoped SecurityGuard signing compatibility. Experimental; guest sharing still needs device validation.",
    default = false,
) {
    compatibleWith(XianyuBuild.compatibility)
    dependsOn(signingCompatibilityPatch)
    dependsOn(rawResourcePatch {
        execute {
            XianyuBuild.validate(packageMetadata)
            val dex = get("classes9.dex")
            if (!dex.isFile || NativePatcher.sha256(dex.readBytes()) != XianyuBuild.dexSha256) {
                throw PatchException("Xianyu sharing requires the original analyzed classes9.dex.")
            }
            val native = get("lib/arm64-v8a/libapp.so")
            if (!native.isFile || NativePatcher.sha256(native.readBytes()) !in
                setOf(XianyuBuild.nativeSha256, XianyuBuild.searchNativeSha256)) {
                throw PatchException("Xianyu sharing requires the analyzed ARM64 native split.")
            }
        }
    })

    execute {
        XianyuBuild.validate(packageMetadata)
        GuestSharingEdits.apply(
            mutableClassDefBy(GuestSharingEdits.routeClass),
            mutableClassDefBy(GuestSharingEdits.activityClass),
        )
    }
}
