# Flame 1.15.0 analysis and validation

Personal-use authorization: [LICENSE](LICENSE). The original and modified app files remain outside the repository. The patch is included in the normal bundle and generated catalog.

## Analyzed input

- Package: `com.aura.streaktracker`; manifest version `1.15.0`, code `90`.
- APKPure XAPK: base APK plus ARM64, English and xxhdpi configuration splits; minimum SDK 24, target SDK 36.
- React Native application with Hermes bytecode version 96 in `assets/index.android.bundle` (5,030,992 bytes).
- Original bundle SHA-256: `61355c6e2e1679781d43ab1f973a3138efb4028ee4054eca3d7a2af6a29fd153`.
- Patched bundle SHA-256: `d563ebfabb862e28235fc95a579d7e68ff5934476f1e6fb412e1e62ed4c25836`.
- Original `classes.dex` SHA-256: `90caef6a3cf6ffe4b6d92e1e80cd7761594e0fef6fc1bf634edcab92ca8c7850`.
- Patched `classes.dex` SHA-256: `a5eb16b332bfa2ec0140cb060ba75fb6a9974590e0b2adcd812eb97078e4cd16`.

## Premium call trace and edits

The Redux store registers `subscriptionStatusSlice.reducer` under `subStatus`. Its original state is false and its `setSubStatus` action accepts a boolean payload from `useFetchSubscriptionStatus`. Billing refresh checks active subscriptions or the `Streaky Pro` entitlement. The reducer's bytecode is shared with other payload reducers and must not be overwritten.

Hermes disassembly identified every `subStatus` property read: fourteen selector function headers share the body at `0x4323de`; one additional selector at `0x445294` compares that state with true. Their callers cover automatic/manual Android and other widget synchronization, MainNavigator, ListProBannerProvider, manual/automatic streak editing and lists, IconsSelectScreen, DisciplineSection, SettingsScreen and ThemeSelectScreen. The strict selector belongs to `useRegularPaywall`.

| File offset | Change |
| --- | --- |
| `0x4323e1` | Replace the shared selector's six-byte `GetById r0, r0, subStatus` with three `LoadConstTrue r0` instructions. |
| `0x445297` | Replace the strict selector's six-byte `GetById r1, r0, subStatus` with three `LoadConstTrue r1` instructions. |
| `0x423bdf` | In `useFetchSubscriptionStatus` (#21152), replace the four-byte status tuple read with two `LoadConstTrue r4` instructions. The returned status is true from first render, even offline; all hooks, setters, refresh coroutines and completion/error paths remain intact. |
| `0x442ae2` | Replace `hasPaidAccess` (#22550), the separate paywall customer-info helper, with `LoadConstTrue r0; Ret r0` and unreachable padding through its original 66-byte extent. No other function header aliases this body. |

All instruction replacements retain byte lengths, table offsets and function headers. The Hermes SHA-1 footer is checked before editing and recalculated afterward. Exact original SHA-256, instruction bytes and independently calculated output SHA-256 are enforced. No SDK purchase results or remote receipts are fabricated; Redux's persisted raw billing state remains unchanged, while these local access readers consistently return true.

Hermes disassembler used for analysis: P1sec/hermes-dec. Format reference: [Hermes design](https://github.com/discord/hermes/blob/main/doc/Design.md).

## Re-signing and startup

The first premium-only signed build installed, but the device showed Google's “Get this app from Play” licensing screen and the app process exited. The base DEX contains PairIP's Java licensing client, without a native PairIP VM library or protected VM assets. `com.pairip.application.Application.attachBaseContext` and `LicenseContentProvider.onCreate` both call the same static `LicenseClient.checkLicense(Context): void` entry point.

The required signing compatibility edit replaces that method's first `const-string` at DEX file offset `0x43d460` with `return-void; nop`. It preserves the code item's extent, the Application superclass call, the provider's successful return, and all other methods. The original code item starts at `0x43d450` (three registers, one incoming argument, no try blocks, 33 code units). DEX SHA-1 and Adler-32 fields are recalculated; exact original and output hashes are enforced. No unrelated SDK restoration is needed. The premium and DEX results are both validated before either file is written.

Local signing identity: ignored `.local/signing/flame.p12`, alias `morphe`, using the existing ignored password file. Preserve this key for future Desktop updates; Manager uses its own key.

## Validation

- `FLAME_TEST_ARCHIVE=/absolute/path/to/original.xapk ./gradlew build generatePatchesList --no-daemon` validates the exact external asset and DEX, rejected unknown/already modified files, output hashes, non-overlap, unchanged unrelated bytes, checksums, selector execution with both stored boolean states, and a parsed DEX `return-void` licensing entry point.
- Original and modified Hermes bundles disassemble successfully, including the shared selector aliases. No original application bytecode is bundled as a resource.
- Morphe Desktop merges the complete XAPK and applies the normal `.mpp`; the signed output's Hermes asset matches the independently calculated hash.
- On the connected Samsung SM-S931B, the combined build installed and started successfully. Onboarding completed after dismissing its optional offer; Settings showed **Pro Plan Enabled**, and the **Custom themes (Premium)** picker opened. Further device testing is reserved for the owner. Compatibility remains experimental pending their validation. A fresh Manager-generated APK, completed purchases/restores, widgets on the launcher, account/cloud behavior and long-term background operation have not been validated.
