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
| 4. Fingerprints and inline smali for MobiOffice and Niagara | Done |
| 5. Fingerprints for the DEX edits of eduVULCAN and Flame, and current names in StepsApp's `SdkCallbacks` | Done |
| 6. Logging in the extensions, MobiOffice API 32, and `patches-bundle.json` pushed after the release | Done |
| 7. `AGENTS.md`, README, bump guide, analyses and release docs | Done |
| 8. Signing certificates of all six apps, `addPatchInterface()` for Niagara's icon search, errors caught in every hook, and Android 11 instead of 4.1 as the API the extensions are compiled against | Done |

Checked:

- `./gradlew build` passes: 241 tests, none skipped, with the archives of the four apps that have archive tests.
- Step 1–3 against the v1.13.0 bundle: Flame 1.16.3, StepsApp 6.21.1, eduVULCAN 26.09.02 (G), Fruit Ninja Classic 2.4.6 (both ABIs) and Niagara 1.16.42 have identical APK entries. MobiOffice 17.0.61953 (universal APKM) differs only in `resources.arsc`: v1.13.0 decoded and rebuilt it, while the new bundle leaves it as in the unpatched merged APK.
- Step 4: Desktop applied the new Niagara and MobiOffice patches with `--validate`, and all classes were compared. The [Niagara](niagara-analysis.md#validation) and [MobiOffice](mobioffice-analysis.md#validation) analyses have the results.
- Steps 5–6: Desktop applied all patches of Flame, eduVULCAN, StepsApp, Niagara and MobiOffice with `--validate`. Flame, StepsApp and MobiOffice have identical APK entries to the bundle before these steps. eduVULCAN and Niagara differ only in the extension classes that now log errors.
- Step 8: Desktop applied all patches of the six apps with `--validate`. Flame, StepsApp, Fruit Ninja Classic (ARM64) and MobiOffice have identical APK entries to the bundle before this step. In eduVULCAN and Niagara only the extension classes differ, and `CloseAppAnimationView`, which got the interface.

Not checked:

- The new bundle has not been tried in Morphe Manager or on a device. It declares Patcher 2.9.0; Manager 2.12.0 ships 2.9.1. MobiOffice matters most, as its premium flag is now set in a different place. After step 8, also try `Close apps into their icon` and the touch delay patch on a Samsung phone, and saving the login and the launcher shortcut in eduVULCAN.

## Decisions

- **Exact builds stay.** Only analyzed versions and version codes are advertised and accepted.
- **Native libraries and Hermes bundles keep their hashes and offsets.** Fingerprints cannot search them, and a wrong offset silently corrupts the app.
- **MobiOffice and Niagara lose their whole-DEX hashes** (`originalDexCheck`) once fingerprints cover their edits. The owner agreed to this. The version check and fingerprints that match exactly one method take over.
- **Only redundant tests go.** Those that check hand-built DEX edits can be removed with the code they test. Keep the eduVULCAN messaging and native edit tests.
- **Extensions are still compiled by `patches/build.gradle.kts`,** because Morphe's extension projects need an Android SDK, and the build should not.
- **StepsApp's restoration and Premium edits stay as they are.** They depend on obfuscated names, so fingerprints would not make them simpler.
- **eduVULCAN declares `APKS`,** because the APKPure XAPK of that version is a different build.

## Commands

```bash
# Tests, including those that need the original archives.
FLAME_TEST_ARCHIVE=... STEPSAPP_TEST_ARCHIVE=... EDUVULCAN_TEST_ARCHIVE=... FRUITNINJA_TEST_ARCHIVE=... ./gradlew build

# Compare the patched app with the last release.
gh release download v1.13.0 -p '*.mpp' -D /tmp/old
./scripts/compare-bundles.sh /tmp/old/morphe-patches-1.13.0.mpp \
    patches/build/libs/morphe-patches-1.13.0.mpp original.xapk "Unlock premium"
```

`generatePatchesList` rewrites `patches-list.json`. Do not commit that; the release workflow does it.

## Releasing

Merging does not publish anything. The next manual run of the release workflow creates a minor release, because step 3 is a `feat:` commit. The workflow has not run with the new build yet, so check that `patches-bundle.json` is pushed in a second commit, and that the release has only the `.mpp` bundle attached and not the `-sources` or `-javadoc` files, which `.releaserc` now excludes.
