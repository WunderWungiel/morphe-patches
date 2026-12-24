package io.github.wunderwungiel.patches.niagara

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import io.github.wunderwungiel.patches.shared.native.NativePatcher

@Suppress("unused")
val fixTouchDelayPatch = bytecodePatch(
    name = "Fix One UI touch delay",
    description = "Shortens the time Samsung phones ignore touches after swiping home. Works best with Niagara's accessibility service on.",
    default = false,
) {
    compatibleWith(NiagaraBuild.compatibility)
    dependsOn(shizukuClient, resourcePatch {
        execute {
            NiagaraBuild.validate(packageMetadata)
            val dex = get("classes.dex")
            if (!dex.isFile || NativePatcher.sha256(dex.readBytes()) != NiagaraBuild.dexSha256) {
                throw PatchException("Niagara Launcher requires the original analyzed classes.dex.")
            }
            document("AndroidManifest.xml").use {
                TouchLockoutEdits.addActivity(it)
                TouchLockoutEdits.addSettingsPermission(it)
            }
        }
    })
    extendWith("extensions/niagara/runtime.rve")

    execute {
        NiagaraBuild.validate(packageMetadata)
        TouchLockoutEdits.hookTouches { mutableClassDefBy(it) }
    }
}
