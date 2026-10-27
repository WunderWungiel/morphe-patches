# Native patch analysis

## Reference input

| Item | Value |
| --- | --- |
| Package | `pl.edu.vulcan.hebe.ce` |
| Version name / code | `26.08.00 (G)` / `1017` |
| Native ABI | `arm64-v8a` |
| Dart version | `3.13.4`, single-snapshot format, compressed pointers |
| Original XAPK SHA-256 | `8545101b9ff7bfe825313f4d522990b81ac947ba9441e2572a6ea74236393980` |
| Original base APK SHA-256 | `b470d52434bb7d260fec9cd119814511d2528cdbe3708aaa4ec837acd8a32519` |
| Original libapp.so SHA-256 | `462b29716ace7bb6c6dde03ab01ec2bed5447df999d7d1f491164288f9140cce` |
| Patched libapp.so SHA-256 | `47089fb26f0500474808e0de165f52e79060f4e8e2c218dcd13060182b2ebce0` |

`libapp.so` is in `config.arm64_v8a.apk`, not the base split. Its executable ELF segment starts at file offset and virtual address `0x710000`; these edits use file offsets equal to their virtual addresses. The original library is 18,809,736 bytes. No relocation or size change is needed.

## Edits

| File offset | Target | Before (hex) | After (hex) |
| --- | --- | --- | --- |
| `0xeafe8c` | `EvPremiumCapabilityCheck.isSatisfied` | `fd79bfa9fd030faa` | `00830091c0035fd6` |
| `0xeaff10` | `EvPremiumOverrideCapabilityCheck.isSatisfied` | `fd79bfa9fd030faa` | `00c30091c0035fd6` |
| `0xeafce8` | `BillingLockVisibilityCheck.isSatisfied` | `fd79bfa9fd030faa` | `00c30091c0035fd6` |
| `0x107b0bc` | `HebeAccount.getCapabilities` | `ae0ce797` | `f7f40494` |

The first edit returns the canonical Dart `true` object using `add x0, x24, #0x20; ret`. The next two return canonical `false` with `add x0, x24, #0x30; ret`. `x24` holds Dart's NULL register in this build; returning integer 1 would be incorrect. These replacements return before creating a stack frame.

The override predicate controls the **locked** state of `PremiumLockTapOverrider.isLocked`. Returning true here would keep taps intercepted. `BillingLockVisibilityCheck` separately controls billing lock visibility.

The last edit redirects an existing `bl` from Set.remove at `0xa3e374` to Set.add at `0x11b8498`. The existing arguments are the temporary token-derived capability set and the canonical `EDUVULCAN_PREMIUM` capability. The normal merge into the account's default local capability set is preserved. This covers ordinary `SingleCapabilityCheck` callers used by Messages navigation and settings. Explicit non-default capability scopes retain their existing behavior.

The permission checks unrelated to premium, account credentials, original JWT contents, token verification, TLS, API endpoints and push registration are unchanged. Billing statistics may continue to reflect the server's actual subscription.

## Identified callers

The premium capability predicate is used by `MessagesSyncWorker` through `VanillaSyncInjector`, `MessageComponent`, `HebeDataSync`, `PushDisplayManager`, `VanillaNotificationsCallback`, message push processing, notification timeline views and widget handlers. The inverse predicate is used by the premium tap overlay and dashboard Messages section. These references establish that the patch reaches the feature logic, beyond changing the display of a lock icon.

## Analysis and validation

The manifest was decoded with JADX 1.5.6. Dart functions and call sites were inspected with Blutter plus the upstream [Dart 3.13 support change, PR 213](https://github.com/worawit/blutter/pull/213), head `fe935fd003462a8e124b99e0c5a5aef5a28de5fc`. Capstone 5.0.9 independently decoded the original and replacement ARM64 instructions. Blutter reported an analysis warning in an unrelated function at `0x87cb60`; the targeted functions and callers were dumped and inspected.

The optional integration test accepts an original XAPK through `EDUVULCAN_TEST_XAPK` outside the repository. It verifies the complete patched hash and preservation of the input and every byte outside the edits. Synthetic tests exercise rejection of unknown, already patched, overlapping, resizing, out-of-range and fingerprint-mismatched inputs, plus output-hash verification and generated compatibility. Full-library hashing and all preconditions run before the patch writes the library.

Desktop 1.19.1 discovered the bundle and successfully merged, patched and signed the supplied XAPK. Independent checks confirmed the expected patched native hash, unchanged contents for 386 DEX/assets/other native entries, ZIP integrity, uncompressed native libraries aligned to 16 KiB, and a valid APK v2 signature. Native integration validation confirmed the expected output hash and preservation of unrelated bytes.

These checks establish that the local build and patch application work. They do not establish successful device startup, message API access, message sending, FCM delivery or Manager execution. Those require an authenticated device and working backend.

## Signature-based target detection

`PremiumNativePatch.kt` locates edits by unique masked instruction signatures. The offsets above document their reference locations in the analyzed original; compatibility is restricted by exact original/output SHA-256 checks.

Signatures mask ARM64 B/BL and B.cond displacements while retaining their opcode/condition bits. The premium capability predicate uses 64 bytes. The inverse premium predicate and billing predicate each use 96 bytes: their first 64 bytes become identical when branch displacements are masked. The capability merge uses 64 bytes of caller context, with the replaced call 24 bytes into that context. The `Set.add` destination uses 96 bytes because its first 64 bytes also match other functions. Each complete masked signature must match exactly once.

The replacement call is encoded from the detected source and destination, with instruction alignment and signed branch-range validation. This still relies on the analyzed ELF mapping described above. All signatures, expected instruction bytes and replacements are resolved against the unchanged original before creating a patched copy. The complete patched library must match the output hash listed above.

Validation on 2026-10-27: `EDUVULCAN_TEST_XAPK=/path/to/original.xapk ./gradlew build --no-daemon` passed all ten tests, including integration against the original hash listed above. The integration check confirmed the unchanged expected output hash and preservation of every byte outside the four edits. Synthetic cases additionally covered shifted targets, masked context, missing/duplicate/invalid signatures, and forward/backward ARM64 branches with alignment and range checks. Device behavior has not been revalidated.
