package io.github.wunderwungiel.patches.shared.native

import app.morphe.patcher.PatcherConfig
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.ResourcePatchContext
import app.morphe.patcher.resource.CpuArchitecture
import java.io.File

internal object NativeLibraries {
    /**
     * Library directories for every ABI except [libraryPath]'s, in the form the patcher's `delete` accepts.
     *
     * Universal and merged split archives carry other ABIs that a native patch does not cover. Left in,
     * devices that load them would silently run without the patch, so callers delete them.
     * Morphe may stage split contents in the workspace separately from the input APK, so check both.
     */
    fun otherAbiDirectories(libraryPath: String, archiveEntries: List<String>, libDirectory: File): List<String> {
        val staged = libDirectory.walkTopDown().filter { it.isFile }
            .map { "lib/${it.relativeTo(libDirectory).invariantSeparatorsPath}" }
        val abis = (archiveEntries.asSequence() + staged)
            .filter { it.startsWith("lib/") && it.endsWith(".so") && it.count { char -> char == '/' } == 2 }
            .map(::abiOf).toSortedSet()
        return (abis - abiOf(libraryPath)).map { "lib/$it/" }
    }

    /**
     * Stops if Morphe was told to strip [libraryPath]'s ABI. It strips after the patches run, so together
     * with [otherAbiDirectories] the app would be left without any native libraries.
     */
    fun requireKept(libraryPath: String, kept: Set<String>, app: String) {
        val abi = abiOf(libraryPath)
        if (kept.isNotEmpty() && abi !in kept) {
            throw PatchException("$app can only be patched for $abi, but Morphe is set to keep only " +
                "${kept.sorted().joinToString()}. Keep $abi and patch again.")
        }
    }

    /**
     * ABIs Morphe will keep; empty means all. The patcher does not expose this to patches, so read it by
     * reflection and treat a renamed field as "all". A test fails if the pinned Morphe version renames it.
     */
    fun keptAbis(context: ResourcePatchContext): Set<String> = try {
        keptAbis(configField().get(context) as PatcherConfig)
    } catch (_: ReflectiveOperationException) {
        emptySet()
    }

    internal fun keptAbis(config: PatcherConfig): Set<String> =
        (keepArchitecturesGetter().invoke(config) as Set<*>).map { (it as CpuArchitecture).arch }.toSet()

    internal fun configField() =
        ResourcePatchContext::class.java.getDeclaredField("config").apply { isAccessible = true }

    private fun keepArchitecturesGetter() = PatcherConfig::class.java.getMethod("getKeepArchitectures\$morphe_patcher")

    private fun abiOf(path: String) = path.split('/')[1]
}
