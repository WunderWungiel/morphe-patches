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
    private const val packageName = "com.aura.streaktracker"
    private const val version = "1.15.2"
    private const val versionCode = 94
    const val assetPath = "assets/index.android.bundle"
    const val originalSha256 = "ffb2f6dceed37cc28619410e5407dec40448ebb8615506ab43143cbcbc321a54"
    const val patchedSha256 = "a6d826173249058593cf1bf0714f808052e825a61ccb3ac2529f023776c6e590"
    val compatibility = Compatibility(
        packageName = packageName,
        name = "Habit Tracker - Flame",
        targets = listOf(AppTarget(
            version = version,
            versionCodes = mapOf(SupportedAbi.ARM64_V8A to versionCode),
            minSdk = 24,
            isExperimental = false,
            description = "Analyzed APKPure ARM64 build.",
        )),
    )

    fun validate(metadata: PackageMetadata) {
        if (metadata.packageName != packageName || metadata.versionName != version ||
            metadata.versionCode != versionCode.toString()) {
            throw PatchException("Only the analyzed Flame $version ($versionCode) build is accepted.")
        }
    }
}

internal object PremiumEdits {
    internal data class Edit(val offset: Int, val before: ByteArray, val after: ByteArray)

    // Hermes v96: LoadConstTrue = 0x78, Ret = 0x5c, Unreachable = 0x00.
    // The first selector body is intentionally shared by 13 function headers.
    val edits = listOf(
        Edit(0x432fd9, hex("370000013786"), hex("780078007800")),
        Edit(0x44460e, hex("370100013786"), hex("780178017801")),
        // Inverse strict selector (`subStatus !== true`) used by non-premium upsell gating.
        Edit(0x472a65, hex("370100013786"), hex("780178017801")),
        // Lifetime-offer comeback decision reads the store directly: hasActiveSubscription.
        Edit(0x435b45, hex("3708050a3786"), hex("780878087808")),
        // Only replace the status tuple read; retain React hooks and async refresh completion.
        Edit(0x4247d7, hex("49040205"), hex("78047804")),
        Edit(0x44301e, hex(
            "6c0101370001011c7636020002a47a0014000200902c0037010103ae7137010104954f37020105145b77010e030201760190090337010206e7540b01010b00015c00",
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
