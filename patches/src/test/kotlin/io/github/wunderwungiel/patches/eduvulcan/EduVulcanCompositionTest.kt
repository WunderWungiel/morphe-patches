package io.github.wunderwungiel.patches.eduvulcan

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.SupportedAbi
import io.github.wunderwungiel.patches.shared.native.NativePatcher
import io.github.wunderwungiel.patches.shared.native.hex
import kotlin.test.*

class EduVulcanCompositionTest {
    private enum class Patch(val apply: (ByteArray) -> ByteArray) {
        Premium(PremiumEdits::apply),
        Messages(MessageEdits::apply),
        Refresh(RefreshEdits::apply),
    }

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
        0x87c95c to "cc8a2814",
        0xb3fdb8 to "687d1d1440003fd6787d1d14",
        0xb87a34 to "675e1c14",
        0xb87b60 to "2a5e1c14",
        0xb87c6c to "ef5d1c14",
        0xb87c78 to "f55d1c94fa5d1c14",
        0xb87cc0 to "fb5d1c14",
        0xbc6bc0 to "2f5f1b14",
        0xbc6bc8 to "2a5f1b14",
        0xc0fc48 to "5a3a1a140dd4f297643a1a14",
        0xc106a8 to "dc371a1475d1f297e6371a14",
        0xc113ec to "a5341a1424cef297af341a14",
        0xc29248 to "f5d61914",
        0xc293a8 to "89d61914",
        0xc37c24 to "5c9b1914",
        0xc37c28 to "609b1914",
        0xc37c3c to "6b9b1914",
        0xcf4d78 to "eba81614",
        0xcf4e10 to "cda816141aa91694",
        0xd673b8 to "66dd1414",
        0xd6f070 to "47bf1414",
        0xd6f1c0 to "dabe1414",
        0xd76348 to "b1a11414",
        0xd76d64 to "e19f1414",
        0xd76ed4 to "759f1414",
        0xd8e200 to "cb441494",
        0xd8e204 to "d5441414",
        0xd8e210 to "e2441414",
        0xd8fee4 to "e03b1414",
        0xd8fee8 to "e23b1414",
        0xd90018 to "b23b1414",
        0xd900b4 to "913b1414",
        0xd9072c to "ae3b1494",
        0xd907b0 to "943b1414",
        0xd9080c to "8b3b1494",
        0xd90810 to "913b1414",
        0xdc85c0 to "8f581314",
        0xdc85d8 to "86581314",
        0xdc85f8 to "91581314",
        0xdc8600 to "8c581314",
        0xdcf65c to "2c3c1314",
        0xdcf6b4 to "0d3c1314",
        0xdd0638 to "4b381314",
        0xdd0690 to "2c381314",
        0xdd193c to "a0331314",
        0xdd1994 to "81331314",
        0xdd6ea8 to "851e1314",
        0xdd6f08 to "6a1e1314",
        0xdd7248 to "b01d1314",
        0xdd7280 to "9c1d1314",
        0xdd7d64 to "001b1314",
        0xdd7d80 to "ff1a1314",
        0xdd7dc4 to "de1a1314",
        0xe19acc to "5a141214",
        0xe1d8c0 to "be041214",
        0xe1d8c4 to "bf041214",
        0xe3443c to "03aa1114",
        0xe34484 to "f5a91114",
        0xe34488 to "faa91114",
        0xe41b14 to "8b721114",
        0xe41ba4 to "66721114",
        0xe41c14 to "477211144028f69754721114",
        0xe41c40 to "42721114",
        0xe44864 to "7d681114",
        0xe44b58 to "28681114",
        0xe44b94 to "1f681114",
        0xe46448 to "c8621114",
        0xe464d0 to "bc621194cc621114",
        0xf5f5d0 to "5cff0c14",
        0xf5f618 to "e1010054",
        0xf5f624 to "47ff0c14",
    )

    private val digests = mapOf(
        emptySet<Patch>() to EduVulcanBuild.nativeSha256,
        setOf(Patch.Premium) to EduVulcanBuild.premiumSha256,
        setOf(Patch.Messages) to EduVulcanBuild.messagesSha256,
        setOf(Patch.Refresh) to EduVulcanBuild.refreshSha256,
        setOf(Patch.Premium, Patch.Messages) to EduVulcanBuild.premiumMessagesSha256,
        setOf(Patch.Premium, Patch.Refresh) to EduVulcanBuild.premiumRefreshSha256,
        setOf(Patch.Messages, Patch.Refresh) to EduVulcanBuild.messagesRefreshSha256,
        setOf(Patch.Premium, Patch.Messages, Patch.Refresh) to EduVulcanBuild.allPatchesSha256,
    )

    private fun sizeFor(state: Set<Patch>) = when {
        Patch.Refresh in state -> "64f6b30000000000"
        Patch.Messages in state -> "c4e3b30000000000"
        else -> "a0e3b30000000000"
    }

    @Test
    fun `profiles accept exactly the recorded transitions and resize only when needed`() {
        assertEquals(8, digests.values.toSet().size)
        val profiles = mapOf(
            Patch.Premium to EduVulcanBuild.premiumBuilds(emptyList()),
            Patch.Messages to EduVulcanBuild.messagesBuilds(emptyList()),
            Patch.Refresh to EduVulcanBuild.refreshBuilds(emptyList()),
        )
        for ((patch, builds) in profiles) {
            val sources = digests.filterKeys { patch !in it }
            assertEquals(sources.size, builds.sumOf { 1 + it.compatibleInputs.size })
            for ((state, input) in sources) {
                val build = builds.single { it.originalSha256 == input || input in it.compatibleInputs }
                val output = build.compatibleInputs[input] ?: build.patchedSha256
                assertEquals(digests.getValue(state + patch), output)
                assertEquals(sizeFor(state) != sizeFor(state + patch), build.edits.isNotEmpty())
                assertEquals("26.09.01 (G)", build.version)
                assertEquals(1037, build.versionCode)
                assertEquals(SupportedAbi.ARM64_V8A, build.abi)
                assertEquals(32, build.minSdk)
            }
        }
    }

    private fun fixtureState(original: ByteArray, state: Set<Patch>, payload: ByteArray): ByteArray {
        val data = original.copyOf()
        for (patch in state) {
            val fixtures = when (patch) {
                Patch.Premium -> premiumFixtures
                Patch.Messages -> webFixtures
                Patch.Refresh -> refreshFixtures
            }
            for ((offset, replacement) in fixtures) hex(replacement).copyInto(data, offset)
        }
        if (Patch.Refresh in state) payload.copyInto(data, 0x129e3c4)
        for (offset in listOf(0xd0, 0xd8, 0x12a02f8)) hex(sizeFor(state)).copyInto(data, offset)
        return data
    }

    @Test
    fun `integration - every patch order matches the recorded bytes and rejects reapplication`() {
        val original = EduVulcanArchive.read(EduVulcanBuild.nativePath)
        assertEquals(EduVulcanBuild.nativeSha256, NativePatcher.sha256(original))
        val payload = RefreshCode.payload
        assertEquals("866531af0bfcb49f73b6f0e363e209224264579c30440bf79bf7b004eb7d5697", NativePatcher.sha256(payload))
        val states = digests.keys.associateWith { fixtureState(original, it, payload) }
        assertEquals(digests, states.mapValues { NativePatcher.sha256(it.value) })
        assertContentEquals(ByteArray(36), states.getValue(setOf(Patch.Refresh)).copyOfRange(0x129e3a0, 0x129e3c4))

        fun checkOrders(input: ByteArray, order: List<Patch>) {
            for (patch in Patch.entries) {
                if (patch in order) {
                    assertFailsWith<PatchException> { patch.apply(input) }
                    continue
                }
                val next = order + patch
                val result = patch.apply(input)
                assertContentEquals(states.getValue(next.toSet()), result, next.toString())
                checkOrders(result, next)
            }
        }
        checkOrders(original, emptyList())
    }

    @Test
    fun `integration - reject mutations inside and outside patch locations`() {
        val original = EduVulcanArchive.read(EduVulcanBuild.nativePath)
        for ((offset, patch) in listOf(0xfb1f04 to Patch.Premium, 0xa08d60 to Patch.Messages, 0x87c95c to Patch.Refresh)) {
            val mutated = original.copyOf().also { it[offset] = it[offset].inc() }
            assertFailsWith<PatchException> { patch.apply(mutated) }
        }
        original[0x760000] = original[0x760000].inc()
        for (patch in Patch.entries) assertFailsWith<PatchException> { patch.apply(original) }
    }
}
