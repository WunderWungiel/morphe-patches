# Niagara touch lockout on One UI: plan and handoff

Status (2026-12-24): option A, the accessibility overlay, is built on branch `niagara-touch-lockout` and installed on the owner's phone. Taps work from about 0.07 s after release, instead of 0.8 s originally and 0.25 s with option B. Option B, the invisible activity, stays as the fallback while Niagara's accessibility service is off. What is left is in [Open checks](#open-checks).

**Goal:** taps and scrolls work within about 100 ms of swiping home, with system animations left at 1x. A workaround is acceptable.

## Input

- `~/Downloads/bitpit.launcher_1.16.37-1643_minAPI26(arm64-v8a,armeabi-v7a,x86,x86_64)(nodpi)_apkmirror.com.apk`
- Package `bitpit.launcher`, version 1.16.37, code 1643, minSdk 26, targetSdk 36, single APK.
- APK SHA-256: `651a6778c1d0f41baf889450fb4459f620b8396bebed05929891825949a054f3`
- `classes.dex` SHA-256: `1a3d683a58da355b0aa40ba757a74383e90431d960a11d8c3bfe980f894cb231`
- Device: Galaxy S25 (SM-S931B), One UI 9, Android 17 (SDK 37), gesture navigation, connected over wireless adb.
- Decompiler: `~/Projects/Android/Flappy Bird/tools/jadx/bin/jadx` (1.5.1; the whole APK takes about 6 s).

## Established facts

- When a swipe home starts, One UI Home (`com.sec.android.app.launcher`, log tag `HoneySpace`) enables a full-screen `recents_animation_input_consumer`. It takes all touches until Samsung's closing animation ends.
- Measured from swipe release to Niagara gaining focus: 0.80 s in every trial at 1x, regardless of swipe speed or length. With all three animation scales at 0 it was 30–40 ms (3 trials).
- Taps up to 0.72 s after release were lost. Taps from 0.87 s on launched an app within about 15–30 ms, so Niagara itself is not slow.
- With an injected Home key, focus arrived after about 0.1 s. Real button navigation mode was not tested.
- The owner's original "2 seconds" was an estimate. They confirmed about 1 s is right.
- `HomeActivity` gets `onNewIntent`/`onStart` within about 10 ms of release, and `onWindowFocusChanged(true)` when the blocker goes. These bracket the lockout, and all three names are unobfuscated.
- Niagara's own close animation (`CloseAppAnimationView`, `/toggle-close-app-animation`) is not the cause: toggling it changed nothing.
- Niagara already declares an accessibility service, `bitpit.launcher.lock_screen.LockScreenService`.

## Phase 1: cheap probes, no Niagara patch

1. **Settings only.** Record the current values, then test Animator, Transition and Window scale at 0 one at a time, then Animator at 0.5x. Restore the recorded values.
2. **Cut the animation short.** Use a tiny throwaway app as the home app that opens and closes an invisible activity on return. Check whether the blocker goes early, and look for flicker or broken Recents.
3. **Catch the touches.** In the same app, show a transparent accessibility overlay on return. Check whether it sits above the blocker and receives taps.

Report the results before Phase 2. Stop if one scale alone is good enough for the owner (not answered yet), or if probes 2 and 3 both fail and the owner does not want option C.

### Phase 1 results (2026-12-24)

Times are from swipe release. Probes 2 and 3 used a throwaway home app, since removed, that showed the same 0.80 s lockout as Niagara.

- **Scales** (3 trials each): Animator 0 gave focus at 30–38 ms and Animator 0.5x at 410–417 ms. Transition 0 and Window 0 changed nothing (801–810 ms).
- **Invisible activity, same task as home:** no effect, whether closed at once or after 150 ms.
- **Invisible activity, own task** (`taskAffinity`, `singleTask`, `NEW_TASK`, no animation), started in `onNewIntent` and finished when it gains window focus at about 50 ms: `HomeActivity` then receives touches directly. Taps sent at 75, 121 and 170 ms were lost; those at 221, 321 and 521 ms arrived. Window focus still comes at about 0.80 s. It must be finished after gaining focus: finishing it in `onResume` had no effect, and holding it for 900 ms lost every tap.
- **Accessibility overlay**, shown in `onNewIntent`: attached within 8 ms and received every touch tried, the earliest sent at 72 ms (3 taps, 3 drags). A drag still in progress when the overlay is removed loses its end, as Phase 3 expects.
- **Looks:** in video at 30 fps (2 runs each) neither candidate flickered. The own-task activity showed a faint darker band at the status bar during the fade. The app visibly finishes closing long before the lockout ends.
- **Recents:** a swipe up and hold 0.2 s after release opened Recents with both candidates.

Not tested: either candidate inside Niagara, quick app switching, rotation, the lock screen, or real fingers.

## Option B results in Niagara (2026-12-24)

Injected touches on the patched 1.16.37, animations at 1x. See the [analysis](niagara-analysis.md) for how the patch works.

- **Taps:** all lost when sent up to 0.22 s after release, apart from two of the five sent at 0.220–0.225 s. All taps sent at 0.32 s or later arrived, and Niagara requested Firefox about 25–30 ms after the tap.
- **Why the early ones are lost:** up to about 0.09 s the blocker takes them. From about 0.12 to 0.22 s the event log shows no app window receiving them at all, not even Niagara's.
- **Also worked** (one run each): a scroll begun 0.25 s after release reached Niagara, Recents opened, a quick switch went to the previous app, the Home key gave focus in about 0.09 s, and a tap 0.6 s after leaving a landscape app arrived. The helper did not start when Home was pressed on the home screen. No crashes.
- **Not checked:** the lock screen, long press, the alphabet bar, the looks inside Niagara, and real fingers.

## Option A results in Niagara (2026-12-24)

Injected touches on the patched 1.16.37 with the accessibility service on, animations at 1x. Times are from swipe release.

- **Taps:** one tap that landed at 31 ms was lost to the blocker. All 23 that landed between 66 and 738 ms reached Niagara through the overlay, and Niagara requested Firefox 6–14 ms later. Firefox did not become visible until the closing animation ended, see [below](#app-launches-during-the-closing-animation-2026-12-24).
- **Gestures begun at about 0.1 s:** scrolling and the alphabet bar worked (one run each), and a drag that lasted past the focus change finished intact. Long press opened the app menu in 4 of 5 runs. The one miss came right after the scroll trial, was not explained and did not recur.
- **Navigation** (one run each): Recents, quick switch, the Home key followed by a tap, and a second swipe home all worked. No crashes and no leftover overlay.
- **Notification shade:** the overlay sits above it, so at first taps on the shade would have gone to Niagara for up to 1.5 s. `FLAG_WATCH_OUTSIDE_TOUCH` now removes the overlay when the status bar is touched. Retested once, and the tap reached the shade.
- **Leaving a landscape app:** no improvement. Taps up to 0.58 s were lost. One UI hides the overlay until it rotates the display back at about 0.74 s. The invisible activity makes it rotate at about 0.05 s: taps at 0.37, 0.52 and 0.67 s arrived and one at 0.22 s was lost. The patch now uses it in this case. Retested with the service on: taps at 0.38, 0.53 and 0.68 s arrived.
- **Heads-up notifications:** the overlay took both taps on a notification at 0.28 s. With the fallback both opened it. The overlay now leaves the top 200 dp free; an incoming-call banner reached 145 dp. Retested: three of three taps opened the notification. A tap in that strip with no notification is lost.
- **Long-press menu:** it is part of the `HomeActivity` window, so forwarded touches reach it.
- **Swiping home on the home screen:** Niagara kept focus and neither option started (one run).
- **Fallback:** with the service disconnected, option B ran with its earlier timing.
- **Reinstalling** with the service already on reconnected it. Turning the service on within a second of an install left it marked as crashed until it was turned off and on again.

## App launches during the closing animation (2026-12-24)

An app launched before the closing animation ends stays hidden until then. Shell merges the launch into the running recents transition and hides the new task, and One UI Home ignores it. In 17 logged launches requested 89–758 ms after the Home intent, the app gained focus at 788–802 ms every time. Launches after the animation took 48–76 ms.

Tried with a throwaway app, since removed:

- **No gain:** Home or Back key, no animation, a custom animation, `FLAG_ACTIVITY_TASK_ON_HOME`, the Home intent first, a translucent helper, a freeform helper and `makeLaunchIntoPip`.
- **Works, now in the patch:** setting `animator_duration_scale` to 0 during the animation. One UI Home's spring reads the scale on every frame, so the animation ended 22–28 ms later (5 of 5). Restoring the scale before launching the app keeps its opening animation. Launching first is about 0.05 s faster but shows no opening animation. See the [analysis](niagara-analysis.md#patches).
- **Works, but rejected:** launching the app and then an invisible helper that enters picture-in-picture makes Shell cancel the animation. The app was visible at about 0.21 s. The system then draws a card with the helper's icon over the app for about 0.5 s. A source rectangle or closing the helper early did not hide it.

## Open checks

- Real fingers, the lock screen, the looks, and dragging an app out of a long press.

Option C, only if both fail: keep animations off system-wide and override the animator scale inside Niagara's process.

## Phase 4: verify on the phone

- Tap at 0.1, 0.4, 0.7 and 0.9 s after release, 10 times each. Also check scrolling, long press and the alphabet bar.
- Check Recents, quick app switching, the lock screen, rotation and the Home key.

## Measuring

To test without opening apps, tap empty wallpaper at (620, 260) and read `input_interaction` in the event log. It names the window that received the touch: `HomeActivity`, `recents_animation_input_consumer`, or neither when the tap is lost.

Run on the phone with `adb shell sh`. Firefox was at (400, 1663) on the home page; look it up again first.

```sh
for d in 0.1 0.4 0.7 0.9; do
  am start -a android.settings.SETTINGS >/dev/null; sleep 4
  input swipe 540 2335 540 1100 120; log -t NIAT released
  sleep $d; log -t NIAT tap; input tap 400 1663; sleep 1.2
done
```

Then read `adb logcat -d -b main,system,events -v epoch` and filter for `NIAT`, `Focus entered window`, `input_interaction` and `START u0`.

- Stay away from Niagara for 4 s before each trial. After a short absence it can return to the search page, where the target is missing.
- Pressing Home while already home opens search.
- In `dumpsys input`, the blocker stays listed after it is gone. Check for `NOT_VISIBLE`, not just its name.
- A swipe or tap opens real apps on the owner's phone. Keep runs short.

## Limits

- The approval for a throwaway home app covered Phase 1 only. That app has been removed.
- The phone now runs the patched build. Sign the next one with the same key to install over it, and ask the owner which key that was. **Ask before uninstalling Niagara**, because that deletes its data.
- Ask before pushing or releasing.
- One UI updates can break A or B, and obfuscated names change with each Niagara version.
