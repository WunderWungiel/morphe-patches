package pl.edu.patches.xianyu

import app.morphe.patcher.PackageMetadata
import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.SupportedAbi

internal object XianyuBuild {
    const val packageName = "com.taobao.idlefish"
    const val version = "7.28.86.1"
    const val versionCode = 529
    const val dexSha256 = "30a50917b7d584613d9432f9356694454abaaf268c7438871dff1f5573dcf297"
    const val nativeSha256 = "fb407bc03a5b964e8e7c45ca159bbc9634390e95891f980f5ca8e24b35eb8e2f"
    const val searchNativeSha256 = "b47b6f8024f81d4e9b4c0ebdacd1a91ddccc6b676df545e2fc86b82f6459a592"

    val compatibility = Compatibility(
        packageName = packageName,
        name = "Xianyu",
        apkFileType = ApkFileType.APKM,
        targets = listOf(AppTarget(
            version = version,
            versionCodes = mapOf(SupportedAbi.ARM64_V8A to versionCode),
            minSdk = 21,
            isExperimental = true,
            description = "Experimental: signing compatibility and guest search validated; sharing behavior needs further validation.",
        )),
    )

    fun validate(metadata: PackageMetadata) {
        if (metadata.packageName != packageName || metadata.versionName != version ||
            metadata.versionCode != versionCode.toString()) {
            throw PatchException("Only the analyzed Xianyu $version ($versionCode) build is accepted.")
        }
    }
}
