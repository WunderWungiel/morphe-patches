package io.github.wunderwungiel.patches.eduvulcan

import app.morphe.patcher.PackageMetadata
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.SupportedAbi
import io.github.wunderwungiel.patches.shared.native.NativeBuild
import io.github.wunderwungiel.patches.shared.native.NativeEdit
import io.github.wunderwungiel.patches.shared.native.NativePatcher
import io.github.wunderwungiel.patches.shared.native.NativePattern
import io.github.wunderwungiel.patches.shared.native.NativeReplacement
import io.github.wunderwungiel.patches.shared.native.hex
import java.io.File

internal object EduVulcanBuild {
    const val packageName = "pl.edu.vulcan.hebe.ce"
    const val version = "26.09.01 (G)"
    const val versionCode = 1037
    private const val minSdk = 32
    const val nativePath = "lib/arm64-v8a/libapp.so"
    const val nativeSha256 = "c64f7c56544fc1f908e21924c6db69b673315a0aeabdaf74892832e05d8bf364"
    const val premiumSha256 = "b88c0dc720942a5fd024831bb2a700eb9b2a3fbb11267e1adc2adb6b326e24c1"
    const val messagesSha256 = "7e45e51bdf5b5767b928db4a2a8aa9e22197004faf5ca8fca04005de547be8ae"
    /** Both patches, in either order. */
    const val combinedSha256 = "6e108a734c0a783782488a840aca70ef504c4a1a86d5a8d1cbbb89f5ba77f26f"
    const val refreshSha256 = "68b87a0a226646e5c7c3cb97b57ab9f9c255a7c7a7f5cc88b1082054f55c1fdf"
    const val premiumRefreshSha256 = "71b26b4ec83a62544aa2ca108a53e3340dc1cca26215ccbd5a91ae35c4d614dc"
    const val messagesRefreshSha256 = "3bdcff717efe5a3b9508eb1f2d2c4a2a1c3e2f9e20785502098b26203d9410fd"
    const val combinedRefreshSha256 = "2afaed7e258c17e60abce65431878116ddf99ab4d990b7c510c98d7245768615"
    private const val originalSize = 0xb3e3a0
    private const val messagesSize = 0xb3e3c4
    private const val refreshSize = 0xb3e798
    private val stateDigests = listOf(
        nativeSha256,
        premiumSha256,
        messagesSha256,
        combinedSha256,
        refreshSha256,
        premiumRefreshSha256,
        messagesRefreshSha256,
        combinedRefreshSha256,
    )
    val dexSha256 = mapOf(
        "classes.dex" to "6c47630a8656be6f5e2a1b17fdc1f1fe3e28632bb3c7bf59759f3d9d00b3dd60",
        "classes2.dex" to "9075412a8d65396d0e28556affcb21a34fa45289c87ebc9490da62d21b5f499a",
    )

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

    fun validateDex(path: String, dex: File) {
        if (!dex.isFile || NativePatcher.sha256(dex.readBytes()) != dexSha256.getValue(path)) {
            throw PatchException("eduVULCAN requires the original analyzed $path.")
        }
    }

    fun nativeBuild(patchedSha256: String, edits: List<NativeEdit>, compatibleInputs: Map<String, String>) = NativeBuild(
        version = version,
        versionCode = versionCode,
        abi = SupportedAbi.ARM64_V8A,
        minSdk = minSdk,
        originalSha256 = nativeSha256,
        patchedSha256 = patchedSha256,
        edits = edits,
        compatibleInputs = compatibleInputs,
    )

    private fun le64(value: Int) = ByteArray(8) { (value.toLong() ushr (it * 8)).toByte() }

    private fun stateSize(mask: Int) = when {
        mask and 4 != 0 -> refreshSize
        mask and 2 != 0 -> messagesSize
        else -> originalSize
    }

    fun elfSizeEdits(from: Int, to: Int): List<NativeEdit> {
        if (from == to) return emptyList()
        val old = le64(from)
        val new = le64(to)
        val segmentPrefix = hex("0100000005000000000076000000000000007600000000000000760000000000")
        val segmentSuffix = hex("0000010000000000")
        val sectionPrefix = hex("1400000001000000060000000000000000007600000000000000760000000000")
        val sectionSuffix = hex("000000000000000040000000000000000000000000000000")
        return listOf(
            NativeEdit(
                name = "Extend executable segment for added native code",
                pattern = NativePattern(segmentPrefix + old + old + segmentSuffix),
                before = old + old,
                replacement = NativeReplacement.Bytes(new + new),
                offset = 32,
            ),
            NativeEdit(
                name = "Extend text section for added native code",
                pattern = NativePattern(sectionPrefix + old + sectionSuffix),
                before = old,
                replacement = NativeReplacement.Bytes(new),
                offset = 32,
            ),
        )
    }

    fun buildsFor(bit: Int, edits: List<NativeEdit>): List<NativeBuild> {
        require(bit == 1 || bit == 2 || bit == 4) { "Unknown eduVULCAN composition bit: $bit" }
        return (0..7).filter { it and bit == 0 }.map { mask ->
            val target = mask or bit
            val sizeEdits = elfSizeEdits(stateSize(mask), stateSize(target))
            nativeBuild(stateDigests[target], edits + sizeEdits, emptyMap())
                .copy(originalSha256 = stateDigests[mask])
        }
    }

    fun patchNative(library: File, apply: (ByteArray) -> ByteArray) {
        if (!library.isFile) {
            throw PatchException("ARM64 libapp.so is missing. Select the complete XAPK or a merged APK, not the base split.")
        }
        library.writeBytes(apply(library.readBytes()))
    }
}
