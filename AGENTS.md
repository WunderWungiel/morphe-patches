# Repository Guidelines

## Skills and analyses

The skills in `.agents/skills/` cover the recurring work. Read the `SKILL.md` if your agent does not load skills by itself; `.claude/skills/` links to the same files.

- [add-app](.agents/skills/add-app/SKILL.md) to support an app that has no patches yet.
- [add-patch](.agents/skills/add-patch/SKILL.md) to add or extend a patch of a supported app.
- [bump-app](.agents/skills/bump-app/SKILL.md) for requests like “bump Flame to 1.16.0” or “add support for StepsApp X.Y.Z”.
- [validate-patches](.agents/skills/validate-patches/SKILL.md) after changing patches, extensions or the build. A green build does not show that the patches still work on the real apps.
- [debug-app](.agents/skills/debug-app/SKILL.md) when a patched app misbehaves, or to test it on a phone or emulator.

Each app has an analysis in `docs/`: how its patches work, what to check in a new version, and what was never tested on a device. Keep it to the current state, without test logs or history.

## Repository layout

This repository builds Wunder’s personal-use Morphe patches for StepsApp, Flame, eduVULCAN, Fruit Ninja Classic, Niagara Launcher, MobiOffice and Battery Guru.

- Kotlin patches live under `patches/src/main/kotlin/io/github/wunderwungiel/patches/`. Keep app-specific compatibility, signatures and edits inside `stepsapp/`, `flame/`, `eduvulcan/`, `fruitninja/`, `niagara/`, `mobioffice/` or `batteryguru/`. App packages must not import one another.
- Shared native validation and edit primitives live in `shared/native/`. Catalog generation lives in `util/`. Tests mirror the main Kotlin packages under `patches/src/test/kotlin/`.
- The extensions, Java code added to the apps, live in `extensions/<app>/src/main/java/`. Keep their package names in sync with the patch-side DEX descriptors. They have no Gradle projects of their own, because the Morphe plugin needs an Android SDK for those; `patches/build.gradle.kts` compiles them to `extensions/<app>.mpe`.

## Build and test

Use JDK 27, Bash, curl, and sha256sum with the checked-in Gradle wrapper. Building requires no Android SDK or original app archive.

- `./gradlew build` — compile, run tests, and package the Desktop/Manager bundle in `patches/build/libs/` as an `.mpp` file.
- `./gradlew test` — run the automated test suite.
- `./gradlew generatePatchesList` — build the bundle and generate `patches-list.json`.
- `./scripts/setup-tools.sh` — fetch and verify the pinned Morphe Desktop, used to patch real apps. The build does not need it.
- `./scripts/patch-app.sh` — patch an app with `--validate` and fail if the log reports a problem.
- `./scripts/compare-bundles.sh` — patch an app with two bundles and list the APK entries that differ.

Use Kotlin Test with JUnit 5. Name test classes `*Test` and use descriptive backtick function names. Use synthetic fixtures for valid edits, rejected inputs, exact hashes, non-overlap and preservation of unrelated bytes. External archive tests skip when their environment variables are unset. The validate-patches skill lists them.

## Coding style

Follow the [patch guidelines of Morphe](https://github.com/MorpheApp/morphe-patches/blob/main/CONTRIBUTING.md) where they apply to a single-version, single-owner repository:

- Declare patches with `patch()`, not the deprecated `bytecodePatch`, `resourcePatch` and `rawResourcePatch`.
- Find DEX code with a `Fingerprint` that matches exactly one method, and prefer strings and Android API calls to obfuscated names. Write inserted code as inline smali. Only StepsApp's restoration and Premium edits do not follow this: they depend on obfuscated names and the exact build. If a branch leads to the instruction you insert at, use `addInstructionsAtControlFlowLabel`, or the branch skips the new code.
- Accept and advertise only builds that were analyzed, with an exact version check.
- Morphe's fingerprints only search DEX code. For native libraries and Hermes bundles, keep the exact hashes and original bytes: a wrong edit there corrupts the app without an error.
- Extensions reach obfuscated app classes through an interface added with `addPatchInterface()`, not reflection. Methods called from patched code catch and log their errors, so a failing patch does not crash the app. Mark methods that can return null with `@Nullable`.

Follow Kotlin official style and `.editorconfig`. Use four spaces, UTF-8, LF endings and a final newline. Use two spaces for JSON and YAML. Use PascalCase for classes and files and camelCase for functions and properties.

## Commits and releases

Use Conventional Commits. `feat:` produces a minor release and appears under Features in release notes. `fix:` and `bump:` produce a patch release and appear under Bug Fixes and 🚀 Updated App Support respectively. Name app bumps `bump(<app>): support <version>`, for example `bump(flame): support 1.16.2`. Documentation, `chore:`, `refactor:`, `test:`, `build:` and `ci:` changes do not trigger releases and stay out of release notes. In PRs, describe the behavior change, supported builds, validation and any relevant issue. CI must pass `./gradlew build --no-daemon`.

Include all patches in the normal [release workflow](docs/releases.md) and generated catalog. Use the existing inclusion rules without app-specific build gates or separate inclusion approval. Keep StepsApp non-experimental, with Premium selected by default and restoration as a dependency. Keep releases and patched apps for the owner’s personal use. The owner is assumed to hold the required permissions.

Keep original archives outside the repository and private signing keys in ignored `.local/signing/`. Never commit app binaries, tokens or signing material. Generate release catalogs through the existing tooling.
