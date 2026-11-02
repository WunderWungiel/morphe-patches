package pl.edu.patches.xianyu

import app.morphe.patcher.patch.SupportedAbi
import pl.edu.patches.eduvulcan.NativeBuild
import pl.edu.patches.eduvulcan.NativeEdit
import pl.edu.patches.eduvulcan.NativePatcher
import pl.edu.patches.eduvulcan.NativePattern
import pl.edu.patches.eduvulcan.NativeReplacement
import pl.edu.patches.eduvulcan.hex

/** Uses the existing strict native validator; see docs/xianyu-analysis.md for the call trace. */
internal object SearchLoginNativePatch {
    private val callback = NativePattern(hex(
        "fd79bfa9fd030faaef2100d1a00b40f9037041b863801c8ba3831ff8501f40f9" +
            "ff0110eb29040054e10316aa020180d22c356394716742f911f000b8a1835ff8",
    ))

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
