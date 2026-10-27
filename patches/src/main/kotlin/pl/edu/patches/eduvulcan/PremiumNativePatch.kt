package pl.edu.patches.eduvulcan

import app.morphe.patcher.patch.PatchException
import pl.edu.patches.eduvulcan.builds.eduVulcan260800
import java.security.MessageDigest

internal object PremiumNativePatch {
    // Newest supported release first. Each entry owns its offsets, fingerprints and output hash.
    val builds = listOf(eduVulcan260800)

    fun apply(original: ByteArray): ByteArray {
        val digest = sha256(original)
        val build = builds.singleOrNull { it.originalSha256 == digest }
            ?: throw PatchException("Unsupported or already modified libapp.so (SHA-256: $digest). Select an original build listed in this patch's compatible versions.")
        return applyBuild(original, build)
    }

    internal fun applyBuild(original: ByteArray, build: NativeBuild): ByteArray {
        if (sha256(original) != build.originalSha256) {
            throw PatchException("Native library does not match ${build.version} (${build.abi}).")
        }
        val occupied = mutableSetOf<Int>()
        // Preflight all edits before creating or writing the patched copy.
        build.edits.forEach { edit ->
            if (edit.before.isEmpty() || edit.before.size != edit.after.size ||
                edit.offset < 0 || edit.offset.toLong() + edit.before.size > original.size ||
                (edit.offset until edit.offset + edit.before.size).any { !occupied.add(it) }) {
                throw PatchException("Invalid or overlapping native edit: ${edit.name}")
            }
            if (!original.copyOfRange(edit.offset, edit.offset + edit.before.size).contentEquals(edit.before)) {
                throw PatchException("Native fingerprint mismatch: ${edit.name}")
            }
        }
        val patched = original.copyOf()
        build.edits.forEach { it.after.copyInto(patched, it.offset) }
        if (sha256(patched) != build.patchedSha256) {
            throw PatchException("Unexpected patched native hash for ${build.version}; no file was written.")
        }
        return patched
    }

    internal fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256")
        .digest(bytes).joinToString("") { "%02x".format(it.toInt() and 0xff) }
}
