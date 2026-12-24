package io.github.wunderwungiel.patches.niagara

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import io.github.wunderwungiel.patches.shared.native.NativePatcher

@Suppress("unused")
val unlockPremiumPatch = bytecodePatch(
    name = "Unlock premium",
    description = "Unlocks Niagara Pro and skips the 7-day trial prompt.",
    default = true,
) {
    compatibleWith(NiagaraBuild.compatibility)
    dependsOn(resourcePatch {
        execute {
            NiagaraBuild.validate(packageMetadata)
            val dex = get("classes.dex")
            if (!dex.isFile || NativePatcher.sha256(dex.readBytes()) != NiagaraBuild.dexSha256) {
                throw PatchException("Niagara Launcher requires the original analyzed classes.dex.")
            }
        }
    })

    execute {
        NiagaraBuild.validate(packageMetadata)
        PremiumEdits.apply { mutableClassDefBy(it) }
    }
}
