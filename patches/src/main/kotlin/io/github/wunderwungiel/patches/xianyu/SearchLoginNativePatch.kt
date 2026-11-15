package io.github.wunderwungiel.patches.xianyu

import app.morphe.patcher.patch.SupportedAbi
import io.github.wunderwungiel.patches.shared.native.NativeBuild
import io.github.wunderwungiel.patches.shared.native.NativeEdit
import io.github.wunderwungiel.patches.shared.native.NativePatcher
import io.github.wunderwungiel.patches.shared.native.NativePattern
import io.github.wunderwungiel.patches.shared.native.NativeReplacement
import io.github.wunderwungiel.patches.shared.native.hex

/** Uses the existing strict native validator; see docs/xianyu-analysis.md for the call trace. */
internal object SearchLoginNativePatch {
    // The `bl` allocator-stub displacement (bytes 48..51, imm26) differs between builds, so only
    // its opcode bits are matched. All other bytes of the 64-byte callback prologue are exact.
    private val callback = NativePattern(
        hex(
            "fd79bfa9fd030faaef2100d1a00b40f9037041b863801c8ba3831ff8501f40f9" +
                "ff0110eb29040054e10316aa020180d20000009471 6742f911f000b8a1835ff8".replace(" ", ""),
        ),
        ByteArray(64) { index ->
            when (index) {
                48, 49, 50 -> 0x00
                51 -> 0xfc.toByte()
                else -> 0xff.toByte()
            }
        },
    )

    val build = NativeBuild(
        version = XianyuBuild.version,
        versionCode = XianyuBuild.versionCode,
        abi = SupportedAbi.ARM64_V8A,
        minSdk = 21,
        originalSha256 = XianyuBuild.nativeSha256,
        patchedSha256 = XianyuBuild.searchNativeSha256,
        edits = listOf(NativeEdit(
            name = "SearchLoginPlugin delayed extra-login callback",
            pattern = callback,
            before = hex("fd79bfa9fd030faa"),
            // This synchronous Null callback returns the Dart null object in x0, before a frame
            // is created. It neither awaits a Future nor reports successful authentication.
            replacement = NativeReplacement.Bytes(hex("e00316aac0035fd6")),
        )),
    )

    fun apply(original: ByteArray): ByteArray = NativePatcher.apply(original, listOf(build))
}
