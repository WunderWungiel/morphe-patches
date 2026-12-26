# MobiOffice analysis

## Supported build
- Package: `com.mobisystems.office`, version `17.0.61953` (version code `61953`), Android 10 / API 29+, target SDK 37.
- Verified original: APKCube APKS `MobiOffice-Word-Sheets-PDF_17.0.61953_apkcube.apks` (SHA-256 `ec01788af285b4c78cdfe263c7667f2cfaafe1d53b8b8cfed65dd47217d1a5f7`), containing `base.apk` (SHA-256 `f7c4c2c923e214fcc661ab4f4cc1c63051d8b88cd2c34f2ee6970070212509cc`) plus the ARM64, language and density splits.
- Verified universal original: APKMirror APKM `com.mobisystems.office_17.0.61953-61953_4arch_6dpi_24lang_7088508f65ac9c5b35b7d0b5600c0406_apkmirror.com.apkm` (SHA-256 `764a0922c8202972a41c9d83108617baadf32786a3775102d39631ca80895f1d`), containing `base.apk` (SHA-256 `0c9b585d172b3ff942eed5b4f38d6cf798c3d0bf24a44003fe8b66481a2e983e`) plus ARM64, ARMv7, x86, x86_64, language and density splits. It has the same version code and eight identical DEX files, but its manifest needs Android 12L / API 32+.
- The APKCube archive has only ARM64 native libraries. The patch changes only DEX code and leaves every native library untouched, so all four ABIs are declared. ARMv7, x86 and x86_64 have not been tested on a device or emulator.
- The version name and code are checked before any edit. The edited classes are in `classes6.dex` and `classes7.dex`, and are found by fingerprints.

## Root cause
MobiOffice 17.0 is R8-obfuscated in the license layer. The renamed `SerialNumber2` class is `Lyve`: its `g` boolean is the premium state and its `x` field is the renamed `PricingPlan` class `dad`. `LicenseLevel` keeps its name but its enum constants are `a` (free), `b` (pro) and `c` (premium). `SerialNumber2Office` still exposes the premium checks, and `GoPremium` still runs the purchase and trial checks.

Comparing the reference mod `MobiOffice-Premium-v16.5.60515_build_60515-Mod_v2.apk` with the APKPure 16.5 original showed how the reference unlocks premium: it inserts `const/4 dest, true` after every `iget-boolean SerialNumber2.g` read (112 reads in 16.5), normalizes the license level and pricing plan to premium, hides the trial state and disables the Go Premium purchase checks. The reference also contains unrelated ad, analytics and anti-tamper changes (`PinkiePie`, `com/google/Application`, disabled trackers); those are intentionally not part of this patch.

## Patches
- **Unlock premium** — unlocks MobiOffice Premium and removes paywall restrictions. Selected by default: yes.
  - The premium flag `Lyve.g` is set to true at the start of the constructor, and its nine other writes (in the constructor, `B`, `R` and `Y`) are removed, so all 110 reads in 67 classes see true. Changing only the writes would not be enough: when the stored license loads, the constructor skips its write, and `B` skips its own if the flag does not change, which leaves the default of false. Versions up to 1.13.0 forced each read instead.
  - `LicenseLevel.<init>` stores `2` as `_oldLicenseType` and `LicenseLevel.d()` returns `2`.
  - `LicenseLevel.a(String)` is left unchanged. `Lyve.U()` reads the internal `testActivation` setting through it. If it returned premium for a missing setting, `Lyve.V()` would set a `TEST` license, show a "Test premium set" toast and skip the stored license on every load. The reference mod does change this parser, but also inverts the check in `SerialNumber2.X()` (now `Lyve.V()`) to avoid that.
  - `dad.j(LicenseLevel, Map)` returns the premium constant, and `dad.e(String)` returns `"yes"`. The map getter is used by premium feature checks, the font-pack availability check, a diagnostic report (`b1`) and the license response handler (`uve`), which therefore sets premium after every response it handles.
  - `SerialNumber2Office.isLicenseLevelPremium()` returns true; `Lyve.x()` (trial state) returns false.
  - `GoPremium.a.shouldCheckIfPurchased()` returns false and `GoPremium.startAddOnsIfPremiumAndFinish()` returns immediately.

## Validation
- Verified: Morphe Desktop applied the patch to the universal APKM with `--validate`, and every fingerprint matched exactly one method. Comparing all classes with the original showed changes in only six: `Lyve`, `dad`, `LicenseLevel`, `SerialNumber2Office`, `GoPremium` and its base class. The only write of the premium flag left in the app is the new one. `LicenseLevel.a(String)` is unchanged. The patch declares API 32, the minimum of this archive, because Manager sends users to APKMirror. The ARM64 download would also run on API 29. The APKCube APKS has the same DEX files, but was not patched again after the move to fingerprints.
- Not verified: installation, startup, Premium status/labels, paywall disappearance, PDF/font/add-on features and persistence on a device or emulator are pending. No device test has been run. Other ABIs have not been tested.

## Testing an update
Follow [Validate the bump](updating-app-support.md#validate-the-bump) with `--validate`. If a fingerprint no longer matches, start from `com.mobisystems.registration2.SerialNumber2Office.isLicenseLevelPremium`: it reads the premium flag of the license state (`Lyve` in 17.0) and the level of its pricing plan (`dad`). Then recheck the writes of the flag, the callers of the pricing-plan map getter, the trial method and the two Go Premium checks.
