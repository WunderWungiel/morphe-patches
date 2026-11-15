package io.github.wunderwungiel.patches.safeintercom

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import io.github.wunderwungiel.patches.shared.native.NativePatcher

@Suppress("unused")
val allowLocalNetworkPatch = bytecodePatch(
    name = "Allow local network access",
    description = "Declares the Android 17 local network permission and asks for it when SAFE Intercom is opened, so the app can reach intercoms on the local network without a VPN.",
    default = true,
) {
    compatibleWith(SafeIntercomBuild.compatibility)
    dependsOn(resourcePatch {
        execute {
            SafeIntercomBuild.validate(packageMetadata)
            val dex = get("classes.dex")
            if (!dex.isFile || NativePatcher.sha256(dex.readBytes()) != SafeIntercomBuild.dexSha256) {
                throw PatchException("SAFE Intercom requires the original analyzed classes.dex.")
            }
            document("AndroidManifest.xml").use { LocalNetworkEdits.addPermission(it) }
        }
    })
    extendWith("extensions/safeintercom/runtime.rve")

    execute {
        SafeIntercomBuild.validate(packageMetadata)
        LocalNetworkEdits.hookOnResume { mutableClassDefBy(it) }
    }
}
