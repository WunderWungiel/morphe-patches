package io.github.wunderwungiel.patches.flame

import app.morphe.patcher.PackageMetadata
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.SupportedAbi
import app.morphe.patcher.patch.rawResourcePatch
import io.github.wunderwungiel.patches.shared.native.NativePatcher
import io.github.wunderwungiel.patches.shared.native.hex
import java.security.MessageDigest

internal object FlameBuild {
    const val assetPath = "assets/index.android.bundle"
    const val originalSha256 = "61355c6e2e1679781d43ab1f973a3138efb4028ee4054eca3d7a2af6a29fd153"
    const val patchedSha256 = "d563ebfabb862e28235fc95a579d7e68ff5934476f1e6fb412e1e62ed4c25836"
    val compatibility = Compatibility(
        packageName = "com.aura.streaktracker",
        name = "Habit Tracker - Flame",
        targets = listOf(AppTarget(
            version = "1.15.0",
            versionCodes = mapOf(SupportedAbi.ARM64_V8A to 90),
            minSdk = 24,
            isExperimental = true,
            description = "Analyzed APKPure ARM64 build; device validation pending.",
        )),
    )

    fun validate(metadata: PackageMetadata) {
        if (metadata.packageName != "com.aura.streaktracker" || metadata.versionName != "1.15.0" ||
            metadata.versionCode != "90") {
            throw PatchException("Only the analyzed Flame 1.15.0 (90) build is accepted.")
        }
    }
}

internal object PremiumEdits {
    internal data class Edit(val offset: Int, val before: ByteArray, val after: ByteArray)

    // Hermes v96: LoadConstTrue = 0x78, Ret = 0x5c, Unreachable = 0x00.
    // The first selector body is intentionally shared by 14 function headers.
    val edits = listOf(
        Edit(0x4323e1, hex("37000001bd7c"), hex("780078007800")),
        Edit(0x445297, hex("37010001bd7c"), hex("780178017801")),
        // Only replace the status tuple read; retain React hooks and async refresh completion.
        Edit(0x423bdf, hex("49040205"), hex("78047804")),
        Edit(0x442ae2, hex(
            "6c010137000101aa7536020002a67a0014000200902c00370101036a7137010104994f" +
                "37020105e85a77010e030201760190090337010206b8540b01010b00015c00",
        ), hex("78005c00") + ByteArray(62)),
    )

    fun apply(original: ByteArray): ByteArray {
        if (NativePatcher.sha256(original) != FlameBuild.originalSha256) {
            throw PatchException("Flame JavaScript differs from the analyzed original.")
        }
        val footer = original.size - 20
        val digest = MessageDigest.getInstance("SHA-1")
        if (!digest.digest(original.copyOfRange(0, footer)).contentEquals(original.copyOfRange(footer, original.size))) {
            throw PatchException("Invalid Hermes bytecode checksum.")
        }
        val result = original.copyOf()
        edits.forEach { edit ->
            if (edit.before.size != edit.after.size ||
                !original.copyOfRange(edit.offset, edit.offset + edit.before.size).contentEquals(edit.before)) {
                throw PatchException("Flame premium instruction signature mismatch at ${edit.offset}.")
            }
            edit.after.copyInto(result, edit.offset)
        }
        digest.digest(result.copyOfRange(0, footer)).copyInto(result, footer)
        if (NativePatcher.sha256(result) != FlameBuild.patchedSha256) {
            throw PatchException("Unexpected patched Flame bytecode hash.")
        }
        return result
    }
}

@Suppress("unused")
val unlockPremiumPatch = rawResourcePatch(
    name = "Unlock Flame Premium",
    description = "Makes local premium selectors and paywall access checks report paid access, including offline and after billing refresh.",
    default = true,
) {
    compatibleWith(FlameBuild.compatibility)
    execute {
        FlameBuild.validate(packageMetadata)
        val bundle = get(FlameBuild.assetPath)
        if (!bundle.isFile) throw PatchException("Missing Flame Hermes bytecode asset.")
        val dex = get("classes.dex")
        if (!dex.isFile) throw PatchException("Missing Flame startup DEX.")
        val patchedBundle = PremiumEdits.apply(bundle.readBytes())
        val patchedDex = SigningCompatibility.apply(dex.readBytes())
        bundle.writeBytes(patchedBundle)
        dex.writeBytes(patchedDex)
    }
}
