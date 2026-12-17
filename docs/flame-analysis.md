# Flame analysis

## Supported build
- Package: `com.aura.streaktracker`, version `1.15.2` (version code `94`), ARM64, Android 7.0 / API 24+
- Original archive: APKPure XAPK, base APK plus ARM64, English and xxhdpi configuration splits; target SDK 36.
- `assets/index.android.bundle` (Hermes bytecode v96, 5,039,208 bytes): original SHA-256 `ffb2f6dceed37cc28619410e5407dec40448ebb8615506ab43143cbcbc321a54`; patched `a6d826173249058593cf1bf0714f808052e825a61ccb3ac2529f023776c6e590`.
- `classes.dex`: original SHA-256 `1fda05bdacc641f3e4c1385550cad50a96e46d167d6e9733d6eb30353cb0b359`; patched `f873ec6f9245ba5471f9bc23e5bb93921b30d26e7bb610b11f6dfb93eb92ddd2`.
- Exact original hashes, instruction bytes, output hashes, Hermes footer/checksums and unrelated bytes are validated before writing either edited file.

## Patches
- **Unlock Flame Premium** — makes local premium selectors and paywall access checks report paid access, including offline and after billing refresh; disables the PairIP Java license check so signed builds start. Selected by default: yes.

## Validation
- Verified: `FLAME_TEST_ARCHIVE=/absolute/path/to/original.xapk ./gradlew build generatePatchesList --no-daemon` validates the exact external asset and DEX, rejected unknown/already modified files, output hashes, non-overlap, unchanged unrelated bytes, checksums, selector execution with both stored boolean states, and a parsed DEX `return-void` licensing entry point. Original and modified Hermes bundles disassemble successfully, including shared selector aliases. Morphe Desktop patched the complete XAPK with the normal `.mpp`; the locally signed APK verified, both edited entries matched independently calculated hashes, and all 23 ARM64 native libraries were stored uncompressed and aligned to 16 KiB.
- Not verified: device validation for 1.15.2 is pending (earlier 1.15.0 device coverage: startup, onboarding, Pro Plan Enabled label and Custom themes picker).

## Testing an update
FLAME_TEST_ARCHIVE=/absolute/path/to/original.xapk ./gradlew test --rerun-tasks
