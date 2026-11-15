# SAFE Intercom 2.0.0.6528 analysis and validation

Personal-use authorization: [LICENSE](LICENSE). The original and modified app files remain outside the repository. The patch is included in the normal bundle and generated catalog.

## Problem

SAFE Intercom (`pl.safe.intercom`, OEM Beward `ru.beward.intercom`) targets SDK 37 but does not declare `android.permission.ACCESS_LOCAL_NETWORK`. Android 17 silently drops connections from such apps to hosts on the local network. The app's direct requests to the intercom (`192.168.1.99:80`) time out on plain Wi-Fi, it falls back to the vendor cloud proxy and receives `401`, and it works only over a VPN because that traffic is not local-network traffic. Browsers, the ADB shell and Home Assistant are unaffected. The same signature was seen on the test device: `SYN_SENT` sockets that never completed, no permission entry in `dumpsys package`, and `appops` showing `Uid mode: ignore` for `ACCESS_LOCAL_NETWORK`. A manually patched copy (permission added, package renamed, `pm grant`) connected correctly on Wi-Fi.

## Analyzed input

- Package: `pl.safe.intercom`; manifest version `2.0.0.6528`, code `6528`; minimum SDK 29, target SDK 37.
- Split install pulled from the test device: `base.apk`, `split_config.arm64_v8a.apk`, `split_config.pl.apk`, `split_config.xxhdpi.apk`.
- `base.apk` SHA-256: `c369cf5c117f786d86d854974efce61cac2f0a58afcabf20b1454389857a1ef1`.
- `classes.dex` (the only DEX) SHA-256: `2ff2bda76f1dc9ac839d6eb465eb77c3133df1d3bf935cc0e49a61316cb18200`; checked by the patch.
- Original binary `AndroidManifest.xml` SHA-256: `3bb3128383862a20e6ae6999ef13c924effd770d52fed1e682bd28e1a8725b47`. Recorded only: the patch context exposes the decoded manifest, so the patch instead rejects a manifest that already declares the permission.
- Split APK parts: `split_config.arm64_v8a.apk` `30398afbb416d0880afc78b617bac962014316a3abe33afe8b5e823eb544568d`, `split_config.pl.apk` `d66e205d3585fd09a1205513d0248cf7eb53530322f00efef60ac6136e2a36f1`, `split_config.xxhdpi.apk` `39f03d23a1729c4005c8b30d9e3661e11e28f3b58a76a7a4865573dda86a26f7`.

## Edits

1. Manifest: one `<uses-permission android:name="android.permission.ACCESS_LOCAL_NETWORK"/>` appended after the last existing permission. The patch fails if it is already present.
2. Runtime helper `LocalNetworkPermission.request(Activity)` (injected from `extensions/safeintercom/runtime.rve`): does nothing below Android 17 (SDK 37), when the permission is already granted, or after the first request in a process; otherwise it calls `requestPermissions` with request code `0x4C4E` and ignores the result. All errors are swallowed.
3. Hook: `invoke-static {p0}, ...LocalNetworkPermission;->request(Landroid/app/Activity;)V` inserted as the first instruction of `ru.beward.intercom.app.AppActivity.onResume()V` (the launcher activity). The method must exist exactly once, bodied, and not already hooked. Nothing else in the DEX is edited.

The package name is unchanged, so the patched app replaces the stock install (the signature differs, so the stock app must be uninstalled first, which clears its data and the configured intercom).

## Validation

- `./gradlew test` passes with synthetic fixtures for the manifest edit, hook placement, rejection of missing, bodiless, wrong-signature and already-hooked targets, and build metadata.
- `SAFE_INTERCOM_TEST_ARCHIVE=/absolute/path/to/base.apk ./gradlew test --rerun-tasks` verifies the original `classes.dex` hash and the hook against the real `AppActivity`.
- Morphe Desktop 1.19.1 patched the real `base.apk` end to end (unsigned). Decoding the output showed the new `uses-permission`, `onResume` starting with the hook call followed by its original instructions, and the helper class in the DEX.
- Device validation (install of the signed output on an Android 17 device; permission dialog on first launch; connection to the intercom on plain Wi-Fi; no repeat prompt after Deny; no crash in the app's own permission callback) is still to be recorded.

## Limitations

- Only this exact build and ARM64 are accepted; new versions need fresh analysis.
- Push notifications and cloud features were not tested after re-signing.
- The prompt appears once per process when the app is opened; after "Don't allow" it returns on the next launch until the user allows it or Android stops showing it. The permission can also be granted in system settings or with `adb shell pm grant pl.safe.intercom android.permission.ACCESS_LOCAL_NETWORK`.
