# Adding an app build

App versions and patch bundle versions are separate. An Actions release increments the bundle version; it never makes an unexamined app version compatible.

1. Obtain the authorized new original outside the repository. Record the package, exact manifest version name, version code, minimum SDK and ABI. Extract the relevant `libapp.so` only into a temporary directory.
2. Analyze the new native library and callers again. Dart compiler changes can alter offsets, calling conventions, boolean object offsets and code structure. Locate both premium predicates, billing lock visibility and the account capability merge. Check the actual message and push callers, and ensure inverse lock predicates are disabled rather than enabled.
3. Create a new Kotlin file in `patches/src/main/kotlin/pl/edu/patches/eduvulcan/builds/`, modeled on `EduVulcan260800.kt`. Set the new `NativeBuild` version/code/ABI/minSdk, original SHA-256, independent expected output SHA-256 and exact before/after bytes for every edit. Verify file offsets against the ELF segment mapping. Recompute branch displacements; do not copy the old `bl` bytes blindly.
4. Register the profile in `PremiumNativePatch.builds`, newest release first. Keep old profiles to preserve existing support. Only ARM64 library lookup is currently implemented; supporting a new ABI also requires adapting that lookup and independently analyzing its instructions. Do not merely advertise another ABI in metadata.
5. Run `./gradlew build generatePatchesList`, then `EDUVULCAN_TEST_XAPK=/path/to/new-original.xapk ./gradlew test --rerun-tasks`. The optional integration test selects the registered profile by the original native hash and verifies the full output and preservation of bytes outside edits. The other tests need no original app and run in CI.
6. Patch using the new bundle and verify the signed APK, startup, Messages navigation/loading/sending, push registration/delivery in the background, settings and widgets. Add a short analysis/validation record with any limitations.
7. Commit with `bump: support eduVULCAN <version>` or `feat: support eduVULCAN <version>` and push `main`. The existing release workflow regenerates compatibility metadata and publishes a new bundle. Do not manually edit `patches-list.json` or `patches-bundle.json`.

Several ABIs may share a version through its version-code map. If two distinct builds have the same version and ABI but different version codes, extend the compatibility representation before advertising both; the current registry maps one code per ABI per version. Multiple native hashes may share a single advertised version/code only when each has its own independently validated profile.

Never widen compatibility to all versions, remove SHA checks, or treat a matching prologue as enough evidence that offsets still refer to the same functions. A failed check should lead to a new analysis, not relaxed matching.
