package pl.edu.patches.eduvulcan

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.SupportedAbi
import org.junit.jupiter.api.Assumptions.assumeTrue
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import kotlin.test.*

class PremiumNativePatchTest {
    // Synthetic fixture exercises the real patch engine without bundling proprietary app code.
    private val original = ByteArray(64) { it.toByte() }
    private val edit = NativeEdit("test instruction", NativePattern(original.copyOfRange(8, 16)),
        original.copyOfRange(8, 12), NativeReplacement.Bytes(hex("00830091")))
    private val expected = original.copyOf().also { hex("00830091").copyInto(it, 8) }
    private val build = NativeBuild("test", 1, SupportedAbi.ARM64_V8A, 32,
        PremiumNativePatch.sha256(original), PremiumNativePatch.sha256(expected), listOf(edit))

    @Test
    fun `apply verified edits without changing input or unrelated bytes`() {
        val saved = original.copyOf()
        assertContentEquals(expected, PremiumNativePatch.applyBuild(original, build))
        assertContentEquals(saved, original)
    }

    @Test
    fun `reject unknown and already patched libraries`() {
        assertFailsWith<PatchException> { PremiumNativePatch.apply(original) }
        assertFailsWith<PatchException> { PremiumNativePatch.applyBuild(expected, build) }
        assertFailsWith<PatchException> { PremiumNativePatch.apply(byteArrayOf()) }
    }

    @Test
    fun `reject wrong native fingerprint`() {
        assertFailsWith<PatchException> {
            PremiumNativePatch.applyBuild(original, build.copy(edits = listOf(edit.copy(before = ByteArray(4)))))
        }
    }

    @Test
    fun `reject wrong output hash before returning patched bytes`() {
        assertFailsWith<PatchException> {
            PremiumNativePatch.applyBuild(original, build.copy(patchedSha256 = "0".repeat(64)))
        }
    }

    @Test
    fun `reject overlapping out of range and resizing edits`() {
        listOf(
            listOf(edit, edit.copy(name = "overlap")),
            listOf(edit.copy(offset = -1)),
            listOf(edit.copy(offset = Int.MAX_VALUE)),
            listOf(edit.copy(offset = 63)),
            listOf(edit.copy(replacement = NativeReplacement.Bytes(ByteArray(5)))),
            listOf(edit.copy(before = byteArrayOf(), replacement = NativeReplacement.Bytes(byteArrayOf()))),
        ).forEach { edits ->
            assertFailsWith<PatchException> { PremiumNativePatch.applyBuild(original, build.copy(edits = edits)) }
        }
    }

    @Test
    fun `find shifted target using masked context`() {
        val shifted = original.copyOf().also {
            original.copyOfRange(8, 16).copyInto(it, 32)
            it[8] = 0
            it[39] = 0
        }
        val masked = edit.copy(pattern = edit.pattern.copy(mask = hex("ffffffffffffff00")))
        val expectedShifted = shifted.copyOf().also { hex("00830091").copyInto(it, 32) }
        val shiftedBuild = build.copy(originalSha256 = PremiumNativePatch.sha256(shifted),
            patchedSha256 = PremiumNativePatch.sha256(expectedShifted), edits = listOf(masked))
        assertContentEquals(expectedShifted, PremiumNativePatch.applyBuild(shifted, shiftedBuild))
    }

    @Test
    fun `reject missing ambiguous and invalid patterns`() {
        val duplicate = original.copyOf().also { original.copyOfRange(8, 16).copyInto(it, 32) }
        val saved = duplicate.copyOf()
        assertFailsWith<PatchException> {
            PremiumNativePatch.applyBuild(duplicate, build.copy(originalSha256 = PremiumNativePatch.sha256(duplicate)))
        }
        assertContentEquals(saved, duplicate)
        listOf(
            NativePattern(hex("ffffffff")),
            NativePattern(byteArrayOf()),
            NativePattern(edit.pattern.bytes, byteArrayOf()),
            NativePattern(edit.pattern.bytes, ByteArray(edit.pattern.bytes.size)),
            NativePattern(ByteArray(original.size + 1)),
        ).forEach { pattern ->
            assertFailsWith<PatchException> {
                PremiumNativePatch.applyBuild(original, build.copy(edits = listOf(edit.copy(pattern = pattern))))
            }
        }
    }

    @Test
    fun `resolve branch source and destination from patterns`() {
        val branch = edit.copy(replacement = NativeReplacement.BranchLink(
            NativePattern(original.copyOfRange(32, 40)),
        ))
        // BL from 8 to 32: six ARM64 instructions forward.
        val expectedBranch = original.copyOf().also { hex("06000094").copyInto(it, 8) }
        val branchBuild = build.copy(patchedSha256 = PremiumNativePatch.sha256(expectedBranch), edits = listOf(branch))
        assertContentEquals(expectedBranch, PremiumNativePatch.applyBuild(original, branchBuild))
        assertContentEquals(hex("faffff97"), PremiumNativePatch.branchLink(32, 8))
        listOf(NativePattern(hex("ffffffff")), NativePattern(original.copyOfRange(33, 41))).forEach { target ->
            assertFailsWith<PatchException> {
                PremiumNativePatch.applyBuild(original, branchBuild.copy(edits = listOf(
                    branch.copy(replacement = NativeReplacement.BranchLink(target)),
                )))
            }
        }
        listOf(0 to 0x8000000, 0x8000004 to 0, 1 to 4, 4 to 1, -4 to 0).forEach { (from, to) ->
            assertFailsWith<PatchException> { PremiumNativePatch.branchLink(from, to) }
        }
        assertContentEquals(hex("ffffff95"), PremiumNativePatch.branchLink(0, 0x7fffffc))
        assertContentEquals(hex("00000096"), PremiumNativePatch.branchLink(0x8000000, 0))
    }

    @Test
    fun `declared compatibility matches registered builds`() {
        val targets = unlockPremiumPatch.compatibility!!.single().targets
        assertEquals(PremiumNativePatch.builds.map { it.version }.distinct(), targets.map { it.version })
        PremiumNativePatch.builds.forEach { profile ->
            assertEquals(profile.versionCode, targets.single { it.version == profile.version }.versionCodes!![profile.abi])
        }
        assertEquals(PremiumNativePatch.builds.size, PremiumNativePatch.builds.map { it.originalSha256 }.distinct().size)
    }

    @Test
    fun `integration - patch an externally supplied authorized original`() {
        val path = System.getProperty("eduvulcan.test.xapk")
        assumeTrue(!path.isNullOrBlank(), "Set EDUVULCAN_TEST_XAPK to a lawfully acquired XAPK outside this repository")
        val library = ZipFile(File(path!!)).use { xapk ->
            xapk.entries().asSequence().filter { it.name.endsWith(".apk") }.firstNotNullOf { entry ->
                val split = xapk.getInputStream(entry).use { it.readBytes() }
                ZipInputStream(ByteArrayInputStream(split)).use { apk ->
                    generateSequence { apk.nextEntry }.firstOrNull { it.name == "lib/arm64-v8a/libapp.so" }
                        ?.let { apk.readBytes() }
                }
            }
        }
        val profile = PremiumNativePatch.builds.single { it.originalSha256 == PremiumNativePatch.sha256(library) }
        val saved = library.copyOf()
        val patched = PremiumNativePatch.apply(library)
        assertEquals(profile.patchedSha256, PremiumNativePatch.sha256(patched))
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
