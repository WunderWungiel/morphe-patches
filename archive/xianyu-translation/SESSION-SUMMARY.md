# Session summary: Xianyu English interface translation (2026-11-02)

Read this first when resuming. `README.md` describes the archive layout; `source/docs/xianyu-translation-analysis.md` has the
design and findings. This file is the handoff: what was decided, how to restart, and what to avoid.

## Goal and decisions

- Goal (owner): a Morphe patch that translates Xianyu's **interface** text to English (tabs, buttons, search, filters, dialogs,
  toasts, login). **Not** product titles, descriptions, seller names or chat. Every visible interface string if possible.
- Target: Xianyu 7.28.86.1, ARM64 only, same build as the existing search and sharing patches.
- The owner has **no Xianyu account and cannot make one**, so only guest screens can be checked on a device. Logged-in screens
  (settings, orders, chat, publish, profile) can only be translated from the static inventory.
- Chosen design: one shared English dictionary applied at three layers: (1) call-site rewriting of text-setting calls, (2) resource
  edits at patch time, (3) a native hook in `libflutter.so` for Flutter text (**not built**). Web/Weex/WebView was in scope but not reached.
- Native hook approach agreed in planning: a small C helper `.so` built with a pinned toolchain, hash-guarded, doing nothing on mismatch.
- Outcome of this session: the owner questioned whether it is worth continuing and asked to **archive everything and take it out of
  the build**. The recommended next step (time-boxed Flutter hook attempt) was **not started** and no decision was made to continue.

## State of the work

- Done and tested (54 tests when restored): dictionary format and matcher, Java call-site patch, resource patch, styled-text support.
- Tested on the owner's phone (Morphe Manager install, three rounds of feedback): works for Android-view screens; incomplete for the rest.
  Details and the not-translated list are in `README.md`.
- Unresolved: the login LICENSE line stays Chinese (cause unknown; needs on-device inspection of which call sets it).
- Last bundle: `bundle/morphe-patches-1.2.1-with-translation.mpp`, SHA-256 `14acf976339aaee4ef37e065d0ab6cf948a86e3df88b69ec5a8fa636dc397e31`.

## Resume checklist

1. `archive/xianyu-translation/restore.sh` (from a clean tree), then `./gradlew build --no-daemon`.
2. Test with the real original: `XIANYU_TEST_ARCHIVE=/home/wunderwungiel/Downloads/xianyu-7-28-86-1.xapk ./gradlew test --rerun-tasks`.
   `TextSinkIntegrationTest` prints `TEXT-SINKS ... rewritten=4930` as the sanity figure.
3. Patch with Desktop (about 6 s): `java -jar .cache/morphe/morphe-desktop.jar patch -p patches/build/libs/morphe-patches-1.2.1.mpp --exclusive -e "Translate interface to English" -e "Suppress search login popup" -e "Allow guest link sharing" --unsigned --validate -o OUT.apk -t SCRATCH -r RESULT.json ~/Downloads/<original>.apkm`.
   Use the `.apkm` (splits merged by Desktop). The patch name is not selected by default.
4. Owner installs through **Morphe Manager** (a differently signed APK would need an uninstall). Give the bundle path and SHA-256.
5. Then continue with the open-work list in `README.md`.

## Technical lessons (not obvious from the code)

- Run Gradle from the **repository root**; from `patches/` there is no wrapper. Put new Kotlin tests under `patches/src/test/kotlin/...`.
- The runtime Java (`patches/src/xianyuRuntime/java`) compiles separately to `extensions/xianyu/runtime.rve`. The patch jar also needs
  `TranslationTable*.class` (copied in by the Gradle changes in `build-changes.patch`) because patch-time code reuses the matcher.
- Do not call `UiTranslator` from classes it rewrites: `TextSinkEdits` skips the `...xianyu/runtime/` package for that reason.
- Mutable-instruction equality: compare `MutableMethodImplementation` instruction lists to snapshots taken the same way, not to immutable fixtures.
- Resource strings often have **leading/trailing spaces** (`" 请输入手机号码"`); the matcher now ignores them. `listDecodableFiles` takes globs
  without braces (`res/layout*/*.xml`, one call per directory family).
- Flutter accessibility labels contain U+200B between characters; Java `TextView` text does not.
- Many on-screen texts are **images** (Sell button, welcome banner, category icons, `省钱神券`) or server-sent strings absent from the
  APK. They cannot be fixed by a text dictionary.
- `libflutter.so` `.text` has file offset `0x31c340` but virtual address `0x320340`; scanning at the wrong offset finds nothing.
- Dart pool strings are fragments composed at run time (`人在玩`, `发现你近期常搜“`); Flutter templates need `{n}` placeholders.
- Some English wording is too long for fixed-width slots (seen: `Recycling`, `Best match`, `Following`, `For you`, `Xianyu Authentication`).
  Prefer short labels for tabs and chips; `en.tsv` already uses `Recycle`, `Best`, `Market`, `Drops`.

## Rules for working on the owner's phone

- Ask before touching the phone; the owner uses it for other things. If the foreground app is not Xianyu, stop and ask. A read-only
  `uiautomator dump` is fine, but discard captures of anything unrelated.
- Stay a guest; never log in, submit, buy or send. Never grant permissions. **Incident:** a blind tap on 拍照搜索 granted camera once; it was
  revoked with `adb shell pm revoke com.taobao.idlefish android.permission.CAMERA`. Check the screen before each tap and use the BACK
  loop `until focus is MainActivity` rather than assuming where you are.
- Wireless ADB drops. Rediscover with `adb mdns services`, `adb connect <ip>:5555`, then `export ANDROID_SERIAL=<ip>:5555` because the same
  phone can appear twice.
- The 同城 tab opens a stuck location-explainer overlay (`PermissionActivity`) that blocks `uiautomator`; screenshot only.
- `findings/tools/snap.sh NAME` dumps and screenshots, printing every Chinese string with its class and bounds.

## Owner preferences observed

- Wants visible results and honest status; asked for plain assessments ("is it even worth continuing?"). Gave frank feedback after each device test.
- Provides product-specific text as out of scope ("many of them are product-specific so skip them").
- Offered to supply full server-driven lists (channels, categories) when needed; the easier route is a crawl while the phone is free.
- Do not commit unless asked. The archive is uncommitted; `*.mpp` is gitignored.

## Files outside the archive

- `.work/xianyu/translation/`: crawl screenshots, decoded resources (`apktool-base`, `apktool-patched`), the other working files. Ignored by git.
- `.work/xianyu/dart-analysis/`: Blutter output used for the Flutter findings (from earlier sessions).
- `docs/xianyu-analysis.md` and the other `docs/xianyu-*.md` are earlier records for the search, sharing and signing patches and are unchanged.
