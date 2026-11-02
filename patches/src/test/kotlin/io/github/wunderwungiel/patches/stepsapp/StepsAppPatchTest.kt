package io.github.wunderwungiel.patches.stepsapp

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.Opcodes
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import io.github.wunderwungiel.patches.util.AppArchive
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.nio.file.Files
import kotlin.test.*
import org.junit.jupiter.api.Assumptions.assumeTrue

class StepsAppPatchTest {
    @Test
    fun `protected reader preserves modified UTF-8 including empty null and surrogate characters`() {
        for (text in listOf("", "plain", "a\u0000b", "Zażółć 😀")) {
            val bytes = ByteArray(2048)
            fun address(at: Int, target: Int) {
                val raw = target.toLong() xor (bytes.size.toLong() xor 0xffffffffL)
                repeat(4) { bytes[at + it] = (raw ushr (8 * it)).toByte() }
            }
            address(0, 16)
            address(16, 64)
            address(20, 1024)
            repeat(256) { bytes[1024 + it] = (it * 17).toByte() }
            val stream = ByteArrayOutputStream()
            DataOutputStream(stream).use { it.writeUTF(text) }
            val utf = stream.toByteArray()
            val length = utf.size - 2
            bytes[64] = (length xor bytes[1024].toInt()).toByte()
            bytes[65] = ((length ushr 8) xor bytes[1025].toInt()).toByte()
            for (i in 2 until utf.size) bytes[64 + i] = (utf[i].toInt() xor bytes[1024 + (i and 255)].toInt()).toByte()
            assertEquals(text, PairipStrings.Reader(bytes).string(0))
        }
        val reader = PairipStrings.Reader(ByteArray(16))
        assertFailsWith<PatchException> { reader.u32(14) }
        assertFailsWith<PatchException> { reader.u16(-1) }
        assertFailsWith<PatchException> { reader.array(0, 1) }
        assertFailsWith<PatchException> { PairipStrings.recover(ByteArray(16)) }
        assertFailsWith<PatchException> { PairipStrings.recoverDex(ByteArray(16)) }
    }

    @Test
    fun `bundle includes pinned native dependency and small runtime helper`() {
        assertTrue(unlockPremiumPatch.default)
        assertNull(removePairipPatch.name)
        assertTrue(StepsAppBuild.compatibility.targets.all { !it.isExperimental })
        assertTrue(removePairipPatch in unlockPremiumPatch.dependencies)
        val stock = javaClass.getResourceAsStream("/stepsapp/librenderscript-toolkit.so")!!.use { it.readBytes() }
        StepsAppBuild.requireHash(stock, StepsAppBuild.stockNativeSha256, "bundled native")
        val runtime = javaClass.getResourceAsStream("/extensions/stepsapp/runtime.rve")!!.use { it.readBytes() }
        val classes = dex(runtime)
        assertEquals(setOf("Lio/github/wunderwungiel/patches/stepsapp/runtime/TransportCompletion;"), classes.map { it.type }.toSet())
    }

    @Test
    fun `resource inventory includes staged split files and unstaged archive entries without duplicates`() {
        val root = Files.createTempDirectory("stepsapp-resources").toFile()
        try {
            val libs = root.resolve("lib")
            libs.resolve("arm64-v8a/libpairipcore.so").apply { parentFile.mkdirs() }.writeBytes(byteArrayOf(1))
            val archiveEntries = listOf("lib/arm64-v8a/librenderscript-toolkit.so")
            val entries = StepsAppResources.entries(archiveEntries, libs, "lib")
            assertEquals((archiveEntries + "lib/arm64-v8a/libpairipcore.so").toSet(), entries.toSet())
            assertEquals(emptyList(), StepsAppResources.otherArchitectureDirectories(entries))
            assertEquals(emptyList(), StepsAppResources.otherArchitectureDirectories(
                StepsAppResources.entries(emptyList(), libs, "lib")))
            assertEquals(entries, StepsAppResources.entries(entries, libs, "lib"))
            assertFailsWith<PatchException> { StepsAppResources.otherArchitectureDirectories(emptyList()) }
            val error = assertFailsWith<PatchException> {
                StepsAppResources.otherArchitectureDirectories(listOf("lib/x86/libpairipcore.so"))
            }
            assertContains(error.message!!, "Found native architectures: x86")
            assertEquals(listOf("lib/armeabi-v7a/", "lib/x86/"), StepsAppResources.otherArchitectureDirectories(
                entries + listOf("lib/x86/libpairipcore.so", "lib/x86/libother.so", "lib/armeabi-v7a/libpairipcore.so")))

            val assets = root.resolve("assets")
            assets.resolve("vm-program").apply { parentFile.mkdirs() }.writeBytes(byteArrayOf(0, 73, 65, 80, 2))
            assertEquals(listOf("assets/vm-program"), StepsAppResources.entries(emptyList(), assets, "assets"))
            assertEquals(archiveEntries, StepsAppResources.entries(archiveEntries, root.resolve("absent"), "lib"))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun `integration - restore complete protected inventory and validate generated references`() {
        val path = System.getProperty("stepsapp.test.archive")
        assumeTrue(!path.isNullOrBlank(), "Set STEPSAPP_TEST_ARCHIVE to the authorized original")
        AppArchive(path!!).use { archive ->
            StepsAppBuild.inputHashes.forEach { (name, hash) -> StepsAppBuild.requireHash(archive.read(name), hash, name) }
            val asset = archive.read(StepsAppBuild.startupAsset)
            val strings = PairipStrings.recover(asset)
            assertEquals(32, strings.size)
            assertEquals(1475, strings.values.sumOf { it.size })
            assertEquals(", unsubscribeDetectedAt=", strings.getValue("Lcom/stepsappgmbh/api/base/cyKM/VasEvvwmrrxf;").getValue("ukOBOvqcKVMNSq"))
            assertEquals("stepsapp_ultra_month_trial", strings.getValue("Lio/sentry/android/core/internal/profiling/Ojek/MYLycz;").getValue("jQvbHLeiUG"))
            val original = StepsAppBuild.inputHashes.keys.filter { it.endsWith(".dex") }
                .flatMap { dex(archive.read(it)) }.associateBy { it.type }
            val mutable = mutableMapOf<String, MutableClass>()
            fun classBy(type: String) = mutable.getOrPut(type) { MutableClass(original.getValue(type)) }
            PairipRestoration.apply(asset, ::classBy)
            SdkCallbacks.apply(::classBy)
            val writerBodies = listOf("Lq8b;" to "b", "La4f;" to "w").map { (type, name) ->
                classBy(type).exactMethod(name, listOf("Llod;", "Lf0b;", "Lc93;"), "Ljava/lang/Object;")
            }.associateWith { it.implementation!!.instructions.toList() }
            PremiumEdits.apply(::classBy)
            writerBodies.forEach { (method, before) ->
                assertEquals(listOf(Opcode.SGET_OBJECT, Opcode.SGET_OBJECT), method.implementation!!.instructions.take(2).map { it.opcode })
                assertEquals(before, method.implementation!!.instructions.drop(2))
            }
            for ((name, type) in listOf("L" to "Llod;", "K" to "Lf0b;")) {
                val getter = classBy("Lr2f;").exactMethod(name, emptyList(), type)
                assertEquals(listOf(Opcode.SGET_OBJECT, Opcode.RETURN_OBJECT), getter.implementation!!.instructions.map { it.opcode })
                assertEquals("$type->v:$type", (getter.implementation!!.instructions.first() as ReferenceInstruction).reference.toString())
            }
            val all = original.toMutableMap()
            all.putAll(mutable)
            dex(PairipStrings.recoverDex(asset)).forEach { all[it.type] = it }
            dex(javaClass.getResourceAsStream("/extensions/stepsapp/runtime.rve")!!.use { it.readBytes() }).forEach { all[it.type] = it }
            fun ancestors(type: String): Sequence<ClassDef> = sequence {
                val owner = all[type] ?: return@sequence
                yield(owner)
                owner.superclass?.let { yieldAll(ancestors(it)) }
                owner.interfaces.forEach { yieldAll(ancestors(it)) }
            }
            val unresolved = mutableListOf<String>()
            for (spec in SdkCallbacks.specs) {
                val method = classBy(spec.type).exactMethod(spec.name, spec.parameters, spec.result)
                method.implementation!!.instructions.forEach { instruction ->
                    when (val ref = (instruction as? ReferenceInstruction)?.reference) {
                        is FieldReference -> if (ref.definingClass in all && ancestors(ref.definingClass).none { owner ->
                            owner.fields.any { it.name == ref.name && it.type == ref.type }
                        }) unresolved += ref.toString()
                        is MethodReference -> if (ref.definingClass in all && ancestors(ref.definingClass).none { owner ->
                            owner.methods.any { it.name == ref.name && it.returnType == ref.returnType &&
                                it.parameterTypes.map(CharSequence::toString) == ref.parameterTypes.map(CharSequence::toString) }
                        }) unresolved += ref.toString()
                    }
                }
            }
            assertEquals(emptyList(), unresolved, "Unresolved restored SDK references")
            all.values.filterNot { it.type.startsWith("Lcom/pairip/") }.forEach { owner ->
                owner.methods.forEach { method ->
                    assertFalse(method.implementation?.instructions?.any {
                        val ref = (it as? ReferenceInstruction)?.reference as? MethodReference
                        ref?.definingClass == "Lcom/pairip/VMRunner;" && ref.name == "invoke"
                    } == true, "Unrestored caller: $method")
                }
            }
            assertFailsWith<PatchException> { PairipRestoration.apply(asset, ::classBy) }
            assertFailsWith<PatchException> { SdkCallbacks.apply(::classBy) }
            assertFailsWith<PatchException> { PremiumEdits.apply(::classBy) }
        }
    }

    private fun dex(bytes: ByteArray): Set<ClassDef> = DexBackedDexFile.fromInputStream(
        Opcodes.getDefault(), ByteArrayInputStream(bytes)).classes
}
