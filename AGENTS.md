# Repository Guidelines

## Project Structure & Module Organization

This repository builds Wunder's personal-use patches for Morphe. eduVULCAN is the first supported app; more will follow. The Kotlin implementation lives in `patches/src/main/kotlin/pl/edu/patches/eduvulcan/`; native signatures and independently analyzed compatibility entries live in `PremiumNativePatch.kt` and `AmoledNativePatch.kt`, with shared validation in `NativePatcher.kt`. Catalog generation utilities live in `patches/src/main/kotlin/util/`. Tests mirror the package layout under `patches/src/test/kotlin/`. See `docs/` for native analysis and instructions for supporting another app version. `scripts/setup-tools.sh` fetches and verifies the pinned Morphe Desktop dependency.

## Build, Test, and Development Commands

Use JDK 27, Bash, curl, and sha256sum with the checked-in Gradle wrapper. Building requires no Android SDK or original app archive.

- `./gradlew build` — compile, run tests, and package the Desktop/Manager bundle in `patches/build/libs/` as an `.mpp` file.
- `./gradlew test` — run the automated test suite.
- `./gradlew generatePatchesList` — build the bundle and generate `patches-list.json`.
- `EDUVULCAN_TEST_ARCHIVE=/absolute/path/to/original.apk ./gradlew test --rerun-tasks` — additionally run native integration validation against an authorized external archive.

## Coding Style & Naming Conventions

Follow Kotlin official style and `.editorconfig`: four spaces, UTF-8, LF endings, and a final newline; JSON and YAML use two spaces. Use PascalCase for classes and files, such as `NativeBuild.kt` and `NativePattern.kt`, and camelCase for functions and properties. No standalone formatter or linter is currently configured.

## Testing Guidelines

Tests use Kotlin Test with JUnit 5. Name test classes `*Test` and use descriptive backtick function names. Cover valid edits, rejected inputs, hash checks, non-overlap, and preservation of unrelated bytes with synthetic fixtures. The external-archive integration test skips when its environment variable is unset. No numeric coverage threshold is configured. Record device validation and remaining limitations for new app support.

## Commit & Pull Request Guidelines

Follow the configured Conventional Commits release rules: `feat:` produces minor releases; `fix:` and `bump:` produce patch releases. Documentation and `chore:` changes do not trigger releases. In PRs, describe the behavior changed, supported builds affected, validation performed, and any relevant issue. CI must pass `./gradlew build --no-daemon`.

## Compatibility & Private Materials

Follow `LICENSE` and `docs/updating-app-support.md`. Never relax native hash checks or advertise unanalyzed builds. Let tooling generate release catalogs. Keep original archives outside the repository; never commit app binaries, tokens, or signing material. Preserve private signing keys in ignored `.local/signing/`.
