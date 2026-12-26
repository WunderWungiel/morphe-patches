package io.github.wunderwungiel.patches.flame

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.patch.PatchException
import io.github.wunderwungiel.patches.shared.native.NativePatcher

/** The licensing entry point that both startup callers share. Neither caller is VM-wrapped. */
internal object CheckLicenseFingerprint : Fingerprint(
    definingClass = "Lcom/pairip/licensecheck/LicenseClient;",
    name = "checkLicense",
    returnType = "V",
    parameters = listOf("Landroid/content/Context;"),
)

internal object SigningCompatibility {
    const val dexPath = "classes2.dex"
    const val originalSha256 = "a05b506b0da901f3ca73828cf425764e66c9f9734b53cb66db389f3604285231"

    fun validate(original: ByteArray) {
        if (NativePatcher.sha256(original) != originalSha256) {
            throw PatchException("Flame startup DEX differs from the analyzed original.")
        }
    }
}
