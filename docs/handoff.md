# Handoff: following Morphe's conventions

Written on 2026-12-26. Delete this file when the work below is finished.

## Goal

Bring the repository in line with [Morphe's patch guidelines](https://github.com/MorpheApp/morphe-patches/blob/main/CONTRIBUTING.md) and with how larger patch repositories (MorpheApp, hxreborn, Doom's `rushiforai/morphe-patches`, `amfakh/fakh-patches`) are written. The aim is the same tools and style, not exact parity: parts of the guidelines only make sense for Morphe's own apps, such as Crowdin translations and supporting several app versions at once.

## State

All work is on the branch `refactor/morphe-conventions`, based on `main` at v1.13.0. It is not merged or released.

| Step | State |
| --- | --- |
| 1. Morphe Gradle plugin 2.3.1 and Patcher 2.9.0 from Maven Central, Android API check, extension sources in `extensions/` | Done |
| 2. `patch()` instead of `bytecodePatch`, `resourcePatch` and `rawResourcePatch` | Done |
| 3. `apkFileType` and `appIconColor` for all six apps | Done |
| 4. Fingerprints and inline smali for MobiOffice, then Niagara | Not started, needs the original archives |
| 5. `AGENTS.md`, README and release docs | Done for steps 1–3; the bump guide needs an update after step 4 |

Checked so far:

- `./gradlew clean build` passes. Of 267 tests, none fail; 17 are skipped with the Flame and StepsApp archives set, 20 without any archive.
- The real Flame 1.16.3 and StepsApp 6.21.1 (both APKPure XAPK), patched with the v1.13.0 bundle and with this branch, have identical APK entries.

Not checked:

- eduVULCAN, Fruit Ninja Classic, Niagara Launcher and MobiOffice have not been patched with the new bundle. Do this before a release.
- The new bundle has not been tried in Morphe Manager or on a device. It declares Patcher 2.9.0; Manager 2.12.0 ships 2.9.1.

## Decisions

- **Exact builds stay.** Only analyzed versions and version codes are advertised and accepted.
- **Native libraries and Hermes bundles keep their hashes and offsets.** Fingerprints cannot search them, and a wrong offset silently corrupts the app.
- **MobiOffice and Niagara lose their whole-DEX hashes** (`originalDexCheck`) once fingerprints cover their edits. The owner agreed to this. The version check and fingerprints that match exactly one method take over.
- **Only redundant tests go.** Those that check hand-built DEX edits can be removed with the code they test. Keep the eduVULCAN messaging and native edit tests.
- **Extensions are still compiled by `patches/build.gradle.kts`,** because Morphe's extension projects need an Android SDK, and the build should not.
- **StepsApp and eduVULCAN DEX edits** move to fingerprints only where that makes them simpler.
- **eduVULCAN declares `APKS`,** because the APKPure XAPK of that version is a different build.

## Next: step 4

Archives needed:

| App | Archive | SHA-256 |
| --- | --- | --- |
| MobiOffice 17.0.61953 | APKCube APKS or APKMirror APKM | In [the analysis](mobioffice-analysis.md) |
| Niagara Launcher 1.16.42 | Universal APK | In [the analysis](niagara-analysis.md) |
| eduVULCAN 26.09.02 (G), to check steps 1–3 | APKCube APKS | In [the analysis](eduvulcan-analysis.md) |
| Fruit Ninja Classic 2.4.6, to check steps 1–3 | APKMirror APK, one per ABI | In [the analysis](fruitninja-analysis.md) |

**First**, patch all four apps with the v1.13.0 bundle and this branch, and compare. No difference is expected.

**MobiOffice** (`mobioffice/PremiumEdits.kt`). It hardcodes the obfuscated `Lyve;` (`SerialNumber2`) and `Ldad;` (`PricingPlan`), builds instructions by hand and finds readers of `Lyve;->g` with `classDefForEach`.

- Doom's repository has a fingerprint-based patch for 16.5.60515 (`app/template/patches/mobioffice/premium/`). Its anchors, such as the strings `OSP-A` and `yes`, are a starting point, but they have not been checked against 17.0.
- Open question: 110 reads of the premium flag in 67 classes are forced to true, which does not suit one fingerprint per method. Find out whether forcing the value where it is written is enough. If not, keep the reads and find the field through a fingerprint instead of by name.
- Keep `LicenseLevel.a(String)` unchanged. The analysis explains why.

**Niagara** (`niagara/`). Obfuscated names are in `PremiumEdits` (`flagsType`), `ReturnSpringEdits` (`springType`, `springField`, `cancelMethod`) and `WeatherEdits` (`fetchType`, `longPressType` and others). `MethodHooks` and `WeatherEdits` build instructions by hand. The `bitpit/launcher/...` class names are not obfuscated and are good anchors.

**For both**, check that the new patches make the same edits as the old ones, run Desktop with `--validate`, then remove `OriginalDexCheck.kt`, the DEX hashes and the redundant tests, and update the bump guide and the "exact input checks" rule in `AGENTS.md`.

## Commands

```bash
# Tests, including those that need the original archives.
FLAME_TEST_ARCHIVE=... STEPSAPP_TEST_ARCHIVE=... NIAGARA_TEST_ARCHIVE=... MOBIOFFICE_TEST_ARCHIVE=... \
EDUVULCAN_TEST_ARCHIVE=... FRUITNINJA_TEST_ARCHIVE=... ./gradlew build

# Compare the patched app with the last release.
gh release download v1.13.0 -p '*.mpp' -D /tmp/old
./scripts/compare-bundles.sh /tmp/old/morphe-patches-1.13.0.mpp \
    patches/build/libs/morphe-patches-1.13.0.mpp original.xapk "Unlock premium"
```

`generatePatchesList` rewrites `patches-list.json`. Do not commit that; the release workflow does it.

## Releasing

Merging does not publish anything. The next manual run of the release workflow creates a minor release, because step 3 is a `feat:` commit. The workflow has not run with the new build yet, so check that the release has only the `.mpp` bundle attached and not the `-sources` or `-javadoc` files, which `.releaserc` now excludes.
