# Repository Guidelines

## Project Structure & Module Organization

This repository builds Wunder's personal-use patches for Morphe, currently for eduVULCAN, Xianyu and StepsApp. Kotlin sources live under `patches/src/main/kotlin/io/github/wunderwungiel/patches/`, with one package per app (`eduvulcan/`, `xianyu/`, `stepsapp/`). Keep app-specific signatures, compatibility declarations and edits in the app's package. Shared native validation and edit primitives live in `shared/native/`; app packages must not import one another. Catalog generation utilities live in `util/` under the same namespace. Tests mirror this layout under `patches/src/test/kotlin/`, including shared native engine tests. Xianyu's injected Java helpers live under `patches/src/xianyuRuntime/java/io/github/wunderwungiel/patches/xianyu/runtime/`; keep their package names and the patch-side DEX descriptors in sync. StepsApp's injected Java helper lives under `patches/src/stepsappRuntime/java/io/github/wunderwungiel/patches/stepsapp/runtime/`. All three apps are included in the default bundle; StepsApp is non-experimental, with its Premium patch selected by default and restoration included as a dependency. See `docs/` for analysis and instructions for supporting another app version. `scripts/setup-tools.sh` fetches and verifies the pinned Morphe Desktop dependency.

## Build, Test, and Development Commands

Use JDK 27, Bash, curl, and sha256sum with the checked-in Gradle wrapper. Building requires no Android SDK or original app archive.

- `./gradlew build` — compile, run tests, and package the Desktop/Manager bundle in `patches/build/libs/` as an `.mpp` file.
- `./gradlew test` — run the automated test suite.
- `./gradlew generatePatchesList` — build the bundle and generate `patches-list.json`.
- `EDUVULCAN_TEST_ARCHIVE=/absolute/path/to/original.apk ./gradlew test --rerun-tasks` — additionally run native integration validation against an authorized external archive.
- `XIANYU_TEST_ARCHIVE=/absolute/path/to/original.xapk ./gradlew test --rerun-tasks` — additionally validate Xianyu edits against an authorized external archive.
- `STEPSAPP_TEST_ARCHIVE=/absolute/path/to/original.xapk ./gradlew test --rerun-tasks` — additionally validate StepsApp restoration and Premium edits against an authorized external archive.

## Coding Style & Naming Conventions

Follow Kotlin official style and `.editorconfig`: four spaces, UTF-8, LF endings, and a final newline; JSON and YAML use two spaces. Use PascalCase for classes and files, such as `NativeBuild.kt` and `NativePattern.kt`, and camelCase for functions and properties. No standalone formatter or linter is currently configured.

## Testing Guidelines

Tests use Kotlin Test with JUnit 5. Name test classes `*Test` and use descriptive backtick function names. Cover valid edits, rejected inputs, hash checks, non-overlap, and preservation of unrelated bytes with synthetic fixtures. External-archive integration tests skip when their environment variables are unset. No numeric coverage threshold is configured. Record device validation and remaining limitations for new app support.

## Commit & Pull Request Guidelines

Follow the configured Conventional Commits release rules: `feat:` produces minor releases; `fix:` and `bump:` produce patch releases. Documentation and `chore:` changes do not trigger releases. In PRs, describe the behavior changed, supported builds affected, validation performed, and any relevant issue. CI must pass `./gradlew build --no-daemon`.

## Private Publication Policy

This is a personal-use repository. New patches SHOULD be included in the normal release bundle and generated catalog through the existing release workflow. Do not add app-specific opt-in build gates or require separate inclusion approval. Keep releases for the owner's personal use; do not share patches or modified app files with third parties. Preserve each app's LICENSE as written.

## Compatibility & Private Materials

Follow each app's LICENSE in `LICENSE` and `docs/updating-app-support.md`. Current implementation and validation records are in `docs/native-analysis.md`, `docs/amoled-analysis.md`, `docs/xianyu-analysis.md` and `docs/stepsapp-analysis.md`; app plans and session handoffs are historical records, not current workspace or device instructions. Never relax native hash checks or advertise unanalyzed builds. Let tooling generate release catalogs. Keep original archives outside the repository; never commit app binaries, tokens, or signing material. Preserve private signing keys in ignored `.local/signing/`.
