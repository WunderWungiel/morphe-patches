package io.github.wunderwungiel.patches.mobioffice

import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.packageMetadata
import app.morphe.patcher.patch.patch

@Suppress("unused")
val unlockPremiumPatch = patch(
    name = "Unlock premium",
    description = "Unlocks MobiOffice Premium and removes paywall restrictions.",
    default = true,
) {
    compatibleWith(MobiOfficeBuild.compatibility)
    dependsOn(originalDexCheck)

    execute {
        MobiOfficeBuild.validate(packageMetadata)
        val readers = mutableListOf<String>()
        classDefForEach { classDef ->
            if (PremiumEdits.hasPremiumFlagRead(classDef)) readers += classDef.type
        }
        PremiumEdits.apply(::mutableClassDefBy, readers)
    }
}
