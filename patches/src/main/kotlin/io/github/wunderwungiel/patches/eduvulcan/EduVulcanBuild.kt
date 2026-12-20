package io.github.wunderwungiel.patches.eduvulcan

import app.morphe.patcher.PackageMetadata
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.SupportedAbi
import io.github.wunderwungiel.patches.shared.native.NativeBuild
import io.github.wunderwungiel.patches.shared.native.NativeEdit
import java.io.File

internal object EduVulcanBuild {
    const val packageName = "pl.edu.vulcan.hebe.ce"
    const val version = "26.09.01 (G)"
    const val versionCode = 1037
    private const val minSdk = 32
    const val nativePath = "lib/arm64-v8a/libapp.so"
    const val nativeSha256 = "c64f7c56544fc1f908e21924c6db69b673315a0aeabdaf74892832e05d8bf364"
    const val premiumSha256 = "b88c0dc720942a5fd024831bb2a700eb9b2a3fbb11267e1adc2adb6b326e24c1"

    val compatibility = Compatibility(
        packageName = packageName,
        name = "eduVULCAN",
        targets = listOf(AppTarget(
            version = version,
            versionCodes = mapOf(SupportedAbi.ARM64_V8A to versionCode),
            minSdk = minSdk,
            isExperimental = false,
        )),
    )

    fun validate(metadata: PackageMetadata) {
        if (metadata.packageName != packageName || metadata.versionName != version ||
            metadata.versionCode != versionCode.toString()) {
            throw PatchException("Only the analyzed eduVULCAN $version ($versionCode) build is accepted.")
        }
    }

    fun nativeBuild(patchedSha256: String, edits: List<NativeEdit>) = NativeBuild(
        version = version,
        versionCode = versionCode,
        abi = SupportedAbi.ARM64_V8A,
        minSdk = minSdk,
        originalSha256 = nativeSha256,
        patchedSha256 = patchedSha256,
        edits = edits,
    )

    fun patchNative(library: File, apply: (ByteArray) -> ByteArray) {
        if (!library.isFile) {
            throw PatchException("ARM64 libapp.so is missing. Select the complete XAPK or a merged APK, not the base split.")
        }
        library.writeBytes(apply(library.readBytes()))
    }
}
