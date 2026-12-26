package io.github.wunderwungiel.patches.niagara

import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.packageMetadata
import app.morphe.patcher.patch.patch

@Suppress("unused")
val fixTouchDelayPatch = patch(
    name = "Fix One UI touch delay",
    description = "Shortens the time Samsung phones ignore touches after swiping home. Works best with Niagara's accessibility service on.",
    default = false,
) {
    compatibleWith(NiagaraBuild.compatibility)
    dependsOn(originalDexCheck, shizukuClient, patch {
        execute {
            document("AndroidManifest.xml").use {
                TouchLockoutEdits.addActivity(it)
                TouchLockoutEdits.addSettingsPermission(it)
            }
        }
    })
    extendWith("extensions/niagara.mpe")

    execute {
        NiagaraBuild.validate(packageMetadata)
        TouchLockoutEdits.hookTouches { mutableClassDefBy(it) }
        ReturnSpringEdits.apply({ mutableClassDefBy(it) }, { classDefByOrNull(it) })
    }
}
