package pl.edu.patches.eduvulcan

import app.morphe.patcher.patch.SupportedAbi

internal data class NativeEdit(
    val name: String,
    val offset: Int,
    val before: ByteArray,
    val after: ByteArray,
)

/** One independently analyzed app release. Never reuse offsets just by changing the version. */
internal data class NativeBuild(
    val version: String,
    val versionCode: Int,
    val abi: SupportedAbi,
    val minSdk: Int,
    val originalSha256: String,
    val patchedSha256: String,
    val edits: List<NativeEdit>,
)

internal fun hex(value: String) = value.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
