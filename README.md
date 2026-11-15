# Wunder's patches

Personal-use [Morphe](https://morphe.software) patches. Each app has its own personal-use LICENSE in [LICENSE](LICENSE).

> Patches for 4 apps. Add the bundle in Morphe Manager (see [Install](#install)).

## Patches list

| App | Package | Patches |
| --- | --- | --- |
| [Xianyu](#xianyu) | `com.taobao.idlefish` | 3 |
| [StepsApp](#stepsapp) | `com.stepsappgmbh.stepsapp` | 2 |
| [Flame](#flame) | `com.aura.streaktracker` | 1 |
| [SAFE Intercom](#safe-intercom) | `pl.safe.intercom` | 1 |

## Full list

### Xianyu

LICENSE: [com.taobao.idlefish.md](LICENSE). Included in the same personal-use release bundle and generated catalog.

| Analyzed app | Version code | ABI | Android |
| --- | --- | --- | --- |
| Xianyu `7.29.10` | `530` | ARM64 | 5.0 / API 21+ |

All patches are non-experimental and selected by default. Automated checks against the original APKM and an independently supplied XAPK pass. A scoped SecurityGuard compatibility dependency fixes the reproduced Mtop AppKey/signing failure after re-signing; the combined Desktop build loads home products and guest search results on the test device. The replacement item-sharing flow opens the native Android share sheet with a locally generated Goofish URL; two real products and the native Copy Link action passed device checks. A fresh Manager-generated build still needs separate validation.

| Patch | Description |
| --- | --- |
| Allow guest link sharing | Intercepts recognized item shares and opens Android’s native share sheet with a locally generated `https://www.goofish.com/item?id=…` link. Other share types retain their original behavior. |
| Allow screenshots | Removes `FLAG_SECURE` from the 11 verified `Window.addFlags` sites (login, Alipay payment/password, mini-app container, meet and rental QR pages) and silences Xianyu's screenshot detector, so no feedback popup or screenshot-info upload follows a capture. Verifies the original `classes`, `classes2`, `classes3`, `classes8` and `classes9` DEX hashes. Dynamically loaded content and web-view JavaScript screenshot events are not covered. |
| Suppress search login popup | Skips the dedicated delayed extra-login callback from search activity and suggestions. Preserves explicit login, account state, and Mtop signing. Does not remove the separate AI-search authentication gate. |

Select the complete original app containing its ARM64 native libraries and enable the desired patches together in one pass. All depend on the same hidden signing compatibility patch, which verifies the original initialization DEX and two SDK security images. Its app-local identity archive contains public signing metadata and images copied from that input; the release bundle contains no original APK or security images. The sharing patch also checks its original DEX and native hashes; the search patch verifies original native signatures and the expected output hash. See [analysis and validation](docs/xianyu-analysis.md) for scope, controls, and remaining checks.

### StepsApp

LICENSE: [com.stepsappgmbh.stepsapp.md](LICENSE). Included in the same personal-use release bundle and generated catalog.

| Analyzed app | Version code | ABI | Android |
| --- | --- | --- | --- |
| StepsApp `6.15.0` | `440` | ARM64 | 12L / API 32+ |

Both patches are non-experimental. Unlock StepsApp Premium is selected by default and automatically includes Restore StepsApp without PairIP; the restoration patch is deselected on its own. Exact original DEX, startup asset and native library hashes are checked before editing.

| Patch | Description |
| --- | --- |
| Restore StepsApp without PairIP | Restores protected strings, lifecycle methods and SDK callbacks, replaces the wrapped Cloudy native library with its pinned official version, and removes PairIP and its VM assets. Required automatically by Unlock StepsApp Premium. |
| Unlock StepsApp Premium | Makes local entitlement state report Ultra with lifetime access and normalizes entitlement-writer inputs. Does not create a store purchase or server entitlement. |

Complete restoration-only and Premium builds passed rootless device startup checks. Premium persisted across reinstall and cold launch; accent colors, charts, insights and extra goal controls were exercised without a paywall. Physical step counting, background/reboot behavior, completed export/import, full plan generation and account/cloud features still need validation. See [analysis and validation](docs/stepsapp-analysis.md) for exact scope and remaining checks.

### Flame

LICENSE: [com.aura.streaktracker.md](LICENSE). Included in the normal bundle and generated catalog.

| Analyzed app | Version code | ABI | Android |
| --- | --- | --- | --- |
| Habit Tracker - Flame `1.15.1` | `92` | ARM64 | 7.0 / API 24+ |

**Unlock Flame Premium** is selected by default. It makes local subscription selectors and paywall checks report paid access and includes the startup licensing adjustment required after re-signing. Exact original Hermes and startup DEX hashes are checked; unrelated code is preserved. No store purchase or remote entitlement is created. The Desktop build starts and Settings shows Pro Plan Enabled; the owner has since validated 1.15.1 on device. Compatibility is non-experimental. See [analysis and validation](docs/flame-analysis.md).

Validate against the complete authorized APKPure archive with `FLAME_TEST_ARCHIVE=/absolute/path/to/original.xapk ./gradlew test --rerun-tasks`.

### SAFE Intercom

LICENSE: [pl.safe.intercom.md](LICENSE). Included in the normal bundle and generated catalog.

| Analyzed app | Version code | ABI | Android |
| --- | --- | --- | --- |
| SAFE Intercom `2.0.0.6528` | `6528` | ARM64 | 10 / API 29+ |

**Allow local network access** is selected by default. The app targets Android 17 but never declares `ACCESS_LOCAL_NETWORK`, so Android 17 silently blocks its connections to the intercom on Wi-Fi (it works only over a VPN). The patch declares the permission and asks for it once per launch when the app is opened. The exact original `classes.dex` is checked; the only code change is one call at the start of the launcher activity's `onResume`. The patched app replaces the stock one, so uninstall the original first. Device validation is still to be recorded. See [analysis and validation](docs/safe-intercom-analysis.md).

Validate against the original with `SAFE_INTERCOM_TEST_ARCHIVE=/absolute/path/to/base.apk ./gradlew test --rerun-tasks`.

## Install

Download the `.mpp` bundle from your repository's releases and import it in Morphe Manager through **Sources → + → Local**. For automatic bundle updates, see [source setup](docs/releases.md).

For each app, select a lawfully acquired, complete original of the listed **ARM64 build**. Use an APK containing the required code, resources and native libraries, or a complete XAPK/APKM that Morphe can merge. A base APK missing its native split is insufficient. The archive format alone does not establish compatibility: exact content checks still apply, and another distribution of the same version may contain different bytes. Manager can help search for the declared app version; if it cannot find the exact build, select your original from storage.

Keep the same app signing key for subsequent updates. Manager manages its own signing key for apps patched on the phone.

## Build

Requirements: JDK **27**, Bash, curl and sha256sum. The first build downloads dependencies and a SHA-256 pinned Morphe Desktop release. No Android SDK or original app archive is required.

```sh
./gradlew build
```

The Desktop/Manager bundle is written to `patches/build/libs/morphe-patches-<version>.mpp`. Run `./gradlew generatePatchesList` to generate the catalog from the built bundle.

Tests use synthetic fixtures. To also validate Xianyu against an authorized original stored outside the repository:

```sh
XIANYU_TEST_ARCHIVE=/absolute/path/to/original.xapk ./gradlew test --rerun-tasks
```

To validate StepsApp against an authorized external original:

```sh
STEPSAPP_TEST_ARCHIVE=/absolute/path/to/original.xapk ./gradlew test --rerun-tasks
```

Both integration fixtures accept a standalone APK or a complete XAPK/APKM and locate entries by content path, independent of split filenames. The previous `XIANYU_TEST_APKM` variable remains supported as a fallback. Recorded original-archive checks above describe the formats actually tested; they do not establish device validation for every packaging variant.

## Development

Sources use the `io.github.wunderwungiel.patches` namespace. Under `patches/src/main/kotlin/io/github/wunderwungiel/patches/`, `xianyu/`, `stepsapp/`, `flame/` and `safeintercom/` own their app-specific patches and compatibility data, `shared/native/` owns the native patch engine and primitives, and `util/` contains catalog generation. Tests mirror these packages. Injected Java helpers live in `patches/src/xianyuRuntime/java/` and `patches/src/stepsappRuntime/java/` and `patches/src/safeintercomRuntime/java/` under the same namespace. App packages depend on shared code rather than importing another app's implementation.

- [Release automation and sources](docs/releases.md)
- [Adding support for another app build](docs/updating-app-support.md)
- [Xianyu analysis and validation](docs/xianyu-analysis.md)
- [StepsApp analysis and validation](docs/stepsapp-analysis.md)
- [Flame analysis and validation](docs/flame-analysis.md)
- [SAFE Intercom analysis and validation](docs/safe-intercom-analysis.md)

Keep app archives and signed outputs outside the repository. Private signing material belongs in ignored `.local/signing/`; preserve both the keystore and its password.

[LICENSE](LICENSE) and [NOTICE](NOTICE) retain upstream notices. They do not expand the personal-use permission in each app's LICENSE under [LICENSE](LICENSE).
