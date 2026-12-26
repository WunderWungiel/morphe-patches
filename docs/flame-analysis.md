# Flame analysis

## Supported build
- Package: `com.aura.streaktracker`, version `1.16.3` (version code `103`), ARM64 and ARMv7, Android 12 / API 32+
- Original archive: APKPure XAPK (SHA-256 `76e64f0b09e399149163b60e7cadcf895a4f29e3fcbb5d0efa4bc69c2f26fae5`), base APK plus ARM64, English, French and xxhdpi configuration splits; target SDK 36.
- ARMv7 archive: APKPure XAPK (SHA-256 `176ab47ceb07f37a5b8192cb7e63e877d042719e9b3cd928f7365f2beb44aa83`), base APK plus ARMv7, English, French and mdpi configuration splits. Its version code, Hermes bundle and `classes2.dex` are identical to the ARM64 download, and the patch changes no native libraries. ARMv7 has not been tested on a device.
- `assets/index.android.bundle` (Hermes bytecode v99, 7,051,512 bytes): original SHA-256 `622c1c4ce5a4b25ae72f15f100d1844dc8da1fbed5a738225ff25380cbd9e98c`; patched `a2ca8cac5afdb2837aca95b529ddc8eefa4988a678afbb665f34ea36be44edf5`.
- `classes2.dex`: original SHA-256 `a05b506b0da901f3ca73828cf425764e66c9f9734b53cb66db389f3604285231`. `LicenseClient.checkLicense(Context)` returns at once. This is a bytecode edit, not a raw DEX write: Morphe rebuilds each DEX file that another bytecode patch changes from its own classes, and a raw edit is then lost without an error.
- Both original hashes are checked before any edit. The Hermes instruction bytes, output hash, footer and unrelated bytes are also validated.

## Patches
- **Unlock premium** — unlocks premium features and removes paywall restrictions. Selected by default: yes.

## Validation
- Verified: `FLAME_TEST_ARCHIVE=/absolute/path/to/original.xapk ./gradlew build generatePatchesList --no-daemon` validates the exact external asset and DEX, rejected unknown/already modified files, the Hermes output hash, non-overlap, unchanged unrelated bytes, the Hermes checksum, and selector execution with both stored boolean states. Original and modified Hermes bundles disassemble successfully, including shared selector aliases. Morphe Desktop 2.8.0 patched the ARM64 XAPK alone and with each of Morphe's Clone app, Disable Play Store updates, Change installer source and Spoof signature, and the ARMv7 XAPK with all of these plus Override certificate pinning. Each output kept the licensing edit and the expected Hermes hash. After the licensing edit moved to a fingerprint, Desktop applied the patch to the ARM64 XAPK with `--validate`, and every APK entry was identical to before.
- Not verified: device validation for 1.16.3 is pending (earlier 1.15.0 device coverage: startup, onboarding, Pro Plan Enabled label and Custom themes picker).

## Testing an update
FLAME_TEST_ARCHIVE=/absolute/path/to/original.xapk ./gradlew test --rerun-tasks
