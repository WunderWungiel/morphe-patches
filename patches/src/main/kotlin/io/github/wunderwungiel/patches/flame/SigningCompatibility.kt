package io.github.wunderwungiel.patches.flame

import app.morphe.patcher.patch.PatchException
import io.github.wunderwungiel.patches.shared.native.NativePatcher
import io.github.wunderwungiel.patches.shared.native.hex
import java.security.MessageDigest
import java.util.zip.Adler32

/** The two startup callers share this static licensing entry point; neither is VM-wrapped. */
internal object SigningCompatibility {
    const val originalSha256 = "bb2866ca4c708efcd537d86c9d3a62e3943560bfdf86bf8a5c93c36efd409818"
    const val patchedSha256 = "b9ced0b73fcc005410a152a4ea4ec71709bf86d743d6572fd3371f6a8f77f4ee"
    const val offset = 0x43d460

    fun apply(original: ByteArray): ByteArray {
        if (NativePatcher.sha256(original) != originalSha256) {
            throw PatchException("Flame startup DEX differs from the analyzed original.")
        }
        if (!original.copyOfRange(offset, offset + 4).contentEquals(hex("1a00933e"))) {
            throw PatchException("Flame licensing entry point differs from the analyzed original.")
        }
        val result = original.copyOf()
        // checkLicense(Context): return-void; nop. Preserve code-item size and all other code.
        hex("0e000000").copyInto(result, offset)
        MessageDigest.getInstance("SHA-1").digest(result.copyOfRange(32, result.size)).copyInto(result, 12)
        val checksum = Adler32().apply { update(result, 12, result.size - 12) }.value
        repeat(4) { result[8 + it] = (checksum ushr (it * 8)).toByte() }
        if (NativePatcher.sha256(result) != patchedSha256) {
            throw PatchException("Unexpected patched Flame startup DEX hash.")
        }
        return result
    }
}
