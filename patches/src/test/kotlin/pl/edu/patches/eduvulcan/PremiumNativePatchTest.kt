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
    private val edit = NativeEdit("test instruction", 8, original.copyOfRange(8, 12), hex("00830091"))
    private val expected = original.copyOf().also { edit.after.copyInto(it, edit.offset) }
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
            listOf(edit.copy(after = ByteArray(5))),
            listOf(edit.copy(before = byteArrayOf(), after = byteArrayOf())),
        ).forEach { edits ->
            assertFailsWith<PatchException> { PremiumNativePatch.applyBuild(original, build.copy(edits = edits)) }
        }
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
        profile.edits.forEach { it.before.copyInto(patched, it.offset) }
        assertContentEquals(library, patched)
    }
}
