package pl.edu.patches.eduvulcan.builds

import app.morphe.patcher.patch.SupportedAbi
import pl.edu.patches.eduvulcan.NativeBuild
import pl.edu.patches.eduvulcan.NativeEdit
import pl.edu.patches.eduvulcan.hex

internal val eduVulcan260800 = NativeBuild(
    version = "26.08.00 (G)",
    versionCode = 1017,
    abi = SupportedAbi.ARM64_V8A,
    minSdk = 32,
    originalSha256 = "462b29716ace7bb6c6dde03ab01ec2bed5447df999d7d1f491164288f9140cce",
    patchedSha256 = "47089fb26f0500474808e0de165f52e79060f4e8e2c218dcd13060182b2ebce0",
    edits = listOf(
        // Dart ARM64: x24 = NULL; booleans are objects at NULL+0x20 / NULL+0x30.
        // Return before the frame is entered, so SP and the return address are untouched.
        NativeEdit("EvPremiumCapabilityCheck.isSatisfied", 0xeafe8c,
            hex("fd79bfa9fd030faa"), hex("00830091c0035fd6")),
        // This predicate enables premium tap interception: false removes the lock.
        NativeEdit("EvPremiumOverrideCapabilityCheck.isSatisfied", 0xeaff10,
            hex("fd79bfa9fd030faa"), hex("00c30091c0035fd6")),
        NativeEdit("BillingLockVisibilityCheck.isSatisfied", 0xeafce8,
            hex("fd79bfa9fd030faa"), hex("00c30091c0035fd6")),
        // Redirect Set.remove(EDUVULCAN_PREMIUM) to Set.add, preserving the local set merge.
        NativeEdit("HebeAccount.getCapabilities: Set.remove -> Set.add", 0x107b0bc,
            hex("ae0ce797"), hex("f7f40494")),
    ),
)
