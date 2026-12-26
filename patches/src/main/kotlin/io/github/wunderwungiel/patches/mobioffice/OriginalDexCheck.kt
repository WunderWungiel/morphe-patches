package io.github.wunderwungiel.patches.mobioffice

import app.morphe.patcher.patch.packageMetadata
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceFile

/** Stops before any edit unless the app is the analyzed original. */
internal val originalDexCheck = patch {
    execute {
        MobiOfficeBuild.validate(packageMetadata)
        MobiOfficeBuild.dexSha256.keys.forEach { path -> MobiOfficeBuild.validateDex(path, resourceFile(path)) }
    }
}
