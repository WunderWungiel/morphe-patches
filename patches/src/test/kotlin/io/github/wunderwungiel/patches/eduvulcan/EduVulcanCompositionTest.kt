package io.github.wunderwungiel.patches.eduvulcan

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.SupportedAbi
import io.github.wunderwungiel.patches.shared.native.NativePatcher
import io.github.wunderwungiel.patches.shared.native.NativeReplacement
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
        0x87c95c to "c2882814",
        0xb3fdb8 to "d37b1d1440003fd6197c1d14",
        0xb87a34 to "5d5c1c14",
        0xb87b60 to "205c1c14",
        0xb87c6c to "e55b1c14",
        0xb87c78 to "eb5b1c94f05b1c14",
        0xb87cc0 to "f15b1c14",
        0xbc6bc0 to "d9611b14",
        0xbc6bc8 to "e5611b14",
        0xc0fc48 to "ea3c1a140dd4f297f03c1a14",
        0xc106a8 to "6d3a1a1475d1f297733a1a14",
        0xc113ec to "37371a1424cef2973d371a14",
        0xc29248 to "7fda1914",
        0xc293a8 to "1dda1914",
        0xc37c24 to "269e1914",
        0xc37c28 to "2b9e1914",
        0xc37c3c to "559e1914",
        0xcf4d78 to "d9a61614",
        0xcf4e10 to "bba6161424a71694",
        0xd673b8 to "1ce01414",
        0xd6f070 to "d4c21414",
        0xd6f0d8 to "acc21414",
        0xd6f1c0 to "78c21414",
        0xd76348 to "9ba41414",
        0xd76d64 to "72a31414",
        0xd76ed4 to "10a31414",
        0xdc85c0 to "315b1314",
        0xdc85d8 to "395b1314",
        0xdc85f8 to "385b1314",
        0xdc8600 to "445b1314",
        0xdcf658 to "b73e1314",
        0xdcf65c to "bf3e1314",
        0xdcf6b4 to "a43e1314",
        0xdd0634 to "dc3a1314",
        0xdd0638 to "e43a1314",
        0xdd0690 to "c93a1314",
        0xdd1938 to "37361314",
        0xdd193c to "3f361314",
        0xdd1994 to "24361314",
        0xdd6ea8 to "32211314",
        0xdd6f08 to "28211314",
        0xdd7248 to "5d201314",
        0xdd7280 to "5d201314",
        0xdd7d60 to "b71d1314",
        0xdd7d64 to "ba1d1314",
        0xdd7d80 to "c91d1314",
        0xdd7dc4 to "941d1314",
        0xe19acc to "c2171214",
        0xe1d8c0 to "0c081214",
        0xe1d8c4 to "0f081214",
        0xe3443c to "6bad1114",
        0xe34484 to "62ad1114",
        0xe34488 to "6cad1114",
        0xe41b14 to "30721114",
        0xe41ba4 to "0b721114",
        0xe41c14 to "ec711114fa7111940b721114",
        0xe41c40 to "e7711114",
        0xe44864 to "bd6b1114",
        0xe44b58 to "7f6b1114",
        0xe44b94 to "766b1114",
        0xe46448 to "3d601114",
        0xe464d0 to "6960119479601114",
        0xf5f5d0 to "21fe0c14",
        0xf5f618 to "e1010054",
        0xf5f624 to "0cfe0c14",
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
        Patch.Refresh in state -> "a8fcb30000000000"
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
        val edit = RefreshEdits.edits.single { it.offset == 68 }
        val payload = (edit.replacement as NativeReplacement.Bytes).bytes
        assertEquals("a68033e08c50905de0576a79a646c7ccabff0ebf5725db9dcf75119a35621277", NativePatcher.sha256(payload))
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
