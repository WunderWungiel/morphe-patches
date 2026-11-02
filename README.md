# Wunder's patches

Personal-use [Morphe](https://morphe.software) patches. Each app has its own personal-use LICENSE in [LICENSE](LICENSE).

> Patches for 3 apps. Add the bundle in Morphe Manager (see [Install](#install)).

## Patches list

| App | Package | Patches |
| --- | --- | --- |
| [eduVULCAN](#eduvulcan) | `pl.edu.vulcan.hebe.ce` | 2 |
| [Xianyu](#xianyu) | `com.taobao.idlefish` | 3 |
| [StepsApp](#stepsapp) | `com.stepsappgmbh.stepsapp` | 2 |

## Full list

### eduVULCAN

LICENSE: [pl.edu.vulcan.hebe.ce.md](LICENSE)

| Supported app | Version code | ABI | Android |
| --- | --- | --- | --- |
| eduVULCAN `26.08.00 (G)` | `1017` | ARM64 | 12L / API 32+ |

Only independently analyzed builds are supported. Both patches verify exact input and output native library hashes before writing.

| Patch | Description |
| --- | --- |
| Unlock premium | Enables local premium capabilities, Messages navigation and synchronization, push display and widgets. Removes premium tap interception and billing locks. Hides the “Zakup dostępu do usługi rozszerzonej” purchase menu entry and billing-related support prompts that share its visibility check. Message API access and remote push delivery still depend on the account and backend. |
| AMOLED dark theme | Replaces dark backgrounds and surfaces with pure black. Home screen cards use a slightly lighter gray (`#2a2835`) in normal and rearrangement modes to stay distinct. Deselected by default and independent of Unlock premium. Enable dark mode in the app settings after patching. Preserves light mode, text, accents and the high contrast theme. |

### Xianyu

LICENSE: [com.taobao.idlefish.md](LICENSE). Included in the same personal-use release bundle and generated catalog.

| Analyzed app | Version code | ABI | Android |
| --- | --- | --- | --- |
| Xianyu `7.28.86.1` | `529` | ARM64 | 5.0 / API 21+ |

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
| StepsApp `6.13.0` | `436` | ARM64 | 12L / API 32+ |

Both patches are non-experimental. Unlock StepsApp Premium is selected by default and automatically includes Restore StepsApp without PairIP; the restoration patch is deselected on its own. Exact original DEX, startup asset and native library hashes are checked before editing.

| Patch | Description |
| --- | --- |
| Restore StepsApp without PairIP | Restores protected strings, lifecycle methods and SDK callbacks, replaces the wrapped Cloudy native library with its pinned official version, and removes PairIP and its VM assets. Required automatically by Unlock StepsApp Premium. |
| Unlock StepsApp Premium | Makes local entitlement state report Ultra with lifetime access and normalizes entitlement-writer inputs. Does not create a store purchase or server entitlement. |

Complete restoration-only and Premium builds passed rootless device startup checks. Premium persisted across reinstall and cold launch; accent colors, charts, insights and extra goal controls were exercised without a paywall. Physical step counting, background/reboot behavior, completed export/import, full plan generation and account/cloud features still need validation. See [analysis and validation](docs/stepsapp-analysis.md) for exact scope and remaining checks.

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

Tests use synthetic fixtures. To also validate against an authorized eduVULCAN original stored outside the repository:

```sh
EDUVULCAN_TEST_ARCHIVE=/absolute/path/to/original.apk ./gradlew test --rerun-tasks
```

To validate Xianyu against an authorized external original:

```sh
XIANYU_TEST_ARCHIVE=/absolute/path/to/original.xapk ./gradlew test --rerun-tasks
```

To validate StepsApp against an authorized external original:

```sh
STEPSAPP_TEST_ARCHIVE=/absolute/path/to/original.xapk ./gradlew test --rerun-tasks
```

All three integration fixtures accept a standalone APK or a complete XAPK/APKM and locate entries by content path, independent of split filenames. The previous `EDUVULCAN_TEST_XAPK` and `XIANYU_TEST_APKM` variables remain supported as fallbacks. Recorded original-archive checks above describe the formats actually tested; they do not establish device validation for every packaging variant.

## Development

Sources use the `io.github.wunderwungiel.patches` namespace. Under `patches/src/main/kotlin/io/github/wunderwungiel/patches/`, `eduvulcan/`, `xianyu/` and `stepsapp/` own their app-specific patches and compatibility data, `shared/native/` owns the native patch engine and primitives, and `util/` contains catalog generation. Tests mirror these packages. Injected Java helpers live in `patches/src/xianyuRuntime/java/` and `patches/src/stepsappRuntime/java/` under the same namespace. App packages depend on shared code rather than importing another app's implementation.

- [Release automation and sources](docs/releases.md)
- [Adding support for another app build](docs/updating-app-support.md)
- [Native analysis and validation](docs/native-analysis.md)
- [Xianyu analysis and validation](docs/xianyu-analysis.md)
- [StepsApp analysis and validation](docs/stepsapp-analysis.md)

Device startup, messaging, FCM delivery and Manager execution still require device validation.

Keep app archives and signed outputs outside the repository. Private signing material belongs in ignored `.local/signing/`; preserve both the keystore and its password.

[LICENSE](LICENSE) and [NOTICE](NOTICE) retain upstream notices. They do not expand the personal-use permission in each app's LICENSE under [LICENSE](LICENSE).
