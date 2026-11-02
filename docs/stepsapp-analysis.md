# StepsApp 6.13.0 analysis and local validation

Work date: 2026-11-02. Implemented and tested locally; compatibility is marked non-experimental. Background and account coverage remains incomplete as detailed below. Included in the normal personal-use bundle and generated catalog. See the [LICENSE](LICENSE) for terms.

## Exact input and local build

Package `com.stepsappgmbh.stepsapp`, version `6.13.0`, code `436`, ARM64, minimum SDK 32, target SDK 37. These values were checked against the binary manifest. Original XAPK SHA-256: `166c764e9d759949a1a9b57e8e5e2e51d2a0efa142b497f3257df08189f58306`. Base APK SHA-256: `402ef748e78e045cab51501bb3a1eafb9d9603fc4e16029251321063af84ff95`. Publisher certificate SHA-256: `63e7caf7c3f7ba0c038b9956d1d05481afc84620bb69475410c52af28c4dcb69`.

`StepsAppBuild.kt` pins all five DEX files, the startup asset and both affected native libraries. Unknown or previously modified inputs are rejected. No original app code, extracted strings, SDK keys, app archives or signing material is included in tracked patch resources. Recovery happens from the user's original during patching.

StepsApp is included in normal compilation, bundles and generated catalogs. Build and validate against the authorized original with:

```bash
STEPSAPP_TEST_ARCHIVE=/absolute/path/to/original.xapk ./gradlew build --no-daemon
```

This creates `patches/build/libs/morphe-patches-<version>.mpp` with all three apps. No opt-in property is required. Run `./gradlew generatePatchesList` to generate the catalog from the bundle. StepsApp is non-experimental. Unlock StepsApp Premium is selected by default and automatically includes restoration as an unnamed internal dependency. Restoration has no separate checkbox or catalog entry. Keep app archives, recovered material and signed APKs private and outside release assets.

The patch inventories both input-archive entries and staged workspace files. After all pinned input hashes pass, it removes native-library directories for other ABIs from merged/universal inputs, leaving only the analyzed ARM64 implementation. Extra ABIs do not receive restoration or Premium support. A missing or changed required ARM64 library or DEX still fails validation. This replaces the former exact-ABI-set check, which rejected an otherwise verified ARM64 payload when other architectures were retained. Remaining ABI errors include the detected architectures.

## Why narrow bypasses failed

Rootless Samsung SM-S931B, Android 17. The user authorized replacing the installation and erasing StepsApp data. Publisher-signed Play installation launches normally. Re-signing unchanged split contents, merging with no selected edits, and bypassing Java signature/licensing checks while retaining the native VM each reproduce a Play redirect and a native abort. Native crash message: `length_error was thrown in -fno-exceptions mode with message "vector"`; core stack offsets include `0x1cd44` and `0x2ad78`. These controls establish a native signing-sensitive failure independent of the diagnostic package rename.

Reinstalling the saved publisher APKs with ADB also triggers the separate Java installer/license prompt. Reinstalling through Play restored normal startup. Thus the reinstall prompt alone does not identify the failing layer. APK signing also changes signing metadata such as `stamp-cert-sha256`; unchanged split entry payloads do not imply every signing-related entry is identical.

See Google's [installer-check description](https://support.google.com/googleplay/android-developer/answer/15621622?hl=en-GB). Research references include [hxreborn's implementation](https://github.com/hxreborn/morphe-patches), the [PairIP restoration discussion](https://github.com/hoo-dles/morphe-patches/discussions/866), and [MatrixEditor's VM string notes](https://matrixeditor.github.io/pairipcore-vm/strings.html). The implementation here was written for this exact input; no third-party patch implementation was copied.

## Rootless restoration

The startup VM asset contains encrypted tables for 32 static string holders: 1,475 fields in total. `PairipStrings` decodes the exact recovered name/value array pairs with bounds, count, uniqueness, modified UTF-8 and input-hash validation. Modified UTF-8 preserves JNI null and surrogate encoding. The tracked table holds addresses and holder names, not original values or SDK keys. Integration checks compare all recovered field names to the original DEX and verify independent semantic anchors.

The same asset contains a 12,256-byte DEX at offset 198,426. Its SHA-256 is `e7fd8fb0bf38d257897225d72a740525af55d6fb3baca20e1632fb863a913ec5`. The patch injects these original recovered methods and replaces nine reflection wrappers with direct static calls: StepsApp application startup, five MainActivity callbacks, two Facebook CustomTabActivity callbacks and Google RevocationBoundService.onBind. Four Java protection entry points are disabled after their required initialization work has been restored.

Twenty remaining Java VM callbacks belong to SDK receivers, AsyncTasks and offline workers. `SdkCallbacks` reconstructs their functional paths against the exact original's symbols and available SDK sources/artifacts, including worker success/failure results, network callbacks, media staging bridges, WorkManager, Glance cleanup, transport scheduling, OM JSON caching and Google Ads search URL generation. Logging-only differences exist. These are reconstructed behaviors, not recovered byte-for-byte VM instruction translations; background paths need device coverage. Archive integration validates every generated app-owned field/method reference. Original VM stubs must match their asset identity before replacement. No blanket `VMRunner.invoke` null stub is installed.

The wrapped RenderScript toolkit links to PairIP and uses five additional native VM programs. Replace it with the official Cloudy 0.7.1 ARM64 library. Both versions have GNU build ID `0238a84c0ff47d66a66ba3fcd8539a263b81687d`; stock SHA-256 is `c0422aaaceeda2c60585256e3fdfaf3130e90753bb32b02986e753a531bf21a0`. Gradle fetches the official AAR from Maven Central and the patch checks the extracted library hash. Dependency license notices accompany the local bundle. After restoring Java and replacing the native dependency, remove `libpairipcore.so` and the 26 verified VM programs. App-owned Java code is checked for remaining VM invocations.

## Local Premium boundary

This build has FREE, PRO and ULTRA tiers (`lod.e`, `.i`, `.v`) and NONE, SUBSCRIPTION and LIFETIME purchase types (`f0b.e`, `.i`, `.v`). `r2f.L()` and `r2f.K()` deserialize persistent settings and feed app-owned feature gates. The Premium edit returns ULTRA and LIFETIME respectively. Incoming values in `q8b.b` and `a4f.w` are normalized to the same pair before their existing coroutine bodies execute, preserving completion and preventing a free billing refresh from scheduling a downgrade.

The local state edit does not create a purchase or a server entitlement. Account/cloud features and store purchase operations require separate evidence. Do not infer that a visible Ultra label proves all remote functionality.

## Validation record

- Manager compatibility fix: `STEPSAPP_TEST_ARCHIVE="$PWD/.work/stepsapp/original.xapk" ./gradlew build generatePatchesList --no-daemon` passed (27 tests passed; three unrelated external-archive tests skipped). A full Desktop patch run selecting only Premium executed the hidden restoration dependency successfully. A second full run used the original merged ARM64 payload plus synthetic ARMv7/x86 library entries; it succeeded, removed both extra ABI directories and all PairIP VM programs/native libraries, and retained the exact pinned Cloudy replacement. Tests also cover staged-only native inventories, deduplication and rejection of inputs without ARM64. No new Android Manager or device run is claimed for this fix.
- Default-bundle integration: `STEPSAPP_TEST_ARCHIVE="$PWD/.work/stepsapp/original.xapk" ./gradlew build generatePatchesList --no-daemon` passed (26 tests passed; three unrelated external-archive tests skipped). The standard `.mpp` contains all three app packages, both StepsApp patch descriptors in Manager DEX, the runtime helper, license notices and the correctly hashed Cloudy library. The initial generated catalog added only the two StepsApp entries; existing patch entries are unchanged. No new device testing was performed for this packaging change.
- Initial local opt-in Gradle build: passed. Archive integration verifies exact input hashes, all 32 holders/1,475 strings, embedded lifecycle DEX, restoration of all Java VM callers, generated SDK references, getter results, preserved writer bodies and rejection of repeat edits.
- Synthetic reader cases: empty text, ordinary text, null character, Unicode/surrogates, invalid ranges/counts and unknown asset rejection pass.
- Bundled native library hash and tiny runtime helper inventory pass.
- Rootless startup prototype (before Premium edits and SDK callback completion): cold launch to onboarding passed with a live process and no Play redirect, Java fatal or native abort.
- Complete Morphe-generated PairIP-only and Premium builds both install and cold-start on the rootless Samsung without a Play redirect or fatal error. Premium remains effective after reinstalling the local build and force-stopping/relaunching it.
- A/B control using the same local signing key and app data: PairIP-only Settings displays “Try Free Now”; selecting another color opens the subscription paywall. Premium Settings displays “You are Pro” and the accent color changes directly. The status label is the app's generic Pro wording; the patched enum returned is ULTRA.
- Premium device checks: monthly calendar/chart, insights (daily comparison, streaks, trends and totals), export folder picker, and calorie/distance/duration goal controls open without a paywall. All three extra goal toggles enable their numeric controls; they were returned to their initial off state afterward. Export was canceled at the system folder picker, so file generation was not tested.
- Walking-plan setup opens and proceeds through its explanation to the year-of-birth question without a paywall. Setup was then closed; no personal details were entered and no completed plan is claimed.
- Step-counter setup reports completion. Activity recognition and notification permissions are granted; `SensorCountingService` runs as a foreground service. The test session has zero steps, so physical counting is not established by this evidence.
- App-PID logs after navigation contain no Java fatal, native crash, VerifyError, NoSuchMethodError, NoSuchFieldError, UnsatisfiedLinkError or IllegalAccessError. This covers executed paths only.
- Before default-bundle integration, `./gradlew build --no-daemon` passed after the opt-in build. Inspection of the default `.mpp` finds no StepsApp classes/resources and no StepsApp patch descriptors in its DEX. The generated release catalog was not changed.
- The diagnostic clone was removed. The complete Premium APK remains installed on the phone with the existing local personal signing key.

Initial local artifacts (ignored and private; the versioned local bundle below predates default-bundle integration):

| Artifact | SHA-256 |
| --- | --- |
| `.work/stepsapp/premium-signed.apk` | `8f0eac3a162556a6d78de813bad0fe11587971b97a336ee020586969128b203c` |
| `.work/stepsapp/restored-signed.apk` | `26471186c8269a8d6d4de03d156f8b98b78f108ace714a80759db24fa0dfe312` |
| `patches/build/libs/morphe-patches-1.2.1-stepsapp-local.mpp` | `dbc61b993d7f8c837681eaf6639bedf8729c32c1ef43db22b0a4712428519443` |

Both signed APKs verify under local certificate SHA-256 `bc82fb0bbbb0e931e5d38891f7d4f147b331b4c9dc577cc5b906a9a74648e289`. The Premium output contains neither `libpairipcore.so` nor VM asset headers, and its replacement toolkit matches the pinned stock hash. Original publisher material is retained in ignored working files for restoration.

All native libraries in the signed Premium APK are stored uncompressed and aligned to 16 KiB. The original cyan accent was restored after the customization test. Local captures and control results are under ignored `.work/stepsapp/`; no device captures or modified app files were published.

Untested until recorded: explicit billing restore/expiry/logout transitions, actual background step collection, reboot, offline startup, installed launcher widgets and icon changes, full plan generation, Google Fit authorization/import, completed export/import, every reconstructed SDK branch, and account/cloud/server functionality. Do not describe this coverage as proof of every Premium feature or long-term stability.
