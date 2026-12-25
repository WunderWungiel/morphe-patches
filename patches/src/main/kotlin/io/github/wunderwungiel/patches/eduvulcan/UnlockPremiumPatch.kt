package io.github.wunderwungiel.patches.eduvulcan

import app.morphe.patcher.patch.rawResourcePatch
import io.github.wunderwungiel.patches.shared.native.NativeLibraries

@Suppress("unused")
val unlockPremiumPatch = rawResourcePatch(
    name = "Unlock premium",
    description = "Unlocks premium features and removes purchase prompts.",
    default = true,
) {
    compatibleWith(EduVulcanBuild.compatibility)
    execute {
        EduVulcanBuild.validate(packageMetadata)
        NativeLibraries.requireKept(EduVulcanBuild.nativePath, NativeLibraries.keptAbis(this), "eduVULCAN")
        EduVulcanBuild.patchNative(get(EduVulcanBuild.nativePath), PremiumEdits::apply)
        NativeLibraries.otherAbiDirectories(EduVulcanBuild.nativePath, listApkEntries("lib/"), get("lib")).forEach { delete(it) }
    }
}
