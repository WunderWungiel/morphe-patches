package io.github.wunderwungiel.patches.xianyu

import app.morphe.patcher.PackageMetadata
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.SupportedAbi

internal object XianyuBuild {
    const val packageName = "com.taobao.idlefish"
    const val version = "7.29.20"
    const val versionCode = 531
    const val sharingDex = "classes2.dex"
    const val dexSha256 = "33d36e0806017efa154921591ab55f44a27b08ec27c3893918e2643cb49606a3"
    const val nativeSha256 = "dce8a4c494fb639317832620cee7a3950bb60becefccd94781b6ea119f2a70a7"
    const val searchNativeSha256 = "4bc99352059dd3fc6ab9a5de4954e4f19e09c48d3926f65842ead6adbaae3add"

    val compatibility = Compatibility(
        packageName = packageName,
        name = "Xianyu",
        targets = listOf(AppTarget(
            version = version,
            versionCodes = mapOf(SupportedAbi.ARM64_V8A to versionCode),
            minSdk = 21,
            isExperimental = false,
            description = "Scoped signing compatibility, guest search, local item link sharing, and screenshots.",
        )),
    )

    fun validate(metadata: PackageMetadata) {
        if (metadata.packageName != packageName || metadata.versionName != version ||
            metadata.versionCode != versionCode.toString()) {
            throw PatchException("Only the analyzed Xianyu $version ($versionCode) build is accepted.")
        }
    }
}
