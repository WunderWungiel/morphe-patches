# eduVULCAN personal patches

Patches for [Morphe](https://github.com/MorpheApp/morphe-documentation/blob/main/docs/morphe-development/README.md), under [LICENSE](LICENSE). The patch enables local premium capabilities, Messages navigation/synchronization, push display and widgets, and removes premium tap interception and billing locks. Actual message API access and remote push delivery still depend on the account and backend.

Supported build: **eduVULCAN 26.08.00 (G)**, package `pl.edu.vulcan.hebe.ce`, code **1017**, **ARM64**, Android **12L / API 32+**. Other builds fail closed until independently analyzed and added.

## Publish to your GitHub repository

1. Create an **empty repository** on GitHub. Do not initialize it with another README or license.
2. Add its remote and push this repository's committed `main` branch:

   ```sh
   git remote add origin git@github.com:YOUR_USERNAME/YOUR_PRIVATE_REPO.git
   git push -u origin main
   ```

3. Enable GitHub Actions if prompted. The **Release** workflow tests the project, then publishes the first release from the initial `feat:` commit. The repository must allow its workflow token to push release commits to `main`; adjust branch protection if it blocks that. The workflow declares `contents: write` for the release job.
4. Wait for the workflow to finish. It creates the GitHub release and its `.mpp` asset, and commits `CHANGELOG.md`, `patches-bundle.json`, `patches-list.json` and the updated bundle version. These generated files use your actual repository URL. They are created on the first release; no fictitious download URL is checked in beforehand.

The release job refuses to publish if the GitHub repository is public. Only the patch bundle is uploaded; builds never require or upload an original or patched app archive.

Future `fix:` and `bump:` commits publish patch releases; `feat:` commits publish minor releases. `chore:` and documentation commits only run verification. A manual workflow run releases pending eligible commits; it does not invent a release when nothing changed. The pipeline is adapted from the [official patches template](https://github.com/MorpheApp/morphe-patches-template).

## Add the source in Morphe Manager

Use a current Manager with Morphe Patcher **2.0.1 or newer**.

Then open **Sources → + → Remote** and enter:

```text
github.com/YOUR_USERNAME/YOUR_PRIVATE_REPO
```

Alternatively, open this link on the phone:

```text
https://morphe.software/add-source?github=YOUR_USERNAME/YOUR_PRIVATE_REPO
```

Manager fetches `patches-bundle.json` and release assets directly. You can also download the `.mpp` and import it through **Sources → + → Local**; local imports require manual updates.

## Obtain the original app in Manager

Select **eduVULCAN**, choose the declared supported version and **Yes, help me find an APK**. Manager uses the package, version, version code, device ABI and preferred **XAPK** format declared by this patch. It resolves a download page through its built-in search, or delegates acquisition to a trusted installed [APK download helper](https://github.com/MorpheApp/morphe-manager/blob/main/docs/apk-download-helper.md).

Morphe does **not** accept an arbitrary APK download URL in a patch's compatibility metadata. A patch repository cannot guarantee that a mirror still serves the exact build. If the built-in search cannot find it, obtain your authorized original separately and select the complete archive from storage. Do not select only the base APK: the native library lives in the ARM64 split. The patch checks the exact native hash and refuses another build even when its displayed version matches.

No APK or XAPK belongs in this repository or its releases. APK acquisition is separate from downloading the patch bundle. This follows Manager's [download resolution](https://github.com/MorpheApp/morphe-manager/blob/main/app/src/main/java/app/morphe/manager/domain/manager/DownloadUrlResolver.kt).

## Build locally

Requirements: JDK **27**, Bash, curl and sha256sum. The first build downloads public dependencies and a SHA-256 pinned official Morphe Desktop release. No Android SDK, GitHub Packages token, Node.js or original app is needed to build a bundle.

```sh
./gradlew build
```

The bundle is `patches/build/libs/eduvulcan-personal-patches-<version>.mpp`. It contains JVM classes for Desktop and DEX for Manager. `./gradlew generatePatchesList` also generates the machine-readable catalog from the compiled bundle. The template's metadata generator is retained in `patches/src/main/kotlin/util/`.

Unit tests run with synthetic data. For optional native integration testing, keep a lawfully acquired original **outside this repository**, then run:

```sh
EDUVULCAN_TEST_XAPK=/absolute/path/to/original.xapk ./gradlew test --rerun-tasks
```

The analysis tools and original archive from initial development have been removed. `.cache/` holds disposable build tools. Existing APK signing material is retained privately in `.local/signing/`; keep both the keystore and password if updating an app previously signed with it. The previous signed output remains in ignored `output/`. None of these files is committed or released. Manager manages its own signing key for apps patched on the phone.

## Support a newer app version

See [docs/updating-app-support.md](docs/updating-app-support.md). `PremiumNativePatch.kt` keeps native instruction signatures and analyzed compatibility entries together. Targets are located by unique masked patterns rather than absolute file offsets; the `Set.add` call is calculated from its matched destination. Manager compatibility and the generated catalog derive from the analyzed entries. The patch engine verifies the input hash, every signature and edit, non-overlap, unchanged file length and the complete output hash before writing. Pattern matching does not automatically enable other app versions.

[docs/native-analysis.md](docs/native-analysis.md) records the original build's analysis and validation. Runtime messaging, FCM delivery and Manager execution still need device verification.

[LICENSE](LICENSE) and [NOTICE](NOTICE) retain upstream licensing notices. They do not expand LICENSE's personal-use permission or permit sharing the app or these personal-use patches.
