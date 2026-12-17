# StepsApp analysis and local validation

## StepsApp 6.20.0 (446)

The supplied APKPure XAPK contains the base APK plus 17 split configuration APKs, including ARM64, English and density splits. Its binary manifest declares `com.stepsappgmbh.stepsapp`, version `6.20.0`, code `446`, minimum SDK 29 and target SDK 37. The XAPK SHA-256 is `24229796bd1d35663115add39a24b07f7133caea9eb8cfb613adc96e2368f170`. The base APK SHA-256 is `6997e872bde00249143aa79b7a782056b03c43973ae11886b421c730fd3a0b74`. This is the sole supported StepsApp build under the [personal-use LICENSE](LICENSE).

- The profile pins the four DEX files, startup asset `assets/Y88lUZ2PaoG2yADM` (379,409 bytes, SHA-256 `bce677631af128a982fcc0f1b0cd59c8fc9463af4a318ced1a3a49c537b868bc`), `libpairipcore.so` and the wrapped RenderScript toolkit. Package, version and build code must match before editing. The wrapped toolkit retains GNU build ID `0238a84c0ff47d66a66ba3fcd8539a263b81687d` and the prior build's dynsym inventory. Restoration uses the same pinned Cloudy 0.7.1 ARM64 replacement, removes the 26 VM programs and protection native library, and retains only the analyzed ARM64 native libraries.
- The native dispatcher's class, field-name and value operands yield 32 matching string holders with 1,454 fields. Every recovered field name matches the new DEX definitions; a unique one-to-one pairing of candidate name/value tables selects the 32 value tables. The archive test checks `android.intent.action.BOOT_COMPLETED` at `Lcom/google/android/material/progressindicator/AEe/ywdRBbfWD;->cOFmNRbgEzMaie`, an intent action also present independently in the DEX.
- The embedded lifecycle DEX starts at offset 264,823, is 17,000 bytes and hashes to `6fb1cb76e74fcb373d5ab9066723888dda25b9352074bbf8c59ba587113a117c`. It reconnects 11 lifecycle wrappers: the prior nine plus `HealthDataSdkService.onBind` and `HealthConnectRationaleActivity.onCreate`. The archive test verifies the holders, recovered DEX, callback references, branch destinations, Premium edits and rejection of repeated edits.
- The build still has 20 protected SDK callbacks, but their composition changed. The 19 retained callback classes were remapped to the new symbols and VM asset IDs. The AndroidX Glance `UnmanagedSessionReceiver.onReceive` callback is newly virtualized and is restored from the recovered 6.19.1 plaintext behavior using `Lnpg;->l(I)V` and `Lqx0;->j(Ljava/lang/String;)V`. The previous connectivity receiver callback (source `Lh9j;`) is no longer virtualized in the new original and is left untouched. The Glance package-replacement synthetic lambda `Lp49;->invoke(Ljava/lang/Object;)Ljava/lang/Object;` dispatches cleanup at case 19 (`0x13`). The audio becoming noisy callback still dispatches its branch at case 11 of `Ls1;->run()V`. Archive tests inspect both switch destinations.
- Local getters are now `Lf1h;->M()Lzkf;` and `Lf1h;->L()Lvdc;`, returning the validated ULTRA and LIFETIME enum fields respectively; they read settings fields `g1` and `h1`. Writers `Lomc;->b(Lzkf;Lvdc;Ljm3;)Ljava/lang/Object;` and `Lp2h;->w(Lzkf;Lvdc;Ljm3;)Ljava/lang/Object;` normalize incoming tier/purchase state while preserving their existing coroutine bodies and completion behavior. This does not create a store purchase or remote entitlement.

Validation record:

- `STEPSAPP_TEST_ARCHIVE="$PWD/.work/stepsapp-6.20.0/original.xapk" ./gradlew build generatePatchesList --no-daemon` passed: 33 tests passed and four unrelated external-archive integration tests skipped. The generated catalog lists only 6.20.0 (446), minSdk 29.
- A complete pinned Morphe Desktop run with only `Unlock StepsApp Premium` selected succeeded, applying the hidden restoration dependency and rebuilding the merged APK (`65` classes changed). The patch result contains no failed patches.
- The output signed and verified with the existing personal certificate `bc82fb0bbb0e931e5d38891f7d4f147b331b4c9dc577cc5b906a9a74648e289`. The signed APK contains no `libpairipcore.so` and no VM program assets, retains nine uncompressed 16 KiB-aligned ARM64 libraries, and contains the exact pinned Cloudy 0.7.1 toolkit hash `c0422aaaceeda2c60585256e3fdfaf3130e90753bb32b02986e753a531bf21a0`.
- No ADB device was attached (`adb devices -l` showed none). Startup, on-device Premium persistence, physical step counting, widgets, completed exports and background callback behavior remain unverified on 6.20.0.

Local artifacts are ignored and private:

| Artifact | SHA-256 |
| --- | --- |
| `.work/stepsapp-6.20.0/premium-unsigned.apk` | `e17af49b14e93343acd64fe16aeb456ea7e55aec23dd53df5913eb8e69b358b6` |
| `.work/stepsapp-6.20.0/premium-signed.apk` | `05435b82d53ef3563189bf7a6b8526efc80e6f986ae56fe66110a35f459f6b41` |

## StepsApp 6.19.1 (445)

Historical validation record. This build has been removed from the supported profile and generated catalog.

The supplied APKPure XAPK contains the base APK and ARM64, English and hdpi splits. Its binary manifest declares `com.stepsappgmbh.stepsapp`, version `6.19.1`, code `445`, minimum SDK 32 and target SDK 37. The XAPK SHA-256 is `919f5add5428872f691a8277681339a80b6526edd6671a533784c63c1bfa6c43`. This was the sole supported StepsApp build under the [personal-use LICENSE](LICENSE).

- The profile pins the four DEX files, startup asset `assets/mkh0yyUP7F4GfCNK`, `libpairipcore.so` and the wrapped RenderScript toolkit. Package, version and build code must match before editing.
- The native dispatcher's class, field-name and value operands identify 32 matching string holders with 1,454 fields. The recovered names match the DEX definitions. The archive test checks an intent action independently identified in its DEX caller. The embedded lifecycle DEX starts at offset 333,799 and is 15,164 bytes. It reconnects nine lifecycle wrappers.
- All 20 SDK callbacks were matched to their new symbols and VM asset IDs. Audio becoming noisy dispatches to case 11 of `Ls1;->run()V`. Glance package replacement dispatches to case 12 of `Lk99;->invoke(Ljava/lang/Object;)Ljava/lang/Object;`.
- The wrapped toolkit retains GNU build ID `0238a84c0ff47d66a66ba3fcd8539a263b81687d` and the prior build's function export inventory. Restoration uses the pinned Cloudy 0.7.1 ARM64 replacement and removes the 26 VM programs and the protection native library.
- Local getters `Lhig;->L()Lv2f;` and `Lhig;->K()Lizb;` return ULTRA and LIFETIME. Writers `La8c;->b` and `Ltjg;->w` normalize the incoming state while preserving their coroutine bodies.

The Gradle build, generated catalog and archive integration passed. Tests check exact hashes, mutated inputs, rejection of 6.16.0 metadata, protected strings and lifecycle recovery, callback references and switch destinations, Premium edits and rejection of repeated edits. Morphe Desktop patched the complete XAPK with only Unlock StepsApp Premium selected. The locally signed APK verified, retained nine uncompressed ARM64 libraries aligned to 16 KiB and contained the exact stock toolkit. ADB found no attached device, so startup, feature behavior and background callbacks remain unverified on hardware for this build.

## StepsApp 6.16.0 (441)

Historical validation record. This build has been removed from the supported profile and generated catalog.

The APKPure XAPK contains the base APK and English, hdpi and ARM64 splits. The binary manifest declares `com.stepsappgmbh.stepsapp`, version `6.16.0`, code `441`, minimum SDK 32 and target SDK 37. The XAPK SHA-256 is `38159eb8ad9eae5295891d1e17e7824d9ae93fac7b89e6d3a380d573185bb8ef`. Support is ARM64 under the existing [personal-use LICENSE](LICENSE).

- The 6.16.0 profile pins four DEX files, startup asset `assets/IzvsHUgXfbPGZaM7`, `libpairipcore.so` and the wrapped RenderScript toolkit. Metadata must match package, version and code before applying edits.
- The asset contains 32 string holders with 1,500 fields. Matching the native dispatcher's class, name and value operands yields one complete pairing of the tables. The recovered field names match the new DEX definitions, and aligned callers provide independent checks of the recovered values. The embedded lifecycle DEX starts at offset 316,495 and is 12,196 bytes. It reconnects the same nine lifecycle wrappers.
- All 20 SDK callbacks were remapped to their new classes, member names and VM asset IDs. The audio receiver dispatches to `Ls1;->run()V` at case 12. The Glance package-replacement receiver selects the default cleanup branch of `Lrc8;->invoke` with discriminator 29. Background paths still require device coverage.
- The wrapped toolkit retains GNU build ID `0238a84c0ff47d66a66ba3fcd8539a263b81687d`. The patch uses the same pinned Cloudy 0.7.1 ARM64 replacement and removes the 26 VM programs and protection native library.
- `Lgqf;->L()Lnae;` and `Lgqf;->K()Lkjb;` return the local ULTRA and LIFETIME enum fields. Writers `Lbsb;->b` and `Lsrf;->w` normalize incoming state while preserving their coroutine bodies.

The archive integration suite passed. It checked exact hashes and mutated inputs, holder definitions and the recovered DEX, callback branch destinations and reference resolution, local entitlement edits, and rejection of repeated edits. Morphe Desktop patched the complete XAPK with only Unlock StepsApp Premium selected. The output signed with the existing local key, verified successfully, retained nine 16 KiB-aligned ARM64 libraries and contained the exact stock toolkit with the protected programs removed. The catalog at the time listed 6.16.0. Device validation was not performed for this build.

## StepsApp 6.15.0 (440)

Historical validation record. This build has been removed from the supported profile and generated catalog.

Work date: 2026-11-12. Added to the normal bundle and generated catalog. 6.13.0 (436) support was dropped; its section below is a historical record only. Archive integration, complete Desktop patching and local APK signature validation pass. **No 6.15.0 device validation is claimed:** `adb devices -l` returned no attached devices. The device results below belong to 6.13.0 only. See the [LICENSE](LICENSE) for personal-use restrictions.

### Exact input

The binary manifest identifies package `com.stepsappgmbh.stepsapp`, version `6.15.0`, code `440`, minimum SDK 32 and target SDK 37. The supplied XAPK contains ARM64 and ARMv7 splits; support remains ARM64 only. Original XAPK SHA-256: `ecb510e38d89ff48cba03670856b9ea4eeda7a8c3094083201c6ab4d476c7cc0`. Base APK SHA-256: `65590092756b8ce297de50db27d26d75809b9c0782fa4f40dafe75426c19ba3d`. The original APK signature verifies with publisher certificate SHA-256 `63e7caf7c3f7ba0c038b9956d1d05481afc84620bb69475410c52af28c4dcb69`.

`StepsAppRelease.kt` pins all five new DEX files, startup asset `assets/O6v3J7yHQF8FYXlD`, `libpairipcore.so` and the wrapped RenderScript toolkit. Profiles are selected by the exact package/version/code tuple before any edits; unknown versions and mixed version/code pairs fail. Protected recovery independently selects a profile by its exact asset hash. No mutable global active profile is used. The 6.13.0 profile has been removed.

### Restoration and local Premium state

The new startup asset has 32 protected string holders with 1,518 fields. Native dispatcher analysis and decoded class/name/value operands identify their table pairings; all recovered names are checked against the new original DEX. Only holder names and table addresses are tracked. Original values and keys remain in the user's input and ignored local analysis files. The modified UTF-8 reader is unchanged.

The embedded lifecycle DEX starts at offset 99,043, contains 12,184 bytes and hashes to `6a98858ea8441afae0ae40faed2b432b8fa36413ab0e2616dbb78d85571e5ec8`. The existing restoration engine validates and reconnects all nine reflection wrappers, initializes the protected strings and disables the same four protection entry points. `StepsAppSymbols.kt` maps the 20 reconstructed SDK callbacks to the new exact classes, member names and VM asset identities. These remain reconstructed behaviors with the background-path limitations described below.

Two synthetic dispatch IDs changed and required separate analysis: the audio receiver's `Lj1.run()` branch moved from case 11 to case 12, and the Glance package-replacement cleanup lambda moved from `Lix7` case 19 to `Lvi9` case 0. Archive tests inspect the actual switch destinations and confirm each restored callback selects its intended branch. Mutation controls with the previous IDs fail those checks.

The wrapped toolkit retains GNU build ID `0238a84c0ff47d66a66ba3fcd8539a263b81687d`. The same official Cloudy 0.7.1 ARM64 replacement is used, with unchanged pinned SHA-256 `c0422aaaceeda2c60585256e3fdfaf3130e90753bb32b02986e753a531bf21a0`. The output removes the protection native library, all 26 VM programs and other ABIs.

Local tier getters are now `Lnnf;->M()Le8e;` and `Lnnf;->L()Lnhb;`, returning the validated ULTRA and LIFETIME enum fields respectively. Writers `Laqb;->b` and `Lzof;->w` normalize their tier/purchase parameters while preserving the existing coroutine bodies and completion behavior. This does not create a store purchase or remote entitlement.

### Validation record and artifacts

- `STEPSAPP_TEST_ARCHIVE=/absolute/path/to/stepsapp-6-15-0.xapk ./gradlew build generatePatchesList --no-daemon` passes. The full suite has 25 passing tests and three unrelated external-archive skips. The compatibility catalog is generated from the bundle; it lists 6.15.0 only.
- Archive integration validates every pinned input, rejects one-byte changes, validates all protected holders and the recovered lifecycle DEX, resolves restored SDK references, checks the two synthetic switch destinations, verifies getter results and preservation of writer instructions, checks for remaining app-owned VM calls, and rejects repeat edits.
- A complete pinned Desktop patch run with only `Unlock StepsApp Premium` selected succeeds, executing its hidden restoration dependency and rebuilding the merged 6.15.0 APK. No app-specific build gate was added.
- The locally signed output verifies with the existing personal certificate `bc82fb0bbbb0e931e5d38891f7d4f147b331b4c9dc577cc5b906a9a74648e289`. Output inspection confirms ARM64 only, no protection native library or VM program headers, and the exact stock Cloudy hash. All nine retained native libraries are uncompressed and aligned to 16 KiB.
- Independent code review found no actionable defects. No device was attached for startup or feature testing; cold launch, on-device Premium persistence, counting, background callbacks and all prior device limitations remain unverified on 6.15.0.

Local artifacts are ignored and private; no app binaries or signing material are tracked or published:

| Artifact | SHA-256 |
| --- | --- |
| `.work/stepsapp-6.15.0/premium-unsigned.apk` | `9577d3596099c555130c3be876758fab0599ce1c6addc52b3673b19933fb2eb0` |
| `.work/stepsapp-6.15.0/premium-signed.apk` | `137103bb1b9d5405747060b3ad6177dd2059d455dafbd085ea6d0129420059af` |

The normal local bundle is `patches/build/libs/morphe-patches-1.4.1.mpp`; its filename retains the current bundle version until the existing release workflow creates a new release. No release was published.

## StepsApp 6.13.0 (436) — historical, no longer supported

Work date: 2026-11-02. Implemented and tested locally; compatibility is marked non-experimental. Background and account coverage remains incomplete as detailed below. Included in the normal personal-use bundle and generated catalog. See the [LICENSE](LICENSE) for terms.

### Exact input and local build

Package `com.stepsappgmbh.stepsapp`, version `6.13.0`, code `436`, ARM64, minimum SDK 32, target SDK 37. These values were checked against the binary manifest. Original XAPK SHA-256: `166c764e9d759949a1a9b57e8e5e2e51d2a0efa142b497f3257df08189f58306`. Base APK SHA-256: `402ef748e78e045cab51501bb3a1eafb9d9603fc4e16029251321063af84ff95`. Publisher certificate SHA-256: `63e7caf7c3f7ba0c038b9956d1d05481afc84620bb69475410c52af28c4dcb69`.

`StepsAppBuild.kt` pins all five DEX files, the startup asset and both affected native libraries. Unknown or previously modified inputs are rejected. No original app code, extracted strings, SDK keys, app archives or signing material is included in tracked patch resources. Recovery happens from the user's original during patching.

StepsApp is included in normal compilation, bundles and generated catalogs. Build and validate against the authorized original with:

```bash
STEPSAPP_TEST_ARCHIVE=/absolute/path/to/original.xapk ./gradlew build --no-daemon
```

This creates `patches/build/libs/morphe-patches-<version>.mpp` with all three apps. No opt-in property is required. Run `./gradlew generatePatchesList` to generate the catalog from the bundle. StepsApp is non-experimental. Unlock StepsApp Premium is selected by default and automatically includes restoration as an unnamed internal dependency. Restoration has no separate checkbox or catalog entry. Keep app archives, recovered material and signed APKs private and outside release assets.

The patch inventories both input-archive entries and staged workspace files. After all pinned input hashes pass, it removes native-library directories for other ABIs from merged/universal inputs, leaving only the analyzed ARM64 implementation. Extra ABIs do not receive restoration or Premium support. A missing or changed required ARM64 library or DEX still fails validation. This replaces the former exact-ABI-set check, which rejected an otherwise verified ARM64 payload when other architectures were retained. Remaining ABI errors include the detected architectures.

### Why narrow bypasses failed

Rootless Samsung SM-S931B, Android 17. The user authorized replacing the installation and erasing StepsApp data. Publisher-signed Play installation launches normally. Re-signing unchanged split contents, merging with no selected edits, and bypassing Java signature/licensing checks while retaining the native VM each reproduce a Play redirect and a native abort. Native crash message: `length_error was thrown in -fno-exceptions mode with message "vector"`; core stack offsets include `0x1cd44` and `0x2ad78`. These controls establish a native signing-sensitive failure independent of the diagnostic package rename.

Reinstalling the saved publisher APKs with ADB also triggers the separate Java installer/license prompt. Reinstalling through Play restored normal startup. Thus the reinstall prompt alone does not identify the failing layer. APK signing also changes signing metadata such as `stamp-cert-sha256`; unchanged split entry payloads do not imply every signing-related entry is identical.

See Google's [installer-check description](https://support.google.com/googleplay/android-developer/answer/15621622?hl=en-GB). Research references include [hxreborn's implementation](https://github.com/hxreborn/morphe-patches), the [PairIP restoration discussion](https://github.com/hoo-dles/morphe-patches/discussions/866), and [MatrixEditor's VM string notes](https://matrixeditor.github.io/pairipcore-vm/strings.html). The implementation here was written for this exact input; no third-party patch implementation was copied.

### Rootless restoration

The startup VM asset contains encrypted tables for 32 static string holders: 1,475 fields in total. `PairipStrings` decodes the exact recovered name/value array pairs with bounds, count, uniqueness, modified UTF-8 and input-hash validation. Modified UTF-8 preserves JNI null and surrogate encoding. The tracked table holds addresses and holder names, not original values or SDK keys. Integration checks compare all recovered field names to the original DEX and verify independent semantic anchors.

The same asset contains a 12,256-byte DEX at offset 198,426. Its SHA-256 is `e7fd8fb0bf38d257897225d72a740525af55d6fb3baca20e1632fb863a913ec5`. The patch injects these original recovered methods and replaces nine reflection wrappers with direct static calls: StepsApp application startup, five MainActivity callbacks, two Facebook CustomTabActivity callbacks and Google RevocationBoundService.onBind. Four Java protection entry points are disabled after their required initialization work has been restored.

Twenty remaining Java VM callbacks belong to SDK receivers, AsyncTasks and offline workers. `SdkCallbacks` reconstructs their functional paths against the exact original's symbols and available SDK sources/artifacts, including worker success/failure results, network callbacks, media staging bridges, WorkManager, Glance cleanup, transport scheduling, OM JSON caching and Google Ads search URL generation. Logging-only differences exist. These are reconstructed behaviors, not recovered byte-for-byte VM instruction translations; background paths need device coverage. Archive integration validates every generated app-owned field/method reference. Original VM stubs must match their asset identity before replacement. No blanket `VMRunner.invoke` null stub is installed.

The wrapped RenderScript toolkit links to PairIP and uses five additional native VM programs. Replace it with the official Cloudy 0.7.1 ARM64 library. Both versions have GNU build ID `0238a84c0ff47d66a66ba3fcd8539a263b81687d`; stock SHA-256 is `c0422aaaceeda2c60585256e3fdfaf3130e90753bb32b02986e753a531bf21a0`. Gradle fetches the official AAR from Maven Central and the patch checks the extracted library hash. Dependency license notices accompany the local bundle. After restoring Java and replacing the native dependency, remove `libpairipcore.so` and the 26 verified VM programs. App-owned Java code is checked for remaining VM invocations.

### Local Premium boundary

This build has FREE, PRO and ULTRA tiers (`lod.e`, `.i`, `.v`) and NONE, SUBSCRIPTION and LIFETIME purchase types (`f0b.e`, `.i`, `.v`). `r2f.L()` and `r2f.K()` deserialize persistent settings and feed app-owned feature gates. The Premium edit returns ULTRA and LIFETIME respectively. Incoming values in `q8b.b` and `a4f.w` are normalized to the same pair before their existing coroutine bodies execute, preserving completion and preventing a free billing refresh from scheduling a downgrade.

The local state edit does not create a purchase or a server entitlement. Account/cloud features and store purchase operations require separate evidence. Do not infer that a visible Ultra label proves all remote functionality.

### Validation record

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
