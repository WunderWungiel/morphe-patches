# Niagara Launcher analysis

## Supported build
- Package: `bitpit.launcher`, version `1.16.37` (version code `1643`), Android 8 / API 26+, target SDK 36. The original is a single universal APK; support is declared for ARM64.
- Original APK SHA-256: `651a6778c1d0f41baf889450fb4459f620b8396bebed05929891825949a054f3`
- `classes.dex` SHA-256: `1a3d683a58da355b0aa40ba757a74383e90431d960a11d8c3bfe980f894cb231`

## Patches
- **Fix One UI touch delay** — shortens the time Samsung phones ignore touches after swiping home. Selected by default: yes.

One UI covers the home app with an input consumer until its closing animation ends, about 0.8 s after release. `HomeActivity.onNewIntent` now starts `TouchReleaseActivity`, an invisible activity in its own task that closes as soon as it gains window focus. From about 0.25 s after release One UI then lets touches through while its animation keeps playing. The [plan and probe results](niagara-touch-lockout-plan.md) have the measurements and the alternatives.

The helper does nothing on other manufacturers' phones, on the lock screen, for intents other than Home, or when Niagara already has window focus. It closes itself after 0.5 s if focus never arrives. When Android starts Niagara from scratch, `onNewIntent` is not called and the original delay remains.

## Validation
- Verified: synthetic tests cover the manifest entry, hook placement, rejected inputs and build metadata. With `NIAGARA_TEST_ARCHIVE` set, the tests also check the original `classes.dex` hash and the hook in the real `HomeActivity`. Morphe Desktop patched the real APK (unsigned). The output manifest has the new activity, and `onNewIntent` starts with the hook followed by its original instructions.
- Measured with a throwaway home app on a Galaxy S25 (One UI 9, Android 17), not with Niagara: taps sent 0.17 s or less after release were lost, and taps sent at 0.22 s or later arrived.
- Device, patched Niagara on the same phone, injected touches: all taps sent at 0.32 s or later arrived; most sent at 0.22 s or earlier were lost. Scrolling, Recents, quick app switching, the Home key and returning from a landscape app worked in one run each.
- Not verified: the lock screen, long press, the alphabet bar and real fingers. Purchases may not carry over to a re-signed build.

## Testing an update
```sh
NIAGARA_TEST_ARCHIVE=/absolute/path/to/niagara.apk ./gradlew test --rerun-tasks
```
