package io.github.wunderwungiel.patches.eduvulcan

import app.morphe.patcher.patch.SupportedAbi
import io.github.wunderwungiel.patches.shared.native.NativeBuild
import io.github.wunderwungiel.patches.shared.native.NativeEdit
import io.github.wunderwungiel.patches.shared.native.NativePatcher
import io.github.wunderwungiel.patches.shared.native.NativePattern
import io.github.wunderwungiel.patches.shared.native.NativeReplacement
import io.github.wunderwungiel.patches.shared.native.hex

internal object PremiumNativePatch {
    // Match bodies and caller context, masking branch displacements only.
    // The inverse premium and billing predicates need longer signatures because
    // their first 64 bytes become identical after masking branch displacements.
    private val premiumCapability = NativePattern(
        hex(
            "fd79bfa9fd030faa502740f9ff0110eb69030054413041b821801c8b20f05ff8" +
            "007c4cd364a341f91e580f91be7a7ef8c0033fd6e10300aa62374091420041f9",
        ),
        hex(
            "ffffffffffffffffffffffffffffffff1f0000ffffffffffffffffffffffffff" +
            "ffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff",
        ),
    )

    private val premiumOverride = NativePattern(
        hex(
            "fd79bfa9fd030faaef2100d1502740f9ff0110eb49030054413041b821801c8b" +
            "20f05ff8007c4cd364a341f91e580f91be7a7ef8c0033fd6e10300aa62034191" +
            "420445f9a0831ff87f06ee9700012037a1835ff862374091420041f97a06ee97",
        ),
        hex(
            "ffffffffffffffffffffffffffffffffffffffff1f0000ffffffffffffffffff" +
            "ffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff" +
            "ffffffffffffffff000000fcffffffffffffffffffffffffffffffff000000fc",
        ),
    )

    private val billingLock = NativePattern(
        hex(
            "fd79bfa9fd030faaef2100d1502740f9ff0110eba9040054413041b821801c8b" +
            "20f05ff8007c4cd364a341f91e580f91be7a7ef8c0033fd6e10300aa62034191" +
            "420445f9a0831ff80907ee97a0002036c0c20091ef031daafd79c1a8c0035fd6",
        ),
        hex(
            "ffffffffffffffffffffffffffffffffffffffff1f0000ffffffffffffffffff" +
            "ffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff" +
            "ffffffffffffffff000000fcffffffffffffffffffffffffffffffffffffffff",
        ),
    )

    private val capabilityMerge = NativePattern(
        hex(
            "3f7001b8e00301aae10300aaa0831ff862374091420041f9ae0ce797a1835ef8" +
            "a2835ff8ba30e697a0835ef8ef031daafd79c1a8c0035fd6738b059477ffff17",
        ),
        hex(
            "ffffffffffffffffffffffffffffffffffffffffffffffff000000fcffffffff" +
            "ffffffff000000fcffffffffffffffffffffffffffffffff000000fc000000fc",
        ),
    )

    private val setAdd = NativePattern(
        hex(
            "fd79bfa9fd030faaef6100d1e40301aae30302aaa1831ff8a2031ff8502740f9" +
            "ff0110eb09040054827040b842801c8be00303aae10316aa5f00166be0000054" +
            "447041b884801c8b687340f9897040f8638f5df920013fd6a2035ff8800780d2",
        ),
        hex(
            "ffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff" +
            "ffffffff1f0000ffffffffffffffffffffffffffffffffffffffffff1f0000ff" +
            "ffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff",
        ),
    )

    private val billingVisibility = NativePattern(
        hex(
            "fd79bfa9fd030faaefa100d1b6831ff8a1031ff8f00302aae20301aae10310aa" +
            "a1831ef8502740f9ff0110eb690c0054603f4ff9ad620c94a2835ef8413041b8" +
            "21801c8b20f05ff8007c4cd364a341f91e580f91be7a7ef8c0033fd6e10300aa",
        ),
        hex(
            "ffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff" +
            "ffffffffffffffffffffffff1f0000ffffffffff000000fcffffffffffffffff" +
            "ffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff",
        ),
    )

    // Signatures do not imply support for unexamined builds; keep exact hashes.
    val builds = listOf(
        NativeBuild(
            version = "26.08.00 (G)",
            versionCode = 1017,
            abi = SupportedAbi.ARM64_V8A,
            minSdk = 32,
            originalSha256 = "462b29716ace7bb6c6dde03ab01ec2bed5447df999d7d1f491164288f9140cce",
            patchedSha256 = "8f4fe8cdbb494a644fb3207e3e363436810befdb3b4232e7a2819611e94aafaa",
            compatibleInputs = mapOf(
                // AMOLED alone -> premium + AMOLED, with all other modifications rejected.
                "5a7e414e6424e8ab48e85102529be500cc347848b97715cea8e50f9cd52d113d" to
                    "1b48facda087d14cb6db0b0b9c566453f9ae8da2077266c3d2731a96a24be80d",
            ),
            edits = listOf(
                // x24 holds Dart NULL; true and false are objects at NULL+0x20 / NULL+0x30.
                // Return before entering the frame, preserving SP and the return address.
                NativeEdit("EvPremiumCapabilityCheck.isSatisfied", premiumCapability,
                    hex("fd79bfa9fd030faa"), NativeReplacement.Bytes(hex("00830091c0035fd6"))),
                // Returning false disables premium tap interception and billing locks.
                NativeEdit("EvPremiumOverrideCapabilityCheck.isSatisfied", premiumOverride,
                    hex("fd79bfa9fd030faa"), NativeReplacement.Bytes(hex("00c30091c0035fd6"))),
                NativeEdit("BillingLockVisibilityCheck.isSatisfied", billingLock,
                    hex("fd79bfa9fd030faa"), NativeReplacement.Bytes(hex("00c30091c0035fd6"))),
                // Preserve the local set merge; calculate the call from matched sites.
                NativeEdit("HebeAccount.getCapabilities: Set.remove -> Set.add", capabilityMerge,
                    hex("ae0ce797"), NativeReplacement.BranchLink(setAdd), offset = 24),
                // Hide the purchase menu entry. Keep InitAsync and branch to the
                // existing false/ReturnAsyncNotFuture epilogue, not a synchronous ret.
                NativeEdit("BillingVisibilityCapabilityCheck.isSatisfied", billingVisibility,
                    hex("a2835ef8"), NativeReplacement.Bytes(hex("5e000014")), offset = 56),
            ),
        ),
    )

    fun apply(original: ByteArray): ByteArray = NativePatcher.apply(original, builds)
}
