package io.github.wunderwungiel.patches.eduvulcan

import app.morphe.patcher.patch.rawResourcePatch

@Suppress("unused")
val pullToRefreshPatch = rawResourcePatch(
    name = "Add pull-to-refresh",
    description = "Pull down in Messages to refresh the current folder immediately.",
    default = true,
) {
    compatibleWith(EduVulcanBuild.compatibility)
    execute {
        EduVulcanBuild.validate(packageMetadata)
        EduVulcanBuild.patchNative(get(EduVulcanBuild.nativePath), RefreshEdits::apply)
    }
}
