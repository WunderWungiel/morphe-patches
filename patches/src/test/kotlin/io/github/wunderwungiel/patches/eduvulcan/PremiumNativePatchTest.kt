package io.github.wunderwungiel.patches.eduvulcan

import app.morphe.patcher.patch.PatchException
import io.github.wunderwungiel.patches.shared.native.NativePatcher
import io.github.wunderwungiel.patches.shared.native.hex
import io.github.wunderwungiel.patches.util.AppArchive
import kotlin.test.*
import org.junit.jupiter.api.Assumptions.assumeTrue

class PremiumNativePatchTest {
    @Test
    fun `reject unknown native libraries`() {
        assertFailsWith<PatchException> { PremiumNativePatch.apply(ByteArray(64) { it.toByte() }) }
        assertFailsWith<PatchException> { PremiumNativePatch.apply(byteArrayOf()) }
    }

    @Test
    fun `declared compatibility matches registered builds`() {
        val compatibility = unlockPremiumPatch.compatibility!!.single()
        assertNull(compatibility.apkFileType)
        val targets = compatibility.targets
        assertEquals(PremiumNativePatch.builds.map { it.version }.distinct(), targets.map { it.version })
        PremiumNativePatch.builds.forEach { profile ->
            assertEquals(profile.versionCode, targets.single { it.version == profile.version }.versionCodes!![profile.abi])
        }
        assertEquals(PremiumNativePatch.builds.size, PremiumNativePatch.builds.map { it.originalSha256 }.distinct().size)
    }

    @Test
    fun `integration - patch an externally supplied authorized original`() {
        val path = System.getProperty("eduvulcan.test.archive")
        assumeTrue(!path.isNullOrBlank(), "Set EDUVULCAN_TEST_ARCHIVE to a lawfully acquired original outside this repository")
        val library = AppArchive(path!!).use { it.read("lib/arm64-v8a/libapp.so") }
        val profile = PremiumNativePatch.builds.single { it.originalSha256 == NativePatcher.sha256(library) }
        val saved = library.copyOf()
        val patched = PremiumNativePatch.apply(library)
        assertEquals(profile.patchedSha256, NativePatcher.sha256(patched))
        assertContentEquals(saved, library)
        // The purchase restriction returns Future<bool>. Verify it still calls
        // InitAsync and branches to the original async false epilogue, using x22
        // for Dart NULL in this function (the synchronous checks use x24).
        val visibility = profile.edits.single { it.name == "BillingVisibilityCapabilityCheck.isSatisfied" }
        val visibilityOffset = visibility.pattern.find(library, visibility.name) + visibility.offset
        assertContentEquals(hex("603f4ff9ad620c94"), patched.copyOfRange(visibilityOffset - 8, visibilityOffset))
        val branch = (0..3).fold(0) { value, byte ->
            value or ((patched[visibilityOffset + byte].toInt() and 0xff) shl (byte * 8))
        }
        assertEquals(0x14000000, branch and 0xfc000000.toInt(), "Expected B, preserving the async return path")
        val falseEpilogue = visibilityOffset + ((branch shl 6 shr 6) shl 2)
        assertContentEquals(hex("c0c2009119620c14"), patched.copyOfRange(falseEpilogue, falseEpilogue + 8))
        assertContentEquals(library.copyOfRange(falseEpilogue, falseEpilogue + 8),
            patched.copyOfRange(falseEpilogue, falseEpilogue + 8))
        profile.edits.forEach {
            val offset = it.pattern.find(library, it.name) + it.offset
            it.before.copyInto(patched, offset)
        }
        assertContentEquals(library, patched)
    }
}
