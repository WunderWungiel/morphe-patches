# Flame 1.15.2 analysis and validation

Personal-use authorization: [LICENSE](LICENSE). The original and modified app files remain outside the repository. The patch is included in the normal bundle and generated catalog.

## Analyzed input

- The package is `com.aura.streaktracker`, with manifest version `1.15.2` and code `94`. Support for 1.15.1 (92) has been removed.
- APKPure XAPK: base APK plus ARM64, English and xxhdpi configuration splits; minimum SDK 24, target SDK 36.
- React Native uses Hermes bytecode version 96 in `assets/index.android.bundle` (5,039,208 bytes).

| File | Original SHA-256 | Patched SHA-256 |
| --- | --- | --- |
| `assets/index.android.bundle` | `ffb2f6dceed37cc28619410e5407dec40448ebb8615506ab43143cbcbc321a54` | `a6d826173249058593cf1bf0714f808052e825a61ccb3ac2529f023776c6e590` |
| `classes.dex` | `1fda05bdacc641f3e4c1385550cad50a96e46d167d6e9733d6eb30353cb0b359` | `f873ec6f9245ba5471f9bc23e5bb93921b30d26e7bb610b11f6dfb93eb92ddd2` |

## Premium call trace and edits

The Redux store registers `subscriptionStatusSlice.reducer` under `subStatus`. Its original state is false and its `setSubStatus` action accepts a boolean payload from `useFetchSubscriptionStatus`. Billing refresh checks active subscriptions or the `Streaky Pro` entitlement. The reducer's bytecode is shared with other payload reducers and must not be overwritten.

Hermes disassembly shows four bodies reading `subStatus`. Thirteen function headers share the selector at `0x432fd6`. Three headers share the strict selector at `0x44460b`, including its use in `useRegularPaywall`. The inverse selector is at `0x472a62`, and the lifetime-offer decision closure (#21967) is at `0x435a82`. The initial-state object writes the key at `0x2d000d`.

| File offset | Change |
| --- | --- |
| `0x432fd9` | Replace the shared selector's six-byte `GetById r0, r0, subStatus` with three `LoadConstTrue r0` instructions. |
| `0x44460e` | Replace the strict selector's `GetById r1, r0, subStatus` with three `LoadConstTrue r1` instructions. |
| `0x472a65` | Use the same replacement in the inverse selector so it returns false. |
| `0x435b45` | Replace the lifetime-offer decision closure's `GetById r8, r5, subStatus` with three `LoadConstTrue r8` instructions so `hasActiveSubscription` is true. |
| `0x4247d7` | Replace the status tuple read in `useFetchSubscriptionStatus` (#21157) with two `LoadConstTrue r4` instructions. The returned status is true from first render, including offline. The edit preserves hooks, setters and refresh paths. |
| `0x44301e` | Replace `hasPaidAccess` (#22539) with a true return and unreachable padding across its original 66 bytes. |

All instruction replacements retain byte lengths, table offsets and function headers. The Hermes SHA-1 footer is checked before editing and recalculated afterward. Exact original SHA-256, instruction bytes and independently calculated output SHA-256 are enforced. No SDK purchase results or remote receipts are fabricated; Redux's persisted raw billing state remains unchanged, while these local access readers consistently return true.

Hermes disassembler used for analysis: P1sec/hermes-dec. Format reference: [Hermes design](https://github.com/discord/hermes/blob/main/doc/Design.md).

## Re-signing and startup

Earlier device testing of a premium-only signed build showed Google's “Get this app from Play” licensing screen before the process exited. In 1.15.2, `com.pairip.application.Application.attachBaseContext` and `LicenseContentProvider.onCreate` still both call the static `LicenseClient.checkLicense(Context)` method. The supplied APK has PairIP's Java licensing client.

The edit replaces the first `const-string` at DEX offset `0x43d448` (string ID `0x3e92`) with a void return and a no-op. The code item starts at `0x43d438` and has three registers, one incoming argument, two outgoing argument slots and 33 code units. The patch recalculates the DEX SHA-1 and Adler-32 fields and validates both patched files before writing either.

Local signing identity: ignored `.local/signing/flame.p12`, alias `morphe`, using the existing ignored password file. Preserve this key for future Desktop updates; Manager uses its own key.

## Validation

- `FLAME_TEST_ARCHIVE=/absolute/path/to/original.xapk ./gradlew build generatePatchesList --no-daemon` validates the exact external asset and DEX, rejected unknown/already modified files, output hashes, non-overlap, unchanged unrelated bytes, checksums, selector execution with both stored boolean states, and a parsed DEX `return-void` licensing entry point.
- Original and modified Hermes bundles disassemble successfully, including the shared selector aliases. No original application bytecode is bundled as a resource.
- Morphe Desktop patched the complete XAPK with the normal `.mpp`. The locally signed APK verified, and both edited entries matched their independently calculated hashes. All 23 ARM64 native libraries are stored uncompressed and aligned to 16 KiB.
- Device validation for 1.15.2 is pending. Earlier device coverage includes startup, onboarding, the **Pro Plan Enabled** label and the **Custom themes (Premium)** picker on 1.15.0, followed by owner validation of 1.15.1.
