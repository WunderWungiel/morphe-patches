# Wunder's patches

Personal-use [Morphe](https://morphe.software) patches. Each app's patches are published under its own LICENSE in [LICENSE](LICENSE).

> Patches for 1 app. Add the bundle in Morphe Manager (see [Install](#install)).

## Patches list

| App | Package | Patches |
| --- | --- | --- |
| [eduVULCAN](#eduvulcan) | `pl.edu.vulcan.hebe.ce` | 2 |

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

## Install

Download the `.mpp` bundle from your repository's releases and import it in Morphe Manager through **Sources → + → Local**. For automatic bundle updates, see [source setup](docs/releases.md).

For eduVULCAN, select the complete original **ARM64 XAPK**, including its native split. The base APK alone is insufficient. Manager can help search for the declared app version; if it cannot find the exact build, select your lawfully acquired original from storage.

Keep the same app signing key for subsequent updates. Manager manages its own signing key for apps patched on the phone.

## Build

Requirements: JDK **27**, Bash, curl and sha256sum. The first build downloads dependencies and a SHA-256 pinned Morphe Desktop release. No Android SDK or original app archive is required.

```sh
./gradlew build
```

The Desktop/Manager bundle is written to `patches/build/libs/morphe-patches-<version>.mpp`. Run `./gradlew generatePatchesList` to generate the catalog from the built bundle.

Tests use synthetic fixtures. To also validate against an authorized eduVULCAN original stored outside the repository:

```sh
EDUVULCAN_TEST_XAPK=/absolute/path/to/original.xapk ./gradlew test --rerun-tasks
```

## Development

- [Release automation and sources](docs/releases.md)
- [Adding support for another app build](docs/updating-app-support.md)
- [Native analysis and validation](docs/native-analysis.md)

Device startup, messaging, FCM delivery and Manager execution still require device validation.

Keep app archives and signed outputs outside the repository. Private signing material belongs in ignored `.local/signing/`; preserve both the keystore and its password.

[LICENSE](LICENSE) and [NOTICE](NOTICE) retain upstream notices. They do not expand the personal-use permission in each app's LICENSE under [LICENSE](LICENSE).
