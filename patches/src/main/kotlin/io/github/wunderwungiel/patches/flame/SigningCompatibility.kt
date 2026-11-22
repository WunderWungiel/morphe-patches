package io.github.wunderwungiel.patches.flame

import app.morphe.patcher.patch.PatchException
import io.github.wunderwungiel.patches.shared.native.NativePatcher
import io.github.wunderwungiel.patches.shared.native.hex
import java.security.MessageDigest
import java.util.zip.Adler32

/** The two startup callers share this static licensing entry point; neither is VM-wrapped. */
internal object SigningCompatibility {
    const val originalSha256 = "1fda05bdacc641f3e4c1385550cad50a96e46d167d6e9733d6eb30353cb0b359"
    const val patchedSha256 = "f873ec6f9245ba5471f9bc23e5bb93921b30d26e7bb610b11f6dfb93eb92ddd2"
    const val offset = 0x43d448

    fun apply(original: ByteArray): ByteArray {
        if (NativePatcher.sha256(original) != originalSha256) {
            throw PatchException("Flame startup DEX differs from the analyzed original.")
        }
        if (!original.copyOfRange(offset, offset + 4).contentEquals(hex("1a00923e"))) {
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
