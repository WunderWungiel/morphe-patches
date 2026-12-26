# Wunder's patches

Personal-use [Morphe](https://morphe.software) patches for apps I use.

<a href="https://morphe.software/add-source?github=WunderWungiel/morphe-patches">
  <img src=".github/assets/add-to-morphe.svg" alt="Add to Morphe" height="48">
</a>

## Patches

<!-- PATCHES_START -->
> **[v1.14.0](https://github.com/WunderWungiel/morphe-patches/releases/tag/v1.14.0)**&nbsp;&nbsp;&middot;&nbsp;&nbsp;`main`&nbsp;&nbsp;&middot;&nbsp;&nbsp;**12 patches** across **6 apps**&nbsp;&nbsp;&middot;&nbsp;&nbsp;[Full details](PATCHES.md)

| # | App | Patches | Version | Package |
|---|---|---|---|---|
| 1 | [**eduVULCAN**](PATCHES.md#eduvulcan-pleduvulcanhebece) | 3 | `26.09.02 (G)` | [`pl.edu.vulcan.hebe.ce`](https://play.google.com/store/apps/details?id=pl.edu.vulcan.hebe.ce) |
| 2 | [**Fruit Ninja Classic**](PATCHES.md#fruit-ninja-classic-comhalfbrickfruitninja) | 1 | `2.4.6` | [`com.halfbrick.fruitninja`](https://play.google.com/store/apps/details?id=com.halfbrick.fruitninja) |
| 3 | [**Habit Tracker - Flame**](PATCHES.md#habit-tracker---flame-comaurastreaktracker) | 1 | `1.16.3` | [`com.aura.streaktracker`](https://play.google.com/store/apps/details?id=com.aura.streaktracker) |
| 4 | [**MobiOffice**](PATCHES.md#mobioffice-commobisystemsoffice) | 1 | `17.0.61953` | [`com.mobisystems.office`](https://play.google.com/store/apps/details?id=com.mobisystems.office) |
| 5 | [**Niagara Launcher**](PATCHES.md#niagara-launcher-bitpitlauncher) | 5 | `1.16.42` | [`bitpit.launcher`](https://play.google.com/store/apps/details?id=bitpit.launcher) |
| 6 | [**StepsApp**](PATCHES.md#stepsapp-comstepsappgmbhstepsapp) | 1 | `6.21.1` | [`com.stepsappgmbh.stepsapp`](https://play.google.com/store/apps/details?id=com.stepsappgmbh.stepsapp) |
<!-- PATCHES_END -->

## Install

Download the `.mpp` bundle from the releases page and import it in Morphe Manager through **Sources → + → Local**, or add this repository as a remote source. For automatic bundle updates and remote source setup, see [release setup](docs/releases.md).

For each app, select a lawfully acquired original of the listed version: an APK with all code, resources and native libraries, or a complete XAPK/APKM that Morphe can merge. Another distribution of the same version may contain different bytes, which the patches reject. If Manager cannot find the exact build, pick your original from storage.

| App | ABIs |
| --- | --- |
| Niagara Launcher, MobiOffice | ARM64, ARMv7, x86, x86_64 |
| Battery Guru, Flame, Fruit Ninja Classic, StepsApp | ARM64, ARMv7 |
| eduVULCAN | ARM64 |

Only ARM64 has been tested on a device. With **Optimize for device architecture**, Manager merges only the split of the device's preferred ABI, so the archive must include it. Do not strip ARM64 libraries from eduVULCAN.

Keep the same app signing key for later updates. Manager keeps its own key for apps patched on the phone.

## Build

Requirements: JDK **27**. The first build downloads dependencies. No Android SDK or original app archive is required.

```sh
./gradlew build
```

The Desktop/Manager bundle is written to `patches/build/libs/morphe-patches-<version>.mpp`. Run `./gradlew generatePatchesList` to build the bundle and generate the catalog from it.

## eduVULCAN saved login

**Load messages from the web portal** needs your eduVULCAN portal login, because the portal session expires overnight. The app asks for it when Messages first needs it.

- **Storage:** the login and the Messages cookies are stored per account in the app's private data, encrypted with a non-exportable Android Keystore key. There is no unencrypted fallback. This does not protect against a compromised or rooted device.
- **Use:** the password is sent only to `https://eduvulcan.pl`, when the session has expired. Automatic logins stop after a rejected password, after three unexplained failures, or when the portal asks for 2FA, consent or a password change.
- **Removal:** long-press the app icon, choose **Logowanie Wiadomości**, then **Usuń i wyłącz**. Logging out, removing the account or clearing the app's data also deletes it.

## Niagara touch delay setup

**Fix One UI touch delay** works without setup, but these two steps make it faster:

- **Accessibility service:** turn on Niagara under **Settings > Accessibility**. Touches then work almost at once after swiping home. This needs Android 11.
- **Animation permission:** with the service on, this lets apps open without waiting for One UI's closing animation. Niagara gets it from [Shizuku](https://shizuku.rikka.app) if that is running: allow the request, which appears once. Without Shizuku, grant it from a computer. Either way, once is enough. It survives updates but not an uninstall.

```sh
adb shell pm grant bitpit.launcher android.permission.WRITE_SECURE_SETTINGS
```

With the permission, the patch briefly sets the system-wide animator scale to 0 on a tap and then restores it. It also restarts the accessibility service if it shows as crashed, for example after an app update, and turns it on again if Android turned it off. If you turn it off yourself, it therefore comes back once. Turn it off again within 24 hours and it stays off.

## Niagara close-to-icon setup

**Close apps into their icon** needs One UI's swipe gestures and [Shizuku](https://shizuku.rikka.app); adb cannot replace it here. Start Shizuku, go to the home screen and allow the request, which appears once. To change the answer later, use the Shizuku app. Without Shizuku, for example after a reboot, One UI's normal animation plays.

- After rearranging the home screen, the first swipe home still uses the old positions.
- Apps with a live chip in the status bar no longer close into the chip.
- One UI keeps the positions until it restarts. Restart the phone if you stop using Niagara.

## Niagara weather

**Use Open-Meteo weather** sends the forecast location, rounded to about 1 km, to [Open-Meteo.com](https://open-meteo.com) (data under CC BY 4.0). The weather tile is a Pro feature, so select **Unlock premium** too. If Open-Meteo cannot be reached, Niagara uses its own server, which needs an account.

## Development

- [Repository layout, coding style and commits](AGENTS.md)
- [Release automation, signing and sources](docs/releases.md)
- Skills for coding agents: [add an app](.agents/skills/add-app/SKILL.md), [add a patch](.agents/skills/add-patch/SKILL.md), [bump an app](.agents/skills/bump-app/SKILL.md), [validate](.agents/skills/validate-patches/SKILL.md) and [debug](.agents/skills/debug-app/SKILL.md)
- How the patches work: [eduVULCAN](docs/eduvulcan-analysis.md), [Flame](docs/flame-analysis.md), [Fruit Ninja Classic](docs/fruitninja-analysis.md), [MobiOffice](docs/mobioffice-analysis.md), [Niagara Launcher](docs/niagara-analysis.md), [StepsApp](docs/stepsapp-analysis.md) and [Battery Guru](docs/batteryguru-analysis.md)

Keep app archives and signed outputs outside the repository. Private signing material belongs in ignored `.local/signing/`; preserve both the keystore and its password.

## License

Licensed under the [GNU General Public License v3.0](LICENSE). [NOTICE](NOTICE) retains the upstream Morphe project notice. I maintain these patches for my own use.
