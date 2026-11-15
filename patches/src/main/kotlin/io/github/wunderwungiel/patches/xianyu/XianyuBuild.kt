package io.github.wunderwungiel.patches.xianyu

import app.morphe.patcher.PackageMetadata
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.SupportedAbi

internal object XianyuBuild {
    const val packageName = "com.taobao.idlefish"
    const val version = "7.29.10"
    const val versionCode = 530
    const val sharingDex = "classes2.dex"
    const val dexSha256 = "407af13c9b5569623f2fb640e1c1b3125c9533e34cc0877e8ffe8d043c07fd5a"
    const val nativeSha256 = "2f63675d6793c2397df4a4687167c169bce674642036b5f6d5f8227999952369"
    const val searchNativeSha256 = "2dcdb6d1ebc39c38882683e4aacb83f9012126679e2808ddbfa9ddbd0dbe65ee"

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
