# Niagara Launcher analysis

## Supported build
- Package: `bitpit.launcher`, version `1.16.37` (version code `1643`), Android 8 / API 26+, target SDK 36. The original is a single universal APK; support is declared for ARM64.
- Original APK SHA-256: `651a6778c1d0f41baf889450fb4459f620b8396bebed05929891825949a054f3`
- `classes.dex` SHA-256: `1a3d683a58da355b0aa40ba757a74383e90431d960a11d8c3bfe980f894cb231`

## Patches
- **Fix One UI touch delay** — shortens the time Samsung phones ignore touches after swiping home. Selected by default: yes.

One UI covers the home app with an input consumer until its closing animation ends, about 0.8 s after release. `HomeActivity.onNewIntent` now does one of two things:

- **With Niagara's accessibility service on:** it shows `TouchOverlay`, a transparent accessibility overlay above the input consumer, and forwards its touches to `HomeActivity`. Touches work from about 0.07 s after release. The overlay leaves about the top 200 dp free, because heads-up notifications sit there. It goes away when Niagara gains window focus or pauses, when that strip, the status bar or the gesture bar is touched, or after 1.5 s. It waits for a finger that is still down, except when Niagara pauses.
- **Otherwise, and after an app that rotated the display:** it starts `TouchReleaseActivity`, an invisible activity in its own task that closes as soon as it gains window focus. From about 0.25 s after release One UI then lets touches through while its animation keeps playing.

The service is the one Niagara already has for locking the screen. Turn it on under Settings > Accessibility. `LockScreenService.onServiceConnected` and `onUnbind` hand it to the overlay. The overlay needs Android 11. The [plan and probe results](niagara-touch-lockout-plan.md) have the measurements and the alternatives.

Neither makes apps open sooner. An app started during the closing animation stays hidden until that animation ends, at about 0.79 s. See [App launches](niagara-touch-lockout-plan.md#app-launches-during-the-closing-animation-2026-12-24).

Neither does anything on other manufacturers' phones, on the lock screen, for intents other than Home, or when Niagara already has window focus. The activity closes itself after 0.5 s if focus never arrives. When Android starts Niagara from scratch, `onNewIntent` is not called and the original delay remains.

## Validation
- Verified: synthetic tests cover the manifest entry, placement of the five hooks, rejected inputs and build metadata. With `NIAGARA_TEST_ARCHIVE` set, the tests also check the original `classes.dex` hash and the hooks in the real `HomeActivity` and `LockScreenService`. Morphe Desktop patched the real APK (unsigned). The result installs and runs.
- Measured with a throwaway home app on a Galaxy S25 (One UI 9, Android 17), not with Niagara: taps sent 0.17 s or less after release were lost, and taps sent at 0.22 s or later arrived.
- Device, overlay, injected touches: all 23 taps that landed 66–738 ms after release arrived. Scrolling, long press, the alphabet bar, Recents, quick switch, the Home key and the notification shade worked. With the later top gap and landscape fallback: three of three taps on a heads-up notification at 0.28 s opened it, and taps at 0.38, 0.53 and 0.68 s after a landscape app reached Niagara. A tap in the top gap at 0.23 s was lost.
- Device, invisible activity, injected touches: all taps sent at 0.32 s or later arrived; most sent at 0.22 s or earlier were lost. Scrolling, Recents, quick app switching, the Home key and returning from a landscape app worked in one run each.
- Not verified: the lock screen and real fingers. Purchases may not carry over to a re-signed build.

## Testing an update
```sh
NIAGARA_TEST_ARCHIVE=/absolute/path/to/niagara.apk ./gradlew test --rerun-tasks
```
