package io.github.wunderwungiel.patches.eduvulcan

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.SupportedAbi
import io.github.wunderwungiel.patches.shared.native.NativePatcher
import io.github.wunderwungiel.patches.shared.native.hex
import kotlin.test.*

class EduVulcanCompositionTest {
    private val refreshPayload =
        "a0831ef8090080d20b000014601b6ff9290080d206000014a0035ef861e7409121ac40f901b001b8490080d2a0831ff8" +
            "b6831ef8a9831df8078eee17a9835df8490000b544b6e4173f0500f141000054fc15e3173f0900f161000054410080d2" +
            "97f7ff173f0d00f1c10000546113419121ac47f9020880d2a3835ef888f8ff17e0b1e317a9835df8690000b5a0031ef8" +
            "f38dee173f0500f1a00300543f0900f1a00500543f0d00f120060054a1835ff801b000b8714f409120ee43fd00f000fc" +
            "1f7001f8a1835ef801f001b861ff4091218c43f901f002b80090601e00b003fc6113419122b047f9027004b80010601e" +
            "00b004fc22b447f9023004b8a0031ef861df4091216842f9df8dee1761f76bf901b000b8c1c2009101f000b861e74091" +
            "21ac40f901f001b8a1835ff8013002b8611f71f9017002b86157409121d445f901b002b861df409121a440f901f002b8" +
            "b6ffff17c182009101f000b8a10f40f9013001b8690080d202000014890080d2a0831ef8b0ffff17a9035ff82af140b8" +
            "cb8200915f010b6b60000054403f40f9be9fee17213141b821801c8b70fb4091102641f9e14100a964ff40f9d89fee17" +
            "69534091296d42f99f0009eb410000543e40d91769ff40f99f0009eb410000547b61d917c4a4e317e10300aaa9035ff8" +
            "3f01166b200100542af140b8cb8200915f010b6ba1000054b6031ff8f60100f964a741f9c29fee17c39fee17a90740f9" +
            "4addff904a5113913f010aeb60000054a4835ef814a5e317a58319f8293041b829811c8ba9031ef8c9820091a9031ff8" +
            "42a5e317a9035ff8ca8200913f010a6b60000054a0835ef852a5e317a5031bf86ea5e317a9035ff8ca8200913f010a6b" +
            "60040054cac200913f010a6b00040054e10300aa8aa5e317a9035ff8ca8200913f010a6b40000054857bdc178378d717" +
            "a9035ff8ca8200913f010a6b60000054a2835af882a5e317c9c20091a9031ff8e10300aa78a5e317a90740f94ac7ffb0" +
            "4af131913f010aeb61000054c9820091a97001b8af78d717a9035ff8cac200913f010a6b61030054e90316aa1f00166b" +
            "a0020054aa835df84b3141b8ac035ef87f010c6b010200544bf140b84c4b40f97f010c6b800100547f01166b40010054" +
            "6b811c8b6c3141b8ec001037ca8200913f010a6be0f9ff543f01166b6000005461a5e317baa4e317b6031ff8b6031ef8" +
            "e30300aa67a5e317027040f8bf831ff86913419129ad47f90ab041b85f01096b0101005409f041b829811c8b2af140b8" +
            "c98200915f01096be9179f9aa9831ff89685e217a9835ff8290100b4bf831ff8e10300aa420000109085e21762874091" +
            "42cc46f9640741f940bff717a3035ff88c85e217"

    private val premiumFixtures = mapOf(
        0xfb1f04 to "c0820091c0035fd6",
        0xfb1f8c to "c0c20091c0035fd6",
        0xfb1d5c to "c0c20091c0035fd6",
        0xf3caf8 to "44ff0694",
        0xfd6f20 to "5e000014",
    )

    private val webFixtures = mapOf(
        0xa08d60 to "023002b8",
        0xc2e608 to "c0820091",
        0x8b838c to "6127409121dc45f9",
        0x86d354 to "c0820091",
        0x85dfd4 to "c0820091",
        0x120c574 to "c0820091",
        0xe0b2cc to "c0c20091",
        0xe491dc to "c0820091",
        0xeeb050 to "d4cc0e94",
        0x129e3a0 to "a0835ff800f040b87033409110ca46f91f00106b61000054c0c20091c0035fd6f34ef417",
        0x126cb1c to "c0820091",
        0xe40164 to "5f0800f120010054",
        0x7907e to "7765626d7367",
        0x82347 to "7765626d7367",
        0x8dc9d to "7765626d7367",
        0xba3d2 to "7765626d7367",
        0x111015 to "7765626d7367",
        0x124856 to "7765626d7367",
        0x12fe8b to "7765626d7367",
        0x1315e8 to "7765626d7367",
        0x13c8c8 to "7765626d7367",
    )

    private val refreshFixtures = mapOf(
        0x87c95c to "4c872814",
        0xb3fdb8 to "5d7a1d1440003fd66a7a1d14",
        0xb87a34 to "e75a1c14",
        0xb87b60 to "aa5a1c14",
        0xb87c6c to "6f5a1c14",
        0xb87c78 to "755a1c947a5a1c14",
        0xb87cc0 to "7b5a1c14",
        0xe41b14 to "30721114",
        0xe41ba4 to "0b721114",
        0xe41c14 to "ec711114fa7111940b721114",
        0xe41c40 to "e7711114",
        0xe46448 to "3d601114",
        0xe464d0 to "2960119432601114",
        0x129e3c4 to refreshPayload,
    )

    private val patches = mapOf(
        1 to PremiumEdits::apply,
        2 to MessageEdits::apply,
        4 to RefreshEdits::apply,
    )

    private val digests = listOf(
        EduVulcanBuild.nativeSha256,
        EduVulcanBuild.premiumSha256,
        EduVulcanBuild.messagesSha256,
        EduVulcanBuild.combinedSha256,
        EduVulcanBuild.refreshSha256,
        EduVulcanBuild.premiumRefreshSha256,
        EduVulcanBuild.messagesRefreshSha256,
        EduVulcanBuild.combinedRefreshSha256,
    )

    private fun sizeFor(mask: Int): Int = when {
        mask and 4 != 0 -> 0xb3e798
        mask and 2 != 0 -> 0xb3e3c4
        else -> 0xb3e3a0
    }

    private fun le64(value: Int) = ByteArray(8) { (value.toLong() ushr (it * 8)).toByte() }

    private fun fixtureState(original: ByteArray, mask: Int): ByteArray {
        val data = original.copyOf()
        for ((fixtures, bit) in listOf(premiumFixtures to 1, webFixtures to 2, refreshFixtures to 4)) {
            if (mask and bit != 0) {
                for ((offset, replacement) in fixtures) {
                    hex(replacement).copyInto(data, offset)
                }
            }
        }
        val size = le64(sizeFor(mask))
        for (offset in listOf(0xd0, 0xd8, 0x12a02f8)) size.copyInto(data, offset)
        return data
    }

    @Test
    fun `the profile builder exposes every directed transition and no implicit order`() {
        assertEquals(8, digests.toSet().size)
        for (bit in listOf(1, 2, 4)) {
            val sources = (0..7).filter { it and bit == 0 }
            val builds = EduVulcanBuild.buildsFor(bit, emptyList())
            assertEquals(sources.map { digests[it] }, builds.map { it.originalSha256 })
            assertEquals(sources.map { digests[it or bit] }, builds.map { it.patchedSha256 })
            assertEquals(sources.map { sizeFor(it) != sizeFor(it or bit) }, builds.map { it.edits.isNotEmpty() })
            for (build in builds) {
                assertTrue(build.compatibleInputs.isEmpty())
                assertEquals("26.09.01 (G)", build.version)
                assertEquals(1037, build.versionCode)
                assertEquals(SupportedAbi.ARM64_V8A, build.abi)
                assertEquals(32, build.minSdk)
            }
        }
    }

    @Test
    fun `integration - every directed transition, ordered selection and guarded input matches recorded fixtures`() {
        val original = EduVulcanArchive.read(EduVulcanBuild.nativePath)
        assertEquals(EduVulcanBuild.nativeSha256, NativePatcher.sha256(original))
        val states = (0..7).associateWith { fixtureState(original, it) }
        val actualDigests = (0..7).map { NativePatcher.sha256(states.getValue(it)) }
        assertEquals(digests, actualDigests)
        assertEquals(8, actualDigests.toSet().size)

        for (mask in 0..7) {
            for ((bit, applyPatch) in patches) {
                val input = states.getValue(mask)
                if (mask and bit != 0) {
                    assertFailsWith<PatchException> { applyPatch(input) }
                } else {
                    val result = applyPatch(input)
                    assertEquals(digests[mask or bit], NativePatcher.sha256(result))
                    assertContentEquals(states.getValue(mask or bit), result)
                }
            }
        }

        val selections = listOf(
            listOf(1), listOf(2), listOf(4),
            listOf(1, 2), listOf(2, 1), listOf(1, 4), listOf(4, 1), listOf(2, 4), listOf(4, 2),
            listOf(1, 2, 4), listOf(1, 4, 2), listOf(2, 1, 4), listOf(2, 4, 1), listOf(4, 1, 2), listOf(4, 2, 1),
        )
        for (order in selections) {
            var result = original
            var mask = 0
            for (bit in order) {
                result = patches.getValue(bit)(result)
                mask = mask or bit
            }
            assertEquals(digests[mask], NativePatcher.sha256(result))
            assertContentEquals(states.getValue(mask), result)
        }

        for ((offset, bit) in listOf(0xfb1f04 to 1, 0xa08d60 to 2, 0x87c95c to 4)) {
            val mutated = original.copyOf().also { it[offset] = (it[offset] + 1).toByte() }
            assertFailsWith<PatchException> { patches.getValue(bit)(mutated) }
        }
        val outside = original.copyOf().also { it[0x760000] = (it[0x760000] + 1).toByte() }
        for (applyPatch in patches.values) {
            assertFailsWith<PatchException> { applyPatch(outside) }
        }

        val refreshOnly = states.getValue(4)
        val allowedRefresh = refreshFixtures.map { (offset, replacement) ->
            offset until offset + replacement.length / 2
        } + listOf(0xd0 until 0xe0, 0x12a02f8 until 0x12a0300)
        assertTrue(original.indices.filter { original[it] != refreshOnly[it] }.all { at ->
            allowedRefresh.any { at in it }
        })
        assertContentEquals(ByteArray(36), refreshOnly.copyOfRange(0x129e3a0, 0x129e3c4))
        for ((path, hash) in EduVulcanBuild.dexSha256) {
            assertEquals(hash, NativePatcher.sha256(EduVulcanArchive.read(path)), path)
        }
    }
}
