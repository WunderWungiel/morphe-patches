package pl.edu.patches.eduvulcan

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.SupportedAbi
import java.security.MessageDigest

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

    fun apply(original: ByteArray): ByteArray {
        val digest = sha256(original)
        val build = builds.singleOrNull { it.originalSha256 == digest }
            ?: throw PatchException("Unsupported or already modified libapp.so (SHA-256: $digest). Select an original build listed in this patch's compatible versions.")
        return applyBuild(original, build)
    }

    internal fun applyBuild(original: ByteArray, build: NativeBuild): ByteArray {
        if (sha256(original) != build.originalSha256) {
            throw PatchException("Native library does not match ${build.version} (${build.abi}).")
        }
        val occupied = mutableSetOf<Int>()
        // Resolve and validate every edit against the original before creating a copy.
        val resolved = build.edits.map { edit ->
            val start = edit.pattern.find(original, edit.name)
            val at = start.toLong() + edit.offset
            if (edit.before.isEmpty() || edit.offset < 0 || at + edit.before.size > original.size) {
                throw PatchException("Invalid native edit: ${edit.name}")
            }
            val offset = at.toInt()
            val after = when (val replacement = edit.replacement) {
                is NativeReplacement.Bytes -> replacement.bytes
                is NativeReplacement.BranchLink -> branchLink(
                    offset, replacement.target.find(original, "${edit.name} destination"),
                )
            }
            if (edit.before.size != after.size ||
                (offset until offset + edit.before.size).any { !occupied.add(it) }) {
                throw PatchException("Invalid or overlapping native edit: ${edit.name}")
            }
            if (!original.copyOfRange(offset, offset + edit.before.size).contentEquals(edit.before)) {
                throw PatchException("Native fingerprint mismatch: ${edit.name}")
            }
            offset to after
        }
        val patched = original.copyOf()
        resolved.forEach { (offset, after) -> after.copyInto(patched, offset) }
        if (sha256(patched) != build.patchedSha256) {
            throw PatchException("Unexpected patched native hash for ${build.version}; no file was written.")
        }
        return patched
    }

    internal fun branchLink(from: Int, to: Int): ByteArray {
        val displacement = to.toLong() - from
        if (from < 0 || to < 0 || from % 4 != 0 || to % 4 != 0 ||
            displacement < -0x8000000L || displacement > 0x7fffffcL) {
            throw PatchException("Unaligned or out-of-range ARM64 branch")
        }
        // This analyzed build's executable ELF file offsets equal its virtual addresses.
        val instruction = 0x94000000.toInt() or ((displacement shr 2).toInt() and 0x03ffffff)
        return ByteArray(4) { (instruction ushr (it * 8)).toByte() }
    }

    internal fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256")
        .digest(bytes).joinToString("") { "%02x".format(it.toInt() and 0xff) }
}
