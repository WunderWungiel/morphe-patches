package io.github.wunderwungiel.patches.shared.native

import app.morphe.patcher.PatcherConfig
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.resource.CpuArchitecture
import java.io.File
import java.nio.file.Files
import kotlin.test.*

class NativeLibrariesTest {
    private val arm64 = "lib/arm64-v8a/libapp.so"
    private val absent = File("absent-lib-directory")

    @Test
    fun `keeps the patched ABI and ignores entries outside library directories`() {
        val entries = listOf(arm64, "lib/arm64-v8a/libother.so", "lib/readme.txt", "assets/lib/x86/libapp.so")
        assertEquals(emptyList(), NativeLibraries.otherAbiDirectories(arm64, entries, absent))
    }

    @Test
    fun `lists each other ABI in the archive once`() {
        val entries = listOf("lib/x86/libapp.so", "lib/x86/libother.so", arm64, "lib/armeabi-v7a/libother.so")
        assertEquals(listOf("lib/armeabi-v7a/", "lib/x86/"), NativeLibraries.otherAbiDirectories(arm64, entries, absent))
    }

    @Test
    fun `includes other ABIs staged only in the workspace`() {
        val root = Files.createTempDirectory("native-libraries").toFile()
        try {
            for (abi in listOf("arm64-v8a", "armeabi-v7a")) {
                root.resolve(abi).mkdirs()
                root.resolve("$abi/libapp.so").writeBytes(byteArrayOf(1))
            }
            assertEquals(listOf("lib/armeabi-v7a/"), NativeLibraries.otherAbiDirectories(arm64, emptyList(), root))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun `stops only when the patched ABI would be stripped`() {
        NativeLibraries.requireKept(arm64, emptySet(), "App")
        NativeLibraries.requireKept(arm64, setOf("arm64-v8a", "armeabi-v7a"), "App")
        val error = assertFailsWith<PatchException> { NativeLibraries.requireKept(arm64, setOf("armeabi-v7a"), "App") }
        assertContains(error.message!!, "App can only be patched for arm64-v8a")
    }

    @Test
    fun `reads the kept ABIs from the pinned Morphe patcher`() {
        assertEquals(PatcherConfig::class.java, NativeLibraries.configField().type)
        val config = PatcherConfig(File("app.apk"), keepArchitectures = setOf(CpuArchitecture.ARMEABI_V7A))
        assertEquals(setOf("armeabi-v7a"), NativeLibraries.keptAbis(config))
        assertEquals(emptySet(), NativeLibraries.keptAbis(PatcherConfig(File("app.apk"))))
    }
}
