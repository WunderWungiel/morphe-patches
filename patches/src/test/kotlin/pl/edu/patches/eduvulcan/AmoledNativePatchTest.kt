package pl.edu.patches.eduvulcan

import app.morphe.patcher.patch.PatchException
import org.junit.jupiter.api.Assumptions.assumeTrue
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import kotlin.test.*

class AmoledNativePatchTest {
    @Test
    fun `AMOLED is optional and advertises only analyzed builds`() {
        assertEquals("AMOLED dark theme", amoledThemePatch.name)
        assertFalse(amoledThemePatch.default)
        assertTrue(unlockPremiumPatch.default)
        assertTrue(amoledThemePatch.dependencies.isEmpty())
        val compatibility = amoledThemePatch.compatibility!!.single()
        assertEquals("pl.edu.vulcan.hebe.ce", compatibility.packageName)
        assertEquals(AmoledNativePatch.builds.map { it.version }.distinct(), compatibility.targets.map { it.version })
        AmoledNativePatch.builds.forEach { build ->
            val target = compatibility.targets.single { it.version == build.version }
            assertEquals(build.versionCode, target.versionCodes!![build.abi])
            assertEquals(build.minSdk, target.minSdk)
        }
    }

    @Test
    fun `reject unknown and already modified inputs`() {
        assertFailsWith<PatchException> { AmoledNativePatch.apply(byteArrayOf()) }
        assertFailsWith<PatchException> { AmoledNativePatch.apply(ByteArray(64)) }
    }

    @Test
    fun `accept only registered combinations and verify their output hash`() {
        val original = ByteArray(64) { it.toByte() }
        val edit = NativeEdit("theme", NativePattern(original.copyOfRange(8, 16)),
            original.copyOfRange(8, 12), NativeReplacement.Bytes(hex("00000000")))
        val expected = original.copyOf().also { hex("00000000").copyInto(it, 8) }
        val profile = AmoledNativePatch.builds.single().copy(
            originalSha256 = "0".repeat(64), patchedSha256 = "1".repeat(64), edits = listOf(edit),
            compatibleInputs = mapOf(NativePatcher.sha256(original) to NativePatcher.sha256(expected)),
        )
        assertContentEquals(expected, NativePatcher.apply(original, listOf(profile)))
        assertContentEquals(ByteArray(64) { it.toByte() }, original)
        assertFailsWith<PatchException> { NativePatcher.apply(expected, listOf(profile)) }
        assertFailsWith<PatchException> {
            NativePatcher.apply(original, listOf(profile.copy(compatibleInputs = emptyMap())))
        }
        assertFailsWith<PatchException> {
            NativePatcher.apply(original, listOf(profile.copy(
                compatibleInputs = mapOf(NativePatcher.sha256(original) to "f".repeat(64)),
            )))
        }
    }

    @Test
    fun `integration - AMOLED alone and with premium in either order`() {
        val path = System.getProperty("eduvulcan.test.xapk")
        assumeTrue(!path.isNullOrBlank(), "Set EDUVULCAN_TEST_XAPK to a lawfully acquired external XAPK")
        val original = ZipFile(File(path!!)).use { xapk ->
            xapk.entries().asSequence().filter { it.name.endsWith(".apk") }.firstNotNullOf { entry ->
                ZipInputStream(ByteArrayInputStream(xapk.getInputStream(entry).use { it.readBytes() })).use { apk ->
                    generateSequence { apk.nextEntry }.firstOrNull { it.name == "lib/arm64-v8a/libapp.so" }
                        ?.let { apk.readBytes() }
                }
            }
        }
        val saved = original.copyOf()
        val profile = AmoledNativePatch.builds.single { it.originalSha256 == NativePatcher.sha256(original) }
        val premiumProfile = PremiumNativePatch.builds.single { it.originalSha256 == profile.originalSha256 }
        val amoled = AmoledNativePatch.apply(original)
        assertEquals(profile.patchedSha256, NativePatcher.sha256(amoled))
        val premium = PremiumNativePatch.apply(original)
        val combined = AmoledNativePatch.apply(premium)
        assertContentEquals(combined, PremiumNativePatch.apply(amoled))
        assertEquals(profile.compatibleInputs.getValue(premiumProfile.patchedSha256), NativePatcher.sha256(combined))
        assertEquals(premiumProfile.compatibleInputs.getValue(profile.patchedSha256), NativePatcher.sha256(combined))
        assertContentEquals(saved, original)
        listOf(amoled, combined).forEach {
            assertFailsWith<PatchException> { AmoledNativePatch.apply(it) }
        }
        assertFailsWith<PatchException> { PremiumNativePatch.apply(combined) }
        assertFailsWith<PatchException> { AmoledNativePatch.apply(original.copyOf().also { it[0] = 0 }) }
        val restored = amoled.copyOf()
        val occupied = mutableSetOf<Int>()
        profile.edits.forEach { edit ->
            val at = edit.pattern.find(original, edit.name) + edit.offset
            assertTrue((at until at + edit.before.size).all { occupied.add(it) })
            val expected = when (edit.name) {
                "Home background" -> {
                    // Load opaque black into x2 and skip the original Color allocation.
                    val branchAt = at + 8
                    val branch = (0..3).fold(0) { word, byte ->
                        word or ((amoled[branchAt + byte].toInt() and 0xff) shl (byte * 8))
                    }
                    assertEquals(0x14000000, branch and 0xfc000000.toInt())
                    val join = branchAt + ((branch shl 6 shr 6) shl 2)
                    // Rejoin at the background local store, preserving isLightMode in x0.
                    assertContentEquals(hex("a28311f880002037"), amoled.copyOfRange(join, join + 8))
                    // The light branch still selects its original background and skips this edit.
                    assertContentEquals(hex("8000203762534091428c43f914000014"),
                        amoled.copyOfRange(at - 16, at))
                    hex("62274091428845f911000014")
                }
                // Card backgrounds must stay visibly different from pure black.
                "Home card surface" -> {
                    // The normal tile fill feeds fp-0xd0 / ColorGuide.field_d3.
                    assertEquals(0xfb689c, at)
                    assertContentEquals(hex("a20313f8"), amoled.copyOfRange(at + 8, at + 12))
                    assertContentEquals(hex("80002037624f409142b841f903000014"),
                        amoled.copyOfRange(at - 16, at)) // preserve the white light-mode fill
                    hex("62534091424443f9") // x2 <- PP+0x14688, #2a2835
                }
                "Home rearrangement card surface" -> {
                    assertEquals(0xfb6934, at)
                    // Rearrangement cards use the same pool color as normal cards, in x3.
                    assertContentEquals(hex("a30312f8"), amoled.copyOfRange(at + 8, at + 12))
                    assertContentEquals(hex("8000203763534091638c43f903000014"),
                        amoled.copyOfRange(at - 16, at)) // preserve the light rearrangement fill
                    val normalAt = profile.edits.single { it.name == "Home card surface" }.let {
                        it.pattern.find(original, it.name) + it.offset
                    }
                    // Ignore register bits; both ADD/LDR pairs must address PP+0x14688.
                    for (instruction in 0..1) {
                        val normal = (0..3).fold(0) { word, byte ->
                            word or ((amoled[normalAt + instruction * 4 + byte].toInt() and 0xff) shl (byte * 8))
                        }
                        val rearrangement = (0..3).fold(0) { word, byte ->
                            word or ((amoled[at + instruction * 4 + byte].toInt() and 0xff) shl (byte * 8))
                        }
                        val registerMask = if (instruction == 0) 0x1f else 0x3ff
                        assertEquals(normal and registerMask.inv(), rearrangement and registerMask.inv())
                    }
                    hex("63534091634443f9")
                }
                else -> {
                    val register = original[at].toInt() and 0x1f
                    val expectedAdd = 0x91400000.toInt() or (9 shl 10) or (27 shl 5) or register
                    val expectedLoad = 0xf9400000.toInt() or ((0xb10 / 8) shl 10) or (register shl 5) or register
                    listOf(expectedAdd, expectedLoad).flatMap { word ->
                        (0..3).map { (word ushr (it * 8)).toByte() }
                    }.toByteArray()
                }
            }
            assertContentEquals(expected, amoled.copyOfRange(at, at + edit.before.size), edit.name)
            edit.before.copyInto(restored, at)
        }
        assertContentEquals(original, restored, "Light branches, accents, text and unrelated bytes must stay intact")
        val restoredCombined = combined.copyOf()
        (profile.edits + premiumProfile.edits).forEach { edit ->
            val at = edit.pattern.find(original, edit.name) + edit.offset
            edit.before.copyInto(restoredCombined, at)
        }
        assertContentEquals(original, restoredCombined)
    }
}
