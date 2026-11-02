package io.github.wunderwungiel.patches.stepsapp

import app.morphe.patcher.PackageMetadata
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.SupportedAbi
import io.github.wunderwungiel.patches.shared.native.NativePatcher

internal object StepsAppBuild {
    const val packageName = "com.stepsappgmbh.stepsapp"
    const val version = "6.13.0"
    const val versionCode = "436"
    const val startupAsset = "assets/LI3wBbPdQbAHjyBT"
    const val startupSha256 = "01983f9663c8bdbb486fc1405f00ff9a41c3f1dc788b4d7a7c3d913b6bd62bee"
    const val recoveredDexSha256 = "e7fd8fb0bf38d257897225d72a740525af55d6fb3baca20e1632fb863a913ec5"
    const val nativePath = "lib/arm64-v8a/librenderscript-toolkit.so"
    const val stockNativeSha256 = "c0422aaaceeda2c60585256e3fdfaf3130e90753bb32b02986e753a531bf21a0"

    val inputHashes = linkedMapOf(
        "classes.dex" to "c58d9157cfbede00a0a99ff02e91db2c351d3029764bcc496f4bc005cbf58a12",
        "classes2.dex" to "148f0cd41630ceafa8eefe149abfcc010a4cf9aa8080ebaec3e0bfda0f917271",
        "classes3.dex" to "cd9e5eb0147d87c87e589a8a9e803eaa1fc02a4d3aa32cf42bb122262467f8a4",
        "classes4.dex" to "44e36dc32d6c68cbe51c8fa8ab86dae0c2e8198573a5c9d14eaaddbeb282fe7c",
        "classes5.dex" to "bcab93251264c9ce1689b87d9de29486d866cd2e31a06204d8952e4f41c646b0",
        startupAsset to startupSha256,
        nativePath to "68d79c7b647626c4e636ce23d2f4f4a606163ac20a115d7dc2e3385b16ce4ba6",
        "lib/arm64-v8a/libpairipcore.so" to "85066d883c0e23f1816d49d7256d5f44474ad96f5fbf0f482cf18974d93c6150",
    )

    val compatibility = Compatibility(
        packageName = packageName,
        name = "StepsApp",
        targets = listOf(AppTarget(
            version = version,
            versionCodes = mapOf(SupportedAbi.ARM64_V8A to versionCode.toInt()),
            minSdk = 32,
            isExperimental = true,
            description = "Personal local development build; see docs/stepsapp-analysis.md for validation.",
        )),
    )

    fun validate(metadata: PackageMetadata) {
        if (metadata.packageName != packageName || metadata.versionName != version ||
            metadata.versionCode != versionCode) {
            throw PatchException("Only the analyzed StepsApp $version ($versionCode) ARM64 build is accepted.")
        }
    }

    fun requireHash(bytes: ByteArray, expected: String, label: String) {
        if (NativePatcher.sha256(bytes) != expected) {
            throw PatchException("StepsApp $label differs from the analyzed original.")
        }
    }
}
