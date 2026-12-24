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

The service is the one Niagara already has for locking the screen. Turn it on under Settings > Accessibility. `LockScreenService.onServiceConnected` and `onUnbind` hand it to the overlay. The overlay needs Android 11.

An app started during the closing animation stays hidden until that animation ends, at about 0.79 s. With the overlay and one extra permission, the patch avoids this. The overlay holds back the end of a tap, `ClosingAnimation` sets the global `animator_duration_scale` to 0, and One UI ends its animation. Once Niagara has focus, or after 150 ms, the normal scale is restored and the tap passed on, so the app opens with its usual animation. Scrolls, longer presses and taps made once Niagara has focus are passed on directly. A press counts as longer after 300 ms, or sooner if the phone's long-press delay is under 0.5 s.

Grant the permission once from a computer. It survives updates but not an uninstall. Without it, taps work but apps wait for the animation:

```sh
adb shell pm grant bitpit.launcher android.permission.WRITE_SECURE_SETTINGS
```

The normal scale is saved before each change and restored when Niagara next gains focus or its service starts, in case Niagara dies in between.

The patch does nothing on other manufacturers' phones, on the lock screen, for intents other than Home, or when Niagara already has window focus. The invisible activity closes itself after 0.5 s if focus never arrives. When Android starts Niagara from scratch, `onNewIntent` is not called and the original delay remains.

## Findings
Times are from swipe release on a Galaxy S25 (One UI 9, Android 17), system animations at 1x.

- **Cause.** One UI Home (`com.sec.android.app.launcher`, log tag `HoneySpace`) enables a full-screen `recents_animation_input_consumer` until its closing animation ends. Niagara gained focus at 0.80 s in every trial, regardless of swipe speed or length. `onNewIntent` arrives within about 10 ms. Niagara's own close animation is not the cause.
- **Animation scales.** Animator 0 gave focus at 30–38 ms and Animator 0.5x at 410–417 ms. Transition 0 and Window 0 changed nothing. One UI Home's spring reads the animator scale on every frame, so setting it to 0 ends a running animation within 22–28 ms.
- **Invisible activity.** It has no effect in the same task as home, or when finished before it has focus. Holding it for 900 ms lost every tap.
- **Rotation.** After a landscape app One UI hides the overlay until it rotates the display back at about 0.74 s. The invisible activity makes it rotate at about 0.05 s.
- **Notifications.** Heads-up notifications and the shade lie below the overlay. An incoming-call banner reached 145 dp.
- **App launches.** Shell merges a launch into the running recents transition and hides the new task. In 17 launches requested 89–758 ms after the Home intent, the app gained focus at 788–802 ms every time. Restoring the scale before launching keeps the opening animation. Launching first is about 0.05 s faster but shows none.
- **Launch workarounds without gain.** Home or Back key, no animation, a custom animation, `FLAG_ACTIVITY_TASK_ON_HOME`, the Home intent first, a translucent helper, a freeform helper and `makeLaunchIntoPip`.
- **Rejected.** A helper that enters picture-in-picture cancels the animation (app visible at about 0.21 s), but the system draws a card with its icon for about 0.5 s. A source rectangle or closing the helper early did not hide it.
- **Accessibility service.** Turning it on within a second of an install left it marked as crashed until it was turned off and on again.

## Validation
- Verified: synthetic tests cover the manifest entry, placement of the five hooks, rejected inputs and build metadata. With `NIAGARA_TEST_ARCHIVE` set, the tests also check the original `classes.dex` hash and the hooks in the real `HomeActivity` and `LockScreenService`. Morphe Desktop patched the real APK (unsigned). The result installs and runs.
- Measured with a throwaway home app on a Galaxy S25 (One UI 9, Android 17), not with Niagara: taps sent 0.17 s or less after release were lost, and taps sent at 0.22 s or later arrived.
- Device, overlay, injected touches: all 23 taps that landed 66–738 ms after release arrived. Scrolling, long press, the alphabet bar, Recents, quick switch, the Home key and the notification shade worked. With the later top gap and landscape fallback: three of three taps on a heads-up notification at 0.28 s opened it, and taps at 0.38, 0.53 and 0.68 s after a landscape app reached Niagara. A tap in the top gap at 0.23 s was lost.
- Device, ending the closing animation, injected taps on Firefox 0.04–0.6 s after release: Firefox had focus about 0.1–0.16 s after the tap, against 0.67 s without it. A scroll and a long press left the scale alone. After Niagara was crashed while the scale was 0, it was back to normal within about 0.3 s (two runs).
- Device, invisible activity, injected touches: all taps sent at 0.32 s or later arrived; most sent at 0.22 s or earlier were lost. Scrolling, Recents, quick app switching, the Home key and returning from a landscape app worked in one run each.
- Not verified: the lock screen, real fingers, the looks inside Niagara and dragging an app out of a long press. The later fixes for held taps (focus or a timeout arriving mid-tap, a second tap, short long-press delays) are only compiled, not tried on a device. Purchases may not carry over to a re-signed build.

## Measuring on a phone
Run with `adb shell sh`. This opens real apps, so keep runs short. Look up the position of a harmless app first; Firefox was at (400, 1663).

```sh
for d in 0.1 0.4 0.7 0.9; do
  am start -a android.settings.SETTINGS >/dev/null; sleep 4
  input swipe 540 2335 540 1100 120; log -t NIAT released
  sleep $d; log -t NIAT tap; input tap 400 1663; sleep 1.2
done
```

Then read `adb logcat -d -b main,system,events -v epoch` and filter for `NIAT`, `Focus entered window`, `input_interaction` and `START u0`. `input_interaction` names the window that received a touch.

- Stay away from Niagara for 4 s before each trial, or it can return to the search page. Pressing Home while already home also opens search.
- In `dumpsys input` the input consumer stays listed after it is gone. Check for `NOT_VISIBLE`.
- To turn the service on over adb, append to `enabled_accessibility_services`; never replace the list.

## Testing an update
```sh
NIAGARA_TEST_ARCHIVE=/absolute/path/to/niagara.apk ./gradlew test --rerun-tasks
```
