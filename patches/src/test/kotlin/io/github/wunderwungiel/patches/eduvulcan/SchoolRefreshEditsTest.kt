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
        edits.single { it.pattern.bytes.copyOfRange(32, 32 + it.before.size).contentEquals(hex(hooks.single { it.pc == pc }.before)) }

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
}
