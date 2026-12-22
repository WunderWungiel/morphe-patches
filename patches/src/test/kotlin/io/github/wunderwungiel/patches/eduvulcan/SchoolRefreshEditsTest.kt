package io.github.wunderwungiel.patches.eduvulcan

import app.morphe.patcher.patch.PatchException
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

    private fun Int.branch(pc: Int, link: Boolean = false): Int {
        assertEquals(if (link) 37 else 5, this ushr 26, pc.toString(16))
        return pc + ((this shl 6) shr 4)
    }

    private class Hook(
        val pc: Int,
        val replacement: String,
        val before: String,
        val scaffold: Boolean = false,
    )

    private val hooks = listOf(
        Hook(0xc0fc48, "ec3a1a140dd4f297f33a1a14", "22f002b80dd4f297a1035ff8", scaffold = true),
        Hook(0xc106a8, "9d381a1475d1f297a4381a14", "22f002b875d1f297a1835ff8", scaffold = true),
        Hook(0xc113ec, "95351a1424cef2979c351a14", "22f002b824cef297a1835ff8", scaffold = true),
        Hook(0xf5f5b4, "d0820091", "d0c20091"),
        Hook(0xf5f5d0, "01000014", "e00316aa"),
    )

    private fun hook(pc: Int): NativeEdit =
        edits.single { it.name.endsWith("(0x${pc.toString(16)})") }

    private fun targetAt(edit: NativeEdit, pc: Int, offset: Int, link: Boolean = false): Int =
        edit.bytes.word(offset).branch(pc + offset, link) - payloadAt

    private fun assertWrapper(hook: Hook) {
        val edit = hook(hook.pc)
        assertEquals(hex(hook.replacement).toList(), edit.bytes.toList())
        assertContentEquals(hex(hook.before), edit.before)
        assertEquals(64, edit.pattern.bytes.size)
        assertEquals(32, edit.offset)
        assertContentEquals(edit.before, edit.pattern.bytes.copyOfRange(32, 44))
        val entry = targetAt(edit, hook.pc, 0)
        assertTrue(entry in payload.indices)
        assertEquals(0xb802f022.toInt(), payload.word(entry)) // stur w2, [x1, #0x2f]
        assertEquals(0x9140e769.toInt(), payload.word(entry + 4)) // add x9, x27, #0x39, lsl #12
        assertEquals(0xb9415929.toInt(), payload.word(entry + 8)) // ldr w9, [x9, #0x158]
        assertEquals(0xb801f029.toInt(), payload.word(entry + 12)) // stur w9, [x1, #0x1f] physics
        assertEquals(0xb8abc4, payload.word(entry + 32).branch(payloadAt + entry + 32))
        assertEquals(0x8c4c80, edit.bytes.word(4).branch(hook.pc + 4, link = true))
        val dispatch = targetAt(edit, hook.pc, 8)
        assertTrue(dispatch in payload.indices)
        assertEquals(0xf85d83a9.toInt(), payload.word(dispatch)) // ldur x9, [x29, #-0x28]
        val branchTargets = (entry until payload.size step 4).mapNotNull { i ->
            val word = payload.word(i)
            if (word ushr 26 == 5) word.branch(payloadAt + i) else null
        }
        assertTrue(0x129c280 in branchTargets) // AllocateContext
        assertTrue(0x129c660 in branchTargets) // AllocateClosure1
    }

    @Test
    fun `attendance week vacation wrapper pins the window, child, physics and scaffold continuation`() {
        assertWrapper(hooks[0])
    }

    @Test
    fun `attendance week loaded wrapper pins the window, child, physics and scaffold continuation`() {
        assertWrapper(hooks[1])
    }

    @Test
    fun `attendance week loading branch wrapper pins the window, child, physics and scaffold continuation`() {
        assertWrapper(hooks[2])
    }

    @Test
    fun `attendance week refresh forces sync and returns its future`() {
        val force = hook(0xf5f5b4)
        assertEquals(hex("d0820091").toList(), force.bytes.toList())
        assertEquals(0x910082d0.toInt(), force.bytes.word(0)) // add x16, x22, #0x20 (true)
        assertContentEquals(hex("d0c20091"), force.before) // original false
        assertEquals(32, force.offset)

        val returned = hook(0xf5f5d0)
        assertEquals(0xf5f5d4, returned.bytes.word(0).branch(0xf5f5d0))
        assertEquals(1, returned.bytes.word(0) and 0x3ffffff)
        assertContentEquals(hex("e00316aa"), returned.before) // mov x0, x22
    }

    @Test
    fun `attendance refresh callback targets week onRefresh, awaits its future and catches marked errors`() {
        val hook = RefreshEdits.edits.single { it.before.contentEquals(hex("403f40f9")) }
        val callback = hook.bytes.word(0).branch(0xe46448) - payloadAt
        assertTrue(callback in payload.indices)
        val branches = (0 until payload.size step 4).mapNotNull { i ->
            val word = payload.word(i)
            if (word ushr 26 == 5) word.branch(payloadAt + i) else null
        }
        assertTrue(0xf5f584 in branches) // week onRefresh
        assertTrue(0xe464d8 in branches) // await returned future
        assertTrue(0x8f6b80 in branches) // cubit read
        val classify = (0 until payload.size step 4).first { i ->
            payload.word(i) == 0xf8407002.toInt() && payload.word(i + 4) == 0xf81f83bf.toInt()
        }
        val classifyBytes = payload.copyOfRange(classify, classify + 0x50)
        assertTrue(classifyBytes.toList().windowed(4, 4).any { it == hex("c9c20091").toList() }) // add x9, x22, #0x30
    }

    @Test
    fun `modified school anchors fail closed`() {
        for (h in hooks) {
            val edit = hook(h.pc)
            assertFailsWith<PatchException> { edit.pattern.find(edit.pattern.bytes + edit.pattern.bytes, edit.name) }
            val changed = edit.pattern.bytes.copyOf()
            changed[32] = changed[32].inc()
            assertFailsWith<PatchException> { edit.pattern.find(changed, edit.name) }
        }
    }

    @Test
    fun `integration - resolved school windows match the analyzed archive and mutations reject`() {
        val original = EduVulcanArchive.read(EduVulcanBuild.nativePath)
        for (h in hooks) {
            val edit = hook(h.pc)
            assertEquals(h.pc - 32, edit.pattern.find(original, edit.name))
            assertContentEquals(hex(h.before), original.copyOfRange(h.pc, h.pc + edit.before.size))
        }
        for (h in hooks) {
            val mutated = original.copyOf()
            val edit = hook(h.pc)
            val at = edit.pattern.find(original, edit.name)
            mutated[at + 32] = mutated[at + 32].inc()
            assertFailsWith<PatchException> { RefreshEdits.apply(mutated) }
        }
    }

    private data class NewHook(val name: String, val pc: Int, val anchor: String, val before: String, val after: String, val target: Int)

    private val newHooks = listOf(
        NewHook(
            "School announcements alloc (0xc37c60)",
            0xc37c60,
            "426445f963f74091636845f964ef4091846045f9da77f39761f74091216c45f9" +
                "fd38f297a1835ff801b001b8c1820091013001b8a1835ef801b000b8ef031daa",
            "fd38f297",
            "e99c1914",
            0x129f004,
        ),
        NewHook(
            "School announcements return (0xc37c64)",
            0xc37c64,
            "63f74091636845f964ef4091846045f9da77f39761f74091216c45f9fd38f297" +
                "a1835ff801b001b8c1820091013001b8a1835ef801b000b8ef031daafd79c1a8",
            "a1835ff8",
            "ec9c1914",
            0x129f014,
        ),
        NewHook(
            "School announcements wrap (0xc37c7c)",
            0xc37c7c,
            "216c45f9fd38f297a1835ff801b001b8c1820091013001b8a1835ef801b000b8" +
                "ef031daafd79c1a8c0035fd629851994caffff1769d3409129f141f9ef861994",
            "ef031daa",
            "119d1914",
            0x129f0c0,
        ),
        NewHook(
            "Attendance week landscape vacation alloc (0xdcf658)",
            0xdcf658,
            "61af72f901331394e10300aaa0035ff8a1831ff820f000b8400080d220b000b8" +
                "5eedf697a1835ff8017005b861f76bf901b000b8c1c2009101f000b8013002b8",
            "5eedf697",
            "a13e1314",
            0x129f0dc,
        ),
        NewHook(
            "Attendance week landscape vacation return (0xdcf65c)",
            0xdcf65c,
            "01331394e10300aaa0035ff8a1831ff820f000b8400080d220b000b85eedf697" +
                "a1835ff8017005b861f76bf901b000b8c1c2009101f000b8013002b81fb002f8",
            "a1835ff8",
            "a43e1314",
            0x129f0ec,
        ),
        NewHook(
            "Attendance week landscape vacation wrap (0xdcf6b4)",
            0xdcf6b4,
            "21d445f901f004b861df409121a440f9013005b861e7409121ac40f901b001b8" +
                "ef031daafd79c1a8c0035fd69b26139475ffff17fd79bfa9fd030faa06000094",
            "ef031daa",
            "b23e1314",
            0x129f17c,
        ),
        NewHook(
            "Attendance week landscape loaded alloc (0xdd0634)",
            0xdd0634,
            "61af72f90a2f1394e10300aaa0035ff8a1831ff820f000b8400080d220b000b8" +
                "67e9f697a1835ff8017005b861f76bf901b000b8c1c2009101f000b8013002b8",
            "67e9f697",
            "d93a1314",
            0x129f198,
        ),
        NewHook(
            "Attendance week landscape loaded return (0xdd0638)",
            0xdd0638,
            "0a2f1394e10300aaa0035ff8a1831ff820f000b8400080d220b000b867e9f697" +
                "a1835ff8017005b861f76bf901b000b8c1c2009101f000b8013002b81fb002f8",
            "a1835ff8",
            "dc3a1314",
            0x129f1a8,
        ),
        NewHook(
            "Attendance week landscape loaded wrap (0xdd0690)",
            0xdd0690,
            "21d445f901f004b861df409121a440f9013005b861e7409121ac40f901b001b8" +
                "ef031daafd79c1a8c0035fd6a42213946dffff17fd79bfa9fd030faaefa100d1",
            "ef031daa",
            "ea3a1314",
            0x129f238,
        ),
        NewHook(
            "Attendance week landscape loading alloc (0xdd1938)",
            0xdd1938,
            "61af72f9492a1394e10300aaa0035ff8a1831ff820f000b8400080d220b000b8" +
                "a6e4f697a1835ff8017005b861f76bf901b000b8c1c2009101f000b8013002b8",
            "a6e4f697",
            "47361314",
            0x129f254,
        ),
        NewHook(
            "Attendance week landscape loading return (0xdd193c)",
            0xdd193c,
            "492a1394e10300aaa0035ff8a1831ff820f000b8400080d220b000b8a6e4f697" +
                "a1835ff8017005b861f76bf901b000b8c1c2009101f000b8013002b81fb002f8",
            "a1835ff8",
            "4a361314",
            0x129f264,
        ),
        NewHook(
            "Attendance week landscape loading wrap (0xdd1994)",
            0xdd1994,
            "21d445f901f004b861df409121a440f9013005b861e7409121ac40f901b001b8" +
                "ef031daafd79c1a8c0035fd6e31d139475ffff17fd79bfa9fd030faaef4100d1",
            "ef031daa",
            "58361314",
            0x129f2f4,
        ),
        NewHook(
            "Attendance year landscape empty alloc (0xdd6ea4)",
            0xdd6ea4,
            "61af72f9ee141394e10300aaa0035ff8a1831ef820f000b8400080d220b000b8" +
                "4bcff697e10300aaa0835ef8207005b863f76bf923b000b8c4c2009124f000b8",
            "4bcff697",
            "1b211314",
            0x129f310,
        ),
        NewHook(
            "Attendance year landscape empty return (0xdd6ea8)",
            0xdd6ea8,
            "ee141394e10300aaa0035ff8a1831ef820f000b8400080d220b000b84bcff697" +
                "e10300aaa0835ef8207005b863f76bf923b000b8c4c2009124f000b8243002b8",
            "e10300aa",
            "1e211314",
            0x129f320,
        ),
        NewHook(
            "Attendance year landscape empty wrap (0xdd6f08)",
            0xdd6f08,
            "26f004b867df4091e7a440f9273005b860e7409100ac40f920b001b8e00301aa" +
                "ef031daafd79c1a8c0035fd6a8835ff863f76bf9c4c20091651f71f966574091",
            "ef031daa",
            "27211314",
            0x129f3a4,
        ),
        NewHook(
            "Attendance year landscape full alloc (0xdd7244)",
            0xdd7244,
            "421040f9223002b86257409142e845f922b002b83ff002f8a2035ff822b000b8" +
                "7032f69761f76bf901b000b8c1c2009101f000b8a1835ff8013002b8611f71f9",
            "7032f697",
            "5f201314",
            0x129f3c0,
        ),
        NewHook(
            "Attendance year landscape full return (0xdd7248)",
            0xdd7248,
            "223002b86257409142e845f922b002b83ff002f8a2035ff822b000b87032f697" +
                "61f76bf901b000b8c1c2009101f000b8a1835ff8013002b8611f71f9017002b8",
            "61f76bf9",
            "62201314",
            0x129f3d0,
        ),
        NewHook(
            "Attendance year landscape full wrap (0xdd7280)",
            0xdd7280,
            "611f71f9017002b86157409121d445f901b002b861df409121a440f901f002b8" +
                "ef031daafd79c1a8c0035fd6a8071394bbfeff17822390d20240a0f2d5131314",
            "ef031daa",
            "75201314",
            0x129f454,
        ),
        NewHook(
            "Attendance year portrait wrap return (0xbc6bc0)",
            0xbc6bc0,
            "2afdee97e10300aaa0835ff820b000b864a741f90d81f797a0831ff81f000094" +
                "a1835ff801b000b8ef031daafd79c1a8c0035fd656491b94c9ffff17fd79bfa9",
            "a1835ff8",
            "2c621b14",
            0x129f470,
        ),
        NewHook(
            "Attendance year portrait wrap epilogue (0xbc6bc8)",
            0xbc6bc8,
            "a0835ff820b000b864a741f90d81f797a0831ff81f000094a1835ff801b000b8" +
                "ef031daafd79c1a8c0035fd656491b94c9ffff17fd79bfa9fd030faaef2100d1",
            "ef031daa",
            "4e621b14",
            0x129f500,
        ),
        NewHook(
            "Attendance year portrait list physics (0xdd7dc4)",
            0xdd7dc4,
            "a0831ff8dccff797e10300aaa2835ff8a3035bf8a0831ff8641b41f9d9cef797" +
                "a0835ff8ef031daafd79c1a8c0035fd6d6041394dcfeff1769234091299547f9",
            "a0835ff8",
            "d71d1314",
            0x129f520,
        ),
        NewHook(
            "Attendance year portrait empty alloc (0xdd7d60)",
            0xdd7d60,
            "001040f9203002b86057409100e845f920b002b83ff002f8a0035ff820b000b8" +
                "f4fcf497e10300aa60bf419100ac42f920f000b8a0835ff820b000b8e00301aa",
            "f4fcf497",
            "f51d1314",
            0x129f534,
        ),
        NewHook(
            "Attendance year portrait empty return (0xdd7d64)",
            0xdd7d64,
            "203002b86057409100e845f920b002b83ff002f8a0035ff820b000b8f4fcf497" +
                "e10300aa60bf419100ac42f920f000b8a0835ff820b000b8e00301aaef031daa",
            "e10300aa",
            "f81d1314",
            0x129f544,
        ),
        NewHook(
            "Attendance year portrait empty wrap (0xdd7d80)",
            0xdd7d80,
            "f4fcf497e10300aa60bf419100ac42f920f000b8a0835ff820b000b8e00301aa" +
                "ef031daafd79c1a8c0035fd6203001b8e30301aa61bf419121b042f9020880d2",
            "ef031daa",
            "071e1314",
            0x129f59c,
        ),
        NewHook(
            "Attendance month empty return (0xdc85c0)",
            0xdc85c0,
            "81000054600b419100a046f903000014600b419100a446f9a0831ff8bc1df997" +
                "e10300aaa0835ff820b000b8c0c2009120f000b8e00301aaef031daafd79c1a8",
            "e10300aa",
            "fd5b1314",
            0x129f5b4,
        ),
        NewHook(
            "Attendance month empty wrap (0xdc85d8)",
            0xdc85d8,
            "a0831ff8bc1df997e10300aaa0835ff820b000b8c0c2009120f000b8e00301aa" +
                "ef031daafd79c1a8c0035fd610000094a0831ff81f00166b2001005409000094",
            "ef031daa",
            "1b5c1314",
            0x129f644,
        ),
        NewHook(
            "Attendance month populated return (0xdc85f8)",
            0xdc85f8,
            "ef031daafd79c1a8c0035fd610000094a0831ff81f00166b2001005409000094" +
                "a1835ff801b000b8ef031daafd79c1a8c0035fd6c8421394d1ffff17ee431394",
            "a1835ff8",
            "1b5c1314",
            0x129f664,
        ),
        NewHook(
            "Attendance month populated wrap (0xdc8600)",
            0xdc8600,
            "c0035fd610000094a0831ff81f00166b2001005409000094a1835ff801b000b8" +
                "ef031daafd79c1a8c0035fd6c8421394d1ffff17ee431394822394d24241a0f2",
            "ef031daa",
            "3d5c1314",
            0x129f6f4,
        ),
        NewHook(
            "Attendance month list physics (0xd673b8)",
            0xd673b8,
            "b0835ef8f00100f9e10300aaa2835ff8a3035cf864774191840844f95c91f997" +
                "a0035ff8ef031daafd79c1a8c0035fd659c714942fffff17824386d24240a0f2",
            "a0035ff8",
            "d7e01414",
            0x129f714,
        ),
        NewHook(
            "Async await resume (0xe464e0)",
            0xe464e0,
            "6313419163c447f964534091846c42f96ba0ea97e10300aaa1831ef882071194" +
                "e00316aadd061114114b1194d5ffff17fd79bfa9fd030faaef8100d1b6831ff8",
            "e00316aa",
            "b0621114",
            0x129efa0,
        ),
        NewHook(
            "Attendance month refresh return (0xf5f50c)",
            0xf5f50c,
            "10e70c94faffff17fd79bfa9fd030faa502740f9ff0110ebc9000054ec9ff997" +
                "e00316aaef031daafd79c1a8c0035fd604e70c94faffff17fd79bfa9fd030faa",
            "e00316aa",
            "01000014",
            0xf5f510,
        ),
        NewHook(
            "Attendance year refresh domain branch (0xf5f618)",
            0xf5f618,
            "a1831ff8502740f9ff0110eb8901005461c77df90cbde197703b7df91f00106b" +
                "61000054a1835ff8c497f197e00316aaef031daafd79c1a8c0035fd6bee60c94",
            "61000054",
            "e1010054",
            0xf5f654,
        ),
        NewHook(
            "Attendance year refresh return (0xf5f624)",
            0xf5f624,
            "8901005461c77df90cbde197703b7df91f00106b61000054a1835ff8c497f197" +
                "e00316aaef031daafd79c1a8c0035fd6bee60c94f4ffff17fd79bfa9fd030faa",
            "e00316aa",
            "01000014",
            0xf5f628,
        ),
    )

    private fun newEdit(hook: NewHook): NativeEdit =
        edits.single { it.pattern.bytes.contentEquals(hex(hook.anchor)) }

    private fun branchDestination(word: Int, pc: Int): Int {
        if (word ushr 26 == 5) return pc + ((word shl 6) shr 4)
        assertEquals(0x54, word ushr 24, pc.toString(16))
        val imm = (word ushr 5) and 0x7ffff
        val signed = if (imm and 0x40000 != 0) imm - 0x80000 else imm
        return pc + (signed shl 2)
    }

    private fun payloadBranch(offset: Int): Int =
        branchDestination(payload.word(offset), payloadAt + offset)

    @Test
    fun `new school and attendance hooks pin windows, replacements and branch targets`() {
        assertEquals(hooks.size + newHooks.size, edits.size)
        for (h in newHooks) {
            val edit = newEdit(h)
            assertEquals(h.name, edit.name)
            assertEquals(32, edit.offset)
            assertEquals(64, edit.pattern.bytes.size, h.name)
            assertContentEquals(hex(h.anchor), edit.pattern.bytes, h.name)
            assertContentEquals(hex(h.before), edit.before, h.name)
            assertContentEquals(hex(h.after), edit.bytes, h.name)
            assertEquals(h.target, branchDestination(edit.bytes.word(0), h.pc), h.name)
        }
    }

    @Test
    fun `new hook windows are unique and reject changed anchors`() {
        for (h in newHooks) {
            val edit = newEdit(h)
            val anchor = edit.pattern.bytes
            assertFailsWith<PatchException> { edit.pattern.find(anchor + anchor, edit.name) }
            for (at in intArrayOf(0, 31, 32, 63)) {
                val changed = anchor.copyOf()
                changed[at] = changed[at].inc()
                assertFailsWith<PatchException> { edit.pattern.find(changed, edit.name) }
            }
        }
    }

    @Test
    fun `new payload routes school, attendance and async continuations`() {
        val common = payloadAt + 0x7a0
        val finish = payloadAt + 0x9f4
        fun branch(offset: Int, expected: Int) = assertEquals(expected, payloadBranch(offset), offset.toString(16))
        // Shared wrapper stages, option setup, late component initialization and closure handoff.
        branch(0x7a8, payloadAt + 0x7e0)
        branch(0x7b0, payloadAt + 0x804)
        branch(0x7b8, payloadAt + 0x858)
        branch(0x7c0, payloadAt + 0x8b0)
        branch(0x7c8, payloadAt + 0x8d4)
        branch(0x7d0, payloadAt + 0x900)
        branch(0x7d8, payloadAt + 0x960)
        branch(0x7dc, payloadAt + 0x99c)
        branch(0x7f4, 0xb63c04)
        branch(0x854, common)
        branch(0x860, payloadAt + 0x890)
        branch(0x868, payloadAt + 0x890)
        branch(0x880, payloadAt + 0x88c)
        branch(0x888, payloadAt + 0x890)
        branch(0x894, payloadAt + 0x8a4)
        branch(0x8a0, 0x87ecac)
        branch(0x8ac, 0xb8abc4)
        branch(0x8d0, 0x87e8bc)
        branch(0x8f0, 0x1288d84)
        branch(0x8fc, 0xb8abc4)
        branch(0x95c, 0x129c280)
        branch(0x998, 0x129c660)
        // Callback dispatch, two-phase Month/Year sync and resume paths.
        branch(0xa0c, payloadAt + 0xa44)
        branch(0xa1c, payloadAt + 0xa60)
        branch(0xa2c, payloadAt + 0xa78)
        branch(0xa3c, payloadAt + 0xa98)
        branch(0xa40, 0xe4644c)
        branch(0xa5c, 0xe464d0)
        branch(0xa74, 0xe464d0)
        branch(0xa94, 0xe464d0)
        branch(0xab4, 0xe464d0)
        branch(0xb08, payloadAt + 0x258)
        branch(0xb14, payloadAt + 0x258)
        branch(0xb38, 0xe464d0)
        branch(0xb44, payloadAt + 0xb7c)
        branch(0xb54, payloadAt + 0xb80)
        branch(0xb64, payloadAt + 0xb84)
        branch(0xb74, payloadAt + 0xb88)
        branch(0xb78, 0xb878a8)
        branch(0xb7c, 0xb8b40c)
        branch(0xb80, 0xcf4d30)
        branch(0xb84, 0xf5f4f4)
        branch(0xb88, 0xf5f5e8)
        branch(0xbcc, 0xb3fdbc)
        branch(0xbd8, 0xb3fdbc)
        branch(0xc10, 0xe464e4)
        branch(0xc3c, 0xe464d0)
        // School announcements wrapper.
        branch(0xc4c, 0x8c6054)
        branch(0xc70, 0xc37c7c)
        branch(0xce8, common)
        branch(0xcf8, common)
        branch(0xd14, 0x129c280)
        // Attendance week landscape branches.
        branch(0xd24, 0xb8abd0)
        branch(0xd34, 0xdcf660)
        branch(0xda4, common)
        branch(0xdb4, common)
        branch(0xdd0, 0x129c280)
        branch(0xde0, 0xb8abd0)
        branch(0xdf0, 0xdd063c)
        branch(0xe60, common)
        branch(0xe70, common)
        branch(0xe8c, 0x129c280)
        branch(0xe9c, 0xb8abd0)
        branch(0xeac, 0xdd1940)
        branch(0xf1c, common)
        branch(0xf2c, common)
        branch(0xf48, 0x129c280)
        // Attendance year landscape and portrait branches.
        branch(0xf58, 0xb8abd0)
        branch(0xf68, 0xdd6eac)
        branch(0xfcc, common)
        branch(0xfdc, common)
        branch(0xff8, 0x129c280)
        branch(0x1008, 0xb63c04)
        branch(0x1018, 0xdd724c)
        branch(0x107c, common)
        branch(0x108c, common)
        branch(0x10a8, 0x129c280)
        branch(0x10c8, 0xbc6bc4)
        branch(0x1124, common)
        branch(0x1138, common)
        branch(0x1158, 0x129c280)
        branch(0x116c, 0xdd7dc8)
        branch(0x117c, 0xb17130)
        branch(0x118c, 0xdd7d68)
        branch(0x11d4, finish)
        branch(0x11ec, 0xb63c04)
        // Attendance month branches and list physics.
        branch(0x120c, 0xdc85c4)
        branch(0x1268, common)
        branch(0x127c, common)
        branch(0x129c, 0x129c280)
        branch(0x12bc, 0xdc85fc)
        branch(0x1318, common)
        branch(0x132c, common)
        branch(0x134c, 0x129c280)
        branch(0x1360, 0xd673bc)
    }

    @Test
    fun `integration - new windows resolve on the analyzed archive and mutated anchors reject`() {
        val original = EduVulcanArchive.read(EduVulcanBuild.nativePath)
        for (h in newHooks) {
            val edit = newEdit(h)
            assertEquals(h.pc - 32, edit.pattern.find(original, edit.name), h.name)
            assertContentEquals(hex(h.before), original.copyOfRange(h.pc, h.pc + 4), h.name)
        }
        for (h in newHooks) {
            val edit = newEdit(h)
            val mutated = original.copyOf()
            mutated[h.pc] = mutated[h.pc].inc()
            val build = EduVulcanBuild.refreshBuilds(emptyList()).first().copy(
                originalSha256 = NativePatcher.sha256(mutated),
                edits = listOf(edit),
            )
            val failure = assertFailsWith<PatchException> { NativePatcher.applyBuild(mutated, build) }
            assertFalse(failure.message.orEmpty().contains("Invalid or overlapping"))
            assertTrue(failure.message.orEmpty().contains("Could not find native target"), failure.message)
        }
    }

}
