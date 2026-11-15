# Flame 1.15.1 analysis and validation

Personal-use authorization: [LICENSE](LICENSE). The original and modified app files remain outside the repository. The patch is included in the normal bundle and generated catalog.

## Analyzed input

- Package: `com.aura.streaktracker`; manifest version `1.15.1`, code `92`.
- APKPure XAPK: base APK plus ARM64, English and xxhdpi configuration splits; minimum SDK 24, target SDK 36.
- React Native application with Hermes bytecode version 96 in `assets/index.android.bundle` (5,039,124 bytes).
- Original bundle SHA-256: `c3d882a976aeef4f092e0d840bb0bbb2cd206b76cd2e6d54c6448afbe313bf8c`.
- Patched bundle SHA-256: `ddc8c0de3d85f2a3cde6c7e96497e5e70a29bce86d330ca0cefc35ba033d5dbc`.
- Original `classes.dex` SHA-256: `bb2866ca4c708efcd537d86c9d3a62e3943560bfdf86bf8a5c93c36efd409818`.
- Patched `classes.dex` SHA-256: `b9ced0b73fcc005410a152a4ea4ec71709bf86d743d6572fd3371f6a8f77f4ee`.

## Premium call trace and edits

The Redux store registers `subscriptionStatusSlice.reducer` under `subStatus`. Its original state is false and its `setSubStatus` action accepts a boolean payload from `useFetchSubscriptionStatus`. Billing refresh checks active subscriptions or the `Streaky Pro` entitlement. The reducer's bytecode is shared with other payload reducers and must not be overwritten.

Hermes disassembly identified every `subStatus` property read: thirteen selector function headers share the body at `0x432fca`; the strict selector at `0x4445ad` (compares with true, three headers) belongs to `useRegularPaywall`; a new inverse selector at `0x472a0b` (`!== true`) and the lifetime-offer comeback decision closure (#21967, `0x435a76`, `hasActiveSubscription`) also read it. The initial-state object at `0x2cfdef` only writes the key.

| File offset | Change |
| --- | --- |
| `0x432fcd` | Replace the shared selector's six-byte `GetById r0, r0, subStatus` with three `LoadConstTrue r0` instructions. |
| `0x4445b0` | Replace the strict selector's `GetById r1, r0, subStatus` with three `LoadConstTrue r1` instructions. |
| `0x472a0e` | Same replacement in the inverse selector, so it returns false. |
| `0x435b39` | In the lifetime-offer decision closure, replace `GetById r8, r5, subStatus` with three `LoadConstTrue r8`, so `hasActiveSubscription` is true. |
| `0x4247cb` | In `useFetchSubscriptionStatus` (#21157), replace the four-byte status tuple read with two `LoadConstTrue r4` instructions. The returned status is true from first render, even offline; all hooks, setters, refresh coroutines and completion/error paths remain intact. |
| `0x442fb4` | Replace `hasPaidAccess` (#22538), the separate paywall customer-info helper, with `LoadConstTrue r0; Ret r0` and unreachable padding through its original 66-byte extent. |

All instruction replacements retain byte lengths, table offsets and function headers. The Hermes SHA-1 footer is checked before editing and recalculated afterward. Exact original SHA-256, instruction bytes and independently calculated output SHA-256 are enforced. No SDK purchase results or remote receipts are fabricated; Redux's persisted raw billing state remains unchanged, while these local access readers consistently return true.

Hermes disassembler used for analysis: P1sec/hermes-dec. Format reference: [Hermes design](https://github.com/discord/hermes/blob/main/doc/Design.md).

## Re-signing and startup

The first premium-only signed build installed, but the device showed Google's “Get this app from Play” licensing screen and the app process exited. The base DEX contains PairIP's Java licensing client, without a native PairIP VM library or protected VM assets. `com.pairip.application.Application.attachBaseContext` and `LicenseContentProvider.onCreate` both call the same static `LicenseClient.checkLicense(Context): void` entry point.

The required signing compatibility edit replaces that method's first `const-string` at DEX file offset `0x43d460` (string id changed to `0x3e93`) with `return-void; nop`. It preserves the code item's extent, the Application superclass call, the provider's successful return, and all other methods. The original code item starts at `0x43d450` (three registers, one incoming argument, no try blocks, 33 code units). DEX SHA-1 and Adler-32 fields are recalculated; exact original and output hashes are enforced. No unrelated SDK restoration is needed. The premium and DEX results are both validated before either file is written.

Local signing identity: ignored `.local/signing/flame.p12`, alias `morphe`, using the existing ignored password file. Preserve this key for future Desktop updates; Manager uses its own key.

## Validation

- `FLAME_TEST_ARCHIVE=/absolute/path/to/original.xapk ./gradlew build generatePatchesList --no-daemon` validates the exact external asset and DEX, rejected unknown/already modified files, output hashes, non-overlap, unchanged unrelated bytes, checksums, selector execution with both stored boolean states, and a parsed DEX `return-void` licensing entry point.
- Original and modified Hermes bundles disassemble successfully, including the shared selector aliases. No original application bytecode is bundled as a resource.
- Morphe Desktop merges the complete XAPK and applies the normal `.mpp`; the signed output's Hermes asset matches the independently calculated hash.
- On the connected Samsung SM-S931B, the combined build installed and started successfully. Onboarding completed after dismissing its optional offer; Settings showed **Pro Plan Enabled**, and the **Custom themes (Premium)** picker opened. Further device testing is reserved for the owner. Validation above was performed for 1.15.0; the 1.15.1 build has byte-level validation only and no device run yet. Compatibility remains experimental pending their validation. A fresh Manager-generated APK, completed purchases/restores, widgets on the launcher, account/cloud behavior and long-term background operation have not been validated.
