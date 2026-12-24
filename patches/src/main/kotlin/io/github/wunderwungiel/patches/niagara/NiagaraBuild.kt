package io.github.wunderwungiel.patches.niagara

import app.morphe.patcher.PackageMetadata
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.SupportedAbi

internal object NiagaraBuild {
    const val packageName = "bitpit.launcher"
    const val version = "1.16.37"
    const val versionCode = 1643
    const val dexSha256 = "1a3d683a58da355b0aa40ba757a74383e90431d960a11d8c3bfe980f894cb231"

    val compatibility = compatibility(isExperimental = false)
    val experimentalCompatibility = compatibility(isExperimental = true)

    private fun compatibility(isExperimental: Boolean) = Compatibility(
        packageName = packageName,
        name = "Niagara Launcher",
        targets = listOf(AppTarget(
            version = version,
            versionCodes = mapOf(SupportedAbi.ARM64_V8A to versionCode),
            minSdk = 26,
            isExperimental = isExperimental,
        )),
    )

    fun validate(metadata: PackageMetadata) = validate(metadata.packageName, metadata.versionName, metadata.versionCode)

    fun validate(packageName: String, versionName: String, versionCode: String) {
        if (packageName != NiagaraBuild.packageName || versionName != version ||
            versionCode != NiagaraBuild.versionCode.toString()) {
            throw PatchException("Only the analyzed Niagara Launcher $version (${NiagaraBuild.versionCode}) build is accepted.")
        }
    }
}
