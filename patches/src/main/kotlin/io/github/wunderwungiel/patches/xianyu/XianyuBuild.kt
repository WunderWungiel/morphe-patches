package io.github.wunderwungiel.patches.xianyu

import app.morphe.patcher.PackageMetadata
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.SupportedAbi

internal object XianyuBuild {
    const val packageName = "com.taobao.idlefish"
    const val version = "7.29.42.2"
    const val versionCode = 532
    const val sharingDex = "classes10.dex"
    const val dexSha256 = "3168bcebd9344bc32df5eb66363c920e445d094dbcb07eaf14bb61b60a65d2e2"
    const val nativeSha256 = "2de15d9af849ab250bffcba022e987577349dfd946690b4ffd77e5ec67e7eb25"
    const val searchNativeSha256 = "59bacc7edcc6864a62dacbd142e0db63700eaf9df682285d562cb4610af5d6ba"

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
