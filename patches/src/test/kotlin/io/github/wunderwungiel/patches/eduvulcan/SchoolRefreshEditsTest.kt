package io.github.wunderwungiel.patches.eduvulcan

import io.github.wunderwungiel.patches.shared.native.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.test.*

class SchoolRefreshEditsTest {
    private val payloadAt = 0x129e3c4
    private val payload get() = (RefreshEdits.edits.single { it.offset == 68 }.replacement as NativeReplacement.Bytes).bytes
    private val edits get() = SchoolRefreshEdits.edits
    private val NativeEdit.bytes get() = (replacement as NativeReplacement.Bytes).bytes

    private fun ByteArray.word(at: Int) = ByteBuffer.wrap(this, at, 4).order(ByteOrder.LITTLE_ENDIAN).int

    private val originals = mapOf(
        0xbc6bc0 to "a1835ff8",
        0xbc6bc8 to "ef031daa",
        0xc0fc48 to "22f002b80dd4f297a1035ff8",
        0xc106a8 to "22f002b875d1f297a1835ff8",
        0xc113ec to "22f002b824cef297a1835ff8",
        0xc37c24 to "9c8af397",
        0xc37c28 to "a0831ef8",
        0xc37c3c to "62f74091",
        0xcf4d78 to "a1035ff8",
        0xcf4e10 to "a1035ff808000094",
        0xd673b8 to "a0035ff8",
        0xdc85c0 to "e10300aa",
        0xdc85d8 to "ef031daa",
        0xdc85f8 to "a1835ff8",
        0xdc8600 to "ef031daa",
        0xdcf658 to "5eedf697",
        0xdcf65c to "a1835ff8",
        0xdcf6b4 to "ef031daa",
        0xdd0634 to "67e9f697",
        0xdd0638 to "a1835ff8",
        0xdd0690 to "ef031daa",
        0xdd1938 to "a6e4f697",
        0xdd193c to "a1835ff8",
        0xdd1994 to "ef031daa",
        0xdd6ea8 to "e10300aa",
        0xdd6f08 to "ef031daa",
        0xdd7248 to "61f76bf9",
        0xdd7280 to "ef031daa",
        0xdd7d60 to "f4fcf497",
        0xdd7d64 to "e10300aa",
        0xdd7d80 to "ef031daa",
        0xdd7dc4 to "a0835ff8",
        0xe3443c to "e00301aa",
        0xe34484 to "19d0f397",
        0xe34488 to "210080d2",
        0xd76ed4 to "f08dee97",
        0xd76d64 to "61f74091",
        0xd6f0d8 to "e10316aa",
        0xd6f070 to "a3035ff8",
        0xd6f1c0 to "35adee97",
        0xc293a8 to "bbc4f397",
        0xc29248 to "820080d2",
        0xd76348 to "e20300aa",
        0xe19acc to "61df4091",
        0xe1d8c0 to "75f3eb97",
        0xe1d8c4 to "a0831ef8",
        0xe44864 to "410080d2",
        0xe44b58 to "e00301aa",
        0xe44b94 to "a0835ff8",
        0xf5f5d0 to "e00316aa",
        0xf5f618 to "61000054",
        0xf5f624 to "e00316aa",
    )

    private fun hook(pc: Int) = edits.single { it.name.endsWith("(0x${pc.toString(16)})") }

    @Test
    fun `school hooks displace only the expected instructions and branch to the payload`() {
        assertEquals(originals.size, edits.size)
        for ((pc, original) in originals) {
            val edit = hook(pc)
            assertEquals(32, edit.offset)
            assertEquals(64, edit.pattern.bytes.size)
            assertContentEquals(hex(original), edit.before, edit.name)
            assertContentEquals(edit.before, edit.pattern.bytes.copyOfRange(32, 32 + edit.bytes.size))
            if (pc == 0xf5f618) {
                val branch = edit.bytes.word(0)
                assertEquals(0x54000001, branch and 0xff00001f.toInt()) // b.ne
                assertEquals(0xf5f654, pc + ((branch shl 8) shr 11))
                continue
            }
            for (offset in edit.bytes.indices step 4) {
                val word = edit.bytes.word(offset)
                val target = pc + offset + ((word shl 6) shr 4)
                assertEquals(if (offset == 4) 37 else 5, word ushr 26, edit.name)
                if (offset == 4 && pc != 0xcf4e10) {
                    assertEquals(0x8c4c80, target) // original Scaffold call
                } else {
                    assertTrue(target - payloadAt in payload.indices, edit.name)
                }
            }
        }
    }

    @Test
    fun `allocator return addresses follow the loaded image at every mapped call site`() {
        val expected = setOf(
            0xc0fc50, 0xc106b0, 0xc113f4, 0xdcf65c, 0xdd0638, 0xdd193c,
            0xdc85c0, 0xdc85f8, 0xbc6bc0, 0xdd6ea8, 0xdd7248, 0xdd7d64, 0xc37c28,
            0xd76348, 0xe1d8c4, 0xe44864, 0xe44b94,
            0xe34488, 0xd76d64, 0xd6f070, 0xc29248,
        )
        for (base in listOf(0x100000000L, 0x7f830ea000L)) {
            val targets = mutableSetOf<Int>()
            for (offset in payload.indices step 4) {
                val word = payload.word(offset)
                // Never synthesize LR with MOVZ/MOVK.
                assertNotEquals(0xd280001e.toInt(), word and 0xdf80001f.toInt())
                if (word and 0x9f00001f.toInt() != 0x9000001e.toInt()) continue
                val add = payload.word(offset + 4)
                assertEquals(0x910003de.toInt(), add and 0xffc003ff.toInt())
                val pageDelta = (((word shl 8) shr 11) and -4) or ((word ushr 29) and 3)
                val page = (base + payloadAt + offset) and -4096L
                val lr = page + pageDelta * 4096L + ((add ushr 10) and 0xfff)
                assertTrue(lr - base in 0..Int.MAX_VALUE.toLong())
                targets += (lr - base).toInt()
            }
            assertEquals(expected, targets)
        }
    }

    @Test
    fun `shared return pops Dart x15 and leaves hardware SP untouched`() {
        val returns = (payload.indices step 4).filter { payload.word(it) == 0xd65f03c0.toInt() }
        val end = returns.single() + 4
        assertContentEquals(hex("ef031daafd79c1a8c0035fd6"), payload.copyOfRange(end - 12, end))
    }

    @Test
    fun `manual sync validates the captured account state and controller before reloading`() {
        val pc = 0xcf4e10
        val start = pc + ((hook(pc).bytes.word(0) shl 6) shr 4) - payloadAt
        val dispatch = pc + 4 + ((hook(pc).bytes.word(4) shl 6) shr 4) - payloadAt
        val targets = (start until dispatch step 4).mapNotNull { offset ->
            val word = payload.word(offset)
            if (word ushr 26 == 5) payloadAt + offset + ((word shl 6) shr 4) else null
        }
        assertTrue(0xcf4e14 in targets)
        assertTrue(0xcf4e24 in targets)
        assertTrue(targets.all { it == 0xcf4e14 || it == 0xcf4e24 || it - payloadAt in payload.indices })
        val stale = dispatch - 4
        val guards = (start until stale step 4).mapNotNull { offset ->
            val word = payload.word(offset)
            when (word ushr 24) {
                0x54 -> if (offset + (((word shl 8) shr 11) and -4) == stale) word and 15 else null
                0x37 -> if (offset + (((word shl 13) shr 16) and -4) == stale) (word ushr 19) and 31 else null
                else -> null
            }
        }
        // Account, state, controller and Grades semester guards.
        assertEquals(listOf(1, 1, 0, 0, 2, 0, 0, 0, 2, 0, 0, 0, 1, 0, 1, 0, 1, 0, 1), guards)
        val reloads = mutableListOf<Int>()
        for (offset in dispatch until payload.size step 4) {
            val word = payload.word(offset)
            if (word ushr 26 != 5) continue
            val target = payloadAt + offset + ((word shl 6) shr 4)
            if (target in payloadAt until payloadAt + payload.size) continue
            reloads += target
            if (target == 0xd6f358) break
        }
        assertEquals(listOf(0xf5f5e8, 0xf5f584, 0xdc74b8, 0xcf4e34, 0xcf4e34, 0xd7291c, 0xd71ca0, 0xd70348, 0xe1c7e0, 0xb88b44, 0xd78350, 0xd6f358), reloads)
    }

    @Test
    fun `integration - school windows resolve uniquely and preserve normal synchronization`() {
        val original = EduVulcanArchive.read(EduVulcanBuild.nativePath)
        for (pc in originals.keys) {
            val edit = hook(pc)
            assertEquals(pc - edit.offset, edit.pattern.find(original, edit.name), edit.name)
            assertContentEquals(edit.before, original.copyOfRange(pc, pc + edit.bytes.size))
        }
        val patched = RefreshEdits.apply(original)
        // The stock Week event handler still passes synchronize:false. The account
        // method still creates the single-domain list, forces sync and awaits twice.
        assertContentEquals(hex("d0c20091"), patched.copyOfRange(0xf5f5b4, 0xf5f5b8))
        for (range in listOf(0xcf4d7c until 0xcf4e10, 0xcf4e18 until 0xcf4e2c)) {
            assertContentEquals(original.sliceArray(range), patched.sliceArray(range))
        }
        for (pc in listOf(0xcf4e0c, 0xcf4e20)) {
            assertEquals(0x12882e4, pc + ((patched.word(pc) shl 6) shr 4))
        }
    }

    @Test
    fun `grades and notes hooks resume at the original continuations and reach the linked helpers`() {
        val newHooks = mapOf(
            0xd76348 to "e20300aa",
            0xe19acc to "61df4091",
            0xe1d8c0 to "75f3eb97",
            0xe1d8c4 to "a0831ef8",
            0xe44864 to "410080d2",
            0xe44b58 to "e00301aa",
            0xe44b94 to "a0835ff8",
        )
        for ((pc, original) in newHooks) {
            val edit = hook(pc)
            assertEquals(4, edit.bytes.size, edit.name)
            assertContentEquals(hex(original), edit.before, edit.name)
            val branch = edit.bytes.word(0)
            assertEquals(5, branch ushr 26, edit.name)
            assertTrue(pc + ((branch shl 6) shr 4) in payloadAt until payloadAt + payload.size, edit.name)
        }
        fun branchTargets(): List<Int> = (payload.indices step 4).mapNotNull { offset ->
            val word = payload.word(offset)
            if (word ushr 26 == 5) payloadAt + offset + ((word shl 6) shr 4) else null
        }
        val targets = branchTargets().toSet()
        for (continuation in listOf(0xd7634c, 0xe44868, 0xe1d8c8, 0xe44b98, 0xe19ad0)) {
            assertTrue(continuation in targets, "missing continuation ${continuation.toString(16)}")
        }
        for (helper in listOf(0xb63c04, 0x91a694, 0x129d674, 0xd7291c, 0xd71ca0, 0xd70348, 0xe1c7e0, 0xb88b44)) {
            assertTrue(helper in targets, "missing helper ${helper.toString(16)}")
        }
    }

    @Test
    fun `grades and notes anchors reject one byte mutations without partial edits`() {
        for (pc in listOf(0xd76348, 0xe19acc, 0xe1d8c0, 0xe1d8c4, 0xe44864, 0xe44b58, 0xe44b94)) {
            val edit = hook(pc)
            val anchor = edit.pattern.bytes
            assertFailsWith<app.morphe.patcher.patch.PatchException> { edit.pattern.find(anchor + anchor, edit.name) }
            val changed = anchor.copyOf(maxOf(anchor.size, edit.offset + edit.before.size))
            changed[edit.offset] = changed[edit.offset].inc()
            val build = EduVulcanBuild.refreshBuilds(emptyList()).first().copy(
                originalSha256 = io.github.wunderwungiel.patches.shared.native.NativePatcher.sha256(changed),
                edits = listOf(edit),
            )
            assertFailsWith<app.morphe.patcher.patch.PatchException> {
                io.github.wunderwungiel.patches.shared.native.NativePatcher.apply(changed, listOf(build))
            }
        }
    }

    private val homeworkExamsWindows = mapOf(
        0xe3443c to "6057409100b845f920f000b860174191005841f9207001b8a0035ef820b000b8e00301aaef031daafd79c1a8c0035fd6614f419121b840f9020880d282a01194",
        0xe34484 to "e10300aaa2835ff8a3835df8a0831ff8641b41f92b5df69761df4091216842f919d0f397210080d2013001f861df4091216c42f901b001b8a1835ff801b000b8",
        0xe34488 to "a2835ff8a3835df8a0831ff8641b41f92b5df69761df4091216842f919d0f397210080d2013001f861df4091216c42f901b001b8a1835ff801b000b8ef031daa",
        0xd76ed4 to "00d445f920f004b860df409100a440f9203005b860e7409100ac40f920b001b8f08dee97a0831ff8d0c20091f00100f9e10300aaa2035ff86317419163a840f9",
        0xd76d64 to "a9ffed97013041b821801c8b207040b800801c8ba1835ef8a0831ff8b0c9fa9761f7409121f041f9a0031ef8a9c9fa97820080d2a0831df802f000b8a1835ff8",
        0xd6f0d8 to "64134191847c43f9dbb0f897d7b0f897e30300aaa0035cf8a3831ff860b000b8e10316aa820080d221b91494e20300aaa0835ff8a2031ff840f000b870134191",
        0xd6f070 to "020880d283b51494a3035ff861134191217443f9a0031df8020880d27db51494a3035ff861134191217843f9a0031ff8020880d277b51494a0831cf843b2f897",
        0xd6f1c0 to "601f71f9207002b86057409100d445f920b002b860df409100a440f920f002b835adee97a0031ff8d0820091be035ef8fe4100a9e10300aaa2835ff863134191",
        0xc293a8 to "00d445f920f004b860df409100a440f9203005b860e7409100ac40f920b001b8bbc4f397a0831ff8d0c20091be835df8fe4100a9e10300aaa2035ff863534191",
        0xc29248 to "64ff40f95536f397e10300aa7b00009461f7409121f041f9a0831ff874000094820080d2a0031ff802f000b8a1035ef8013001b8a3835ef86153419121a840f9",
    )

    private fun assertWindow(pc: Int) {
        val edit = hook(pc)
        assertContentEquals(hex(homeworkExamsWindows.getValue(pc)), edit.pattern.bytes, edit.name)
        assertContentEquals(hex(originals.getValue(pc)), edit.before, edit.name)
        assertEquals(4, edit.bytes.size, edit.name)
        val branch = edit.bytes.word(0)
        assertEquals(5, branch ushr 26, edit.name)
        val target = pc + ((branch shl 6) shr 4)
        assertTrue(target in payloadAt until payloadAt + payload.size, edit.name)
    }

    @Test
    fun `homework portrait empty and populated hooks pin their windows and destinations`() {
        for (pc in listOf(0xe3443c, 0xe34484, 0xe34488)) assertWindow(pc)
    }

    @Test
    fun `homework landscape hooks pin their windows and destinations`() {
        for (pc in listOf(0xd76ed4, 0xd76d64)) assertWindow(pc)
    }

    @Test
    fun `exams portrait hooks pin their windows and destinations`() {
        for (pc in listOf(0xd6f0d8, 0xd6f070, 0xd6f1c0)) assertWindow(pc)
    }

    @Test
    fun `exams landscape hooks pin their windows and destinations`() {
        for (pc in listOf(0xc293a8, 0xc29248)) assertWindow(pc)
    }

    @Test
    fun `homework and exams anchors reject one byte mutations without partial edits`() {
        for (pc in homeworkExamsWindows.keys) {
            val edit = hook(pc)
            val anchor = edit.pattern.bytes
            assertFailsWith<app.morphe.patcher.patch.PatchException> { edit.pattern.find(anchor + anchor, edit.name) }
            val changed = anchor.copyOf(maxOf(anchor.size, edit.offset + edit.before.size))
            changed[edit.offset] = changed[edit.offset].inc()
            val build = EduVulcanBuild.refreshBuilds(emptyList()).first().copy(
                originalSha256 = io.github.wunderwungiel.patches.shared.native.NativePatcher.sha256(changed),
                edits = listOf(edit),
            )
            assertFailsWith<app.morphe.patcher.patch.PatchException> {
                io.github.wunderwungiel.patches.shared.native.NativePatcher.apply(changed, listOf(build))
            }
        }
    }

    @Test
    fun `homework and exams hooks resume at original continuations and reach linked helpers`() {
        fun branchTargets(): Set<Int> = (payload.indices step 4).mapNotNull { offset ->
            val word = payload.word(offset)
            if (word ushr 26 == 5) payloadAt + offset + ((word shl 6) shr 4) else null
        }.toSet()
        val targets = branchTargets()
        for (continuation in listOf(0xe3448c, 0xd76ed8, 0xd76d68, 0xd6f0dc, 0xd6f074, 0xd6f1c4, 0xc293ac, 0xc2924c)) {
            assertTrue(continuation in targets, "missing continuation ${continuation.toString(16)}")
        }
        for (helper in listOf(0xb284e8, 0x91a694, 0xd78350, 0xd6f358)) {
            assertTrue(helper in targets, "missing helper ${helper.toString(16)}")
        }
    }

    @Test
    fun `grades pull resets the reused closure context before snapshotting`() {
        // stur w22, [x9, #0x17] then ldur w10, [x9, #0x1b]. The Context survives
        // the pull, so a later pull must start again at the first provider lookup.
        val reset = hex("367101b82ab141b8")
        assertEquals(1, (0..payload.size - reset.size step 4).count {
            payload.copyOfRange(it, it + reset.size).contentEquals(reset)
        })
    }
}
