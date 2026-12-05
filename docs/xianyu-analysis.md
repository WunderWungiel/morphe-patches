# Xianyu analysis

## Current build — 7.29.42.2 (532)

The bundle registers Xianyu 7.29.42.2 (532) for ARM64 and retires 7.29.20 (531). The supplied `闲鱼_7.29.42.2_APKPure.xapk` has SHA-256 `76e469017f0efd3019058fd46cddc7b0b20515f951b807375163f1df127de251`. The base manifest identifies `com.taobao.idlefish`, minimum SDK 21 and target SDK 35. The base APK contains twelve DEX files, and `config.arm64_v8a.apk` contains the native libraries. The XAPK also includes the `config.xhdpi` and `config.zh` splits. Dart remains at 2.19.6 with snapshot `adb4292f3ec25074ca70abcd2d5c7251`.

| Edit | Verified 7.29.42.2 target |
| --- | --- |
| Scoped signing compatibility | `classes2.dex` contains the 16-register initializer with context in `v12`. All four input APK signatures verify with the expected publisher certificate. Both security images match the existing hashes. |
| Local item sharing | `classes10.dex` contains the nine-register route. The hook runs before the first `Uri.parse`, after the original route and null checks. It takes context, route and request in `v6` through `v8` and uses scratch registers `v4` and `v1`. Both fallback URLs remain present. |
| Screenshots | Scanning all twelve DEX files found the same eleven `Window.addFlags(FLAG_SECURE)` sites in `classes.dex`, `classes2.dex`, `classes3.dex` and `classes8.dex`. The two password plugin methods now use 12 and 13 registers. The detector callback is in `classes9.dex`. |
| Search popup | The caller loads the `SearchLoginPlugin` closure from `pp+0xbdfb8` at `0xd60654`. The closure at executable file offset `0xd60694` passes `url` and `from` to `tryExtraOpenLogin` on `idlefish/login_plugin` without awaiting the result, then returns Dart null. The exact 64-byte prologue occurs once, and the edit changes just its first eight bytes. |

The original `libapp.so` SHA-256 is `2de15d9af849ab250bffcba022e987577349dfd946690b4ffd77e5ec67e7eb25`. The patched SHA-256 is `59bacc7edcc6864a62dacbd142e0db63700eaf9df682285d562cb4610af5d6ba`. Exact DEX hashes are enforced in `XianyuBuild.kt`, `SigningCompatibilityPatch.kt` and `ScreenshotEdits.kt`.

`./gradlew build generatePatchesList --offline --no-daemon` passed with `XIANYU_TEST_ARCHIVE` set to the supplied XAPK. The run passed 33 tests and skipped four unrelated external-archive tests. Morphe Desktop 1.19.1 merged the XAPK and applied all three patches with `--validate`. It skipped each as incompatible on 7.29.20. Android `apksig` verified the rebuilt APK after signing with a temporary validation key. The signed APK retained the expected manifest version and patched native hash. ADB listed no devices, so startup, home and guest search, item sharing and screenshots remain unverified on-device for 7.29.42.2.

## Previous build — 7.29.20 (531)

The 7.29.20 profile retired 7.29.10 (530). The supplied standalone APK, `xianyu-7-29-20.apk`, has SHA-256 `35442745f0c7456e189ba60db8bc6d92b4831ad55e328915f8ac3cb1ee35f23e`. Its manifest identifies `com.taobao.idlefish`, minimum SDK 21 and target SDK 33. It contains twelve DEX files. The Dart runtime is 2.19.6 with snapshot `adb4292f3ec25074ca70abcd2d5c7251`.

| Edit | Verified 7.29.20 target |
| --- | --- |
| Scoped signing compatibility | `classes5.dex` contains the 16-register initializer with context in `v12`. The publisher certificate and two security images match the previous input. |
| Local item sharing | `classes2.dex` contains the 10-register route. The hook runs before the first `Uri.parse`, with inputs in `v7` through `v9` and scratch registers `v4` and `v1`. Both original fallback URLs are present. |
| Screenshots | Scanning all twelve DEX files found the same eleven `Window.addFlags(FLAG_SECURE)` sites with the expected method descriptors and register counts. The detector callback remains in `classes12.dex`. |
| Search popup | The `SearchLoginPlugin` closure is at executable file offset `0xe3add0`. Its caller loads the closure from `pp+0xbbb50` at `0xe3ad90`. The closure still passes `url` and `from` to `tryExtraOpenLogin` on `idlefish/login_plugin` without awaiting the result, then returns Dart null. The exact 64-byte prologue occurs once, and the edit changes only the first eight bytes. |

The profile enforced exact DEX hashes. The original `libapp.so` SHA-256 is `dce8a4c494fb639317832620cee7a3950bb60becefccd94781b6ea119f2a70a7`. The patched SHA-256 is `4bc99352059dd3fc6ab9a5de4954e4f19e09c48d3926f65842ead6adbaae3add`.

`XIANYU_TEST_ARCHIVE=…/xianyu-7-29-20.apk ./gradlew build generatePatchesList --offline --no-daemon` passed with 33 tests passed and four unrelated external-archive tests skipped. Morphe Desktop 1.19.1 with `--validate` applied all three patches to 7.29.20 and skipped all three as incompatible on 7.29.10. Android `apksig` verified the original APK and the rebuilt APK after separate signing with a temporary validation key. The rebuilt APK retained the manifest version and contained the expected native hash. ADB found no attached device, so startup, home and guest search, item sharing and screenshots still need on-device verification for 7.29.20.

## Previous build — 7.29.10 (530)

The 7.29.10 profile had replaced 7.28.86.1 (529). Its input was a single universal APK, `xianyu-7-29-10.apk`, SHA-256 `0cffbc8c3dea86da7d3ffeff7dcdc86d8f3085b023e02938ad54123674b62819`, package `com.taobao.idlefish`, version `7.29.10`, code `530`, ARM64 libraries, twelve DEX files. Dart is unchanged (2.19.6, snapshot hash `adb4292f3ec25074ca70abcd2d5c7251`). The two SDK security images keep their hashes, so the identity archive is unchanged.

| Edit | 7.28.86.1 location | 7.29.10 location / change |
| --- | --- | --- |
| Signing initializer `initialize/b.b(Context,String,boolean,boolean)` | `classes2.dex` | `classes5.dex` (`3fd86b22…384d`); same 16-register body |
| Sharing route `NavInterrupterFunShare.checkInterrupt` | `classes9.dex` | `classes2.dex`; now 10 registers, so context/route/request are `v7`/`v8`/`v9`. `v0` still holds the release/prerelease selector, so the hook uses `v4`/`v1` (first assigned later) instead of `v0`/`v1` |
| Screenshot detector `ScreenshotCaptureInit$1` | `classes9.dex` | `classes12.dex` |
| `FLAG_SECURE` sites | 11 sites | the same 11 sites (verified by scanning every `addFlags(0x2000)`); `PasswordPluginWithoutUI`/`PasswordUnifiedPluginNew.bindModule` now 11 registers each, and `H5PayActivity.onCreate` became `H5PayActivity.a()` (3 registers) |
| Search callback (native) | `0xd6a428` | `0xd3eb04`; identical 64-byte prologue except the imm26 of the allocation-stub `bl`, which the signature now masks |

Native: original `libapp.so` SHA-256 `2f63675d6793c2397df4a4687167c169bce674642036b5f6d5f8227999952369`, search-patched `2dcdb6d1ebc39c38882683e4aacb83f9012126679e2808ddbfa9ddbd0dbe65ee`. The Blutter pool shows the closure at `0xd3eb04` referenced from pool entry `pp+0xbb080`, building `url`/`from`, calling `idlefish/login_plugin` `tryExtraOpenLogin` without awaiting it, and returning null, exactly as before. The signature is unique in the new library (and still unique, at the old offset, in the old one).

Exact original DEX SHA-256 values enforced (also in `XianyuBuild.kt`, `SigningCompatibilityPatch.kt` and `ScreenshotEdits.kt`):

| File | SHA-256 | Used by |
| --- | --- | --- |
| `classes.dex` | `e658d9c2db58050626cff8db8bc699f9a994fc60a5eebb74334fe779f7d09a2d` | screenshots |
| `classes2.dex` | `407af13c9b5569623f2fb640e1c1b3125c9533e34cc0877e8ffe8d043c07fd5a` | sharing |
| `classes5.dex` | `3fd86b22cd48625e789c628719691812622aa990926cfb70c478908a2024384d` | signing, screenshots |
| `classes6.dex` | `267be16ab2faf4d8a1daa87a77d186722b717f9926e16ee0a96f28fa00ba6600` | screenshots |
| `classes7.dex` | `49c44772b435daeb850b47851c14d482806a8e35d5f3af48ba9e2d6d4571f78a` | screenshots |
| `classes11.dex` | `f9f44fef8119b66f1cf0a814feada151e1f2557e1ae77832f3c342e9e55a76fd` | screenshots |
| `classes12.dex` | `3dac1697ace9feeb70373a3323453d13df7d473f9421f8a005402948a35bbf62` | screenshots |

Validation: `XIANYU_TEST_ARCHIVE=…/xianyu-7-29-10.apk ./gradlew build generatePatchesList` passed, including the external-archive integration. Morphe Desktop 1.19.1 with `--validate` applied all three patches to the new APK (0 failures); the output `libapp.so` hash equals the expected value. **No device validation of 7.29.10 yet**: signing (SecurityGuard AppKey), home/search, native sharing and screenshots must still be checked on a device after re-signing. Earlier device results below describe 7.28.86.1 only.


## Local item sharing replacement (2026-11-02)

The original two login-gate edits did not fix sharing: the user reproduced further login prompts and a sharing-failed dialog. The current patch instead intercepts the guarded `FunShare` route before navigation, passes its extras to the app-side `LocalItemShare` helper, and opens Android's native text share chooser for recognized item data. It constructs a canonical Goofish item URL locally without calling the app's share-link service. Unknown share types continue through the original route; original share page constants and the fallback activity are unchanged. Exact original input guards remain.

On the Samsung test device, two real products opened the native sheet with distinct correct-looking item links, and the native Copy Link action returned to detail without login or an error. Clipboard contents were not independently read back. Original-APKM integration, the Gradle build/catalog generation, Desktop processing with validation, and signature verification passed. A fresh Manager-generated replacement and other share entry points still need testing. The [historical handoff](xianyu-session-handoff.md) records the artifacts and diagnostic sequence from that session; it does not establish the current device state.


## Current implementation and source layout

The normal release bundle and generated catalog include three non-experimental patches selected by default. Only the exact analyzed ARM64 build is registered. Earlier device checks for home loading, guest search and native item sharing are recorded below.

Patch sources live in `patches/src/main/kotlin/io/github/wunderwungiel/patches/xianyu/`; injected helpers live in `patches/src/xianyuRuntime/java/io/github/wunderwungiel/patches/xianyu/runtime/`. Native validation is shared through `io.github.wunderwungiel.patches.shared.native`. The namespace refactor changes helper class descriptors, not target app identities, native signatures or expected native hashes.

## Historical investigation

The sections below retain earlier findings and validation runs. Superseded sharing implementations, pending checks, commands using old package names and local artifact paths describe their recorded stage. The [original plan](xianyu-plan.md) and [session handoff](xianyu-session-handoff.md) are historical supporting records.

## Input identity

The binary base manifest confirms `com.taobao.idlefish`, version `7.28.86.1`, version code `529`, minimum SDK `21`, target SDK `35`, and `extractNativeLibs=true`. The ARM64 split manifest confirms split `config.arm64_v8a` and code `529`. Original archive and component hashes are recorded in the plan.

ARM64 `libflutter.so` identifies Dart `2.19.6`. The snapshot header has hash `adb4292f3ec25074ca70abcd2d5c7251`, compressed pointers, and no null safety. Use that runtime's object layouts; conventions from newer Dart libraries are not evidence for this input.

Local tools and extracted originals are in ignored `.work/xianyu/`. JADX `1.5.6` was downloaded from its official release and checked against the release's SHA-256 `545ea2be9c242511bc145755cf4bda2485ade42966e096f8b4d3da2a230e8974`. Its full-base decompilation reported 217 errors. Decompiled control flow must be checked against DEX instructions before selecting edits.

## Mtop error producer

In `classes11.dex`, `mtopsdk.framework.filter.before.ProtocolParamBuilderBeforeFilter.doBefore(MtopContext)`:

1. Calls `InnerProtocolParamBuilderImpl.buildParams`.
2. A null map produces `ANDROID_SYS_INIT_MTOP_ISIGN_ERROR` and a different message about initialization.
3. A non-null map with a null `sign` entry produces `ANDROID_SYS_GENERATE_MTOP_SIGN_ERROR`, optionally followed by the map's `SG_ERROR_CODE` in parentheses, and `生成Mtop签名sign失败`.
4. This failure sets `mtopContext.mtopResponse`, invokes the exception callback, and returns `STOP`; the normal path sets `protocolParams` and returns `CONTINUE`.

Thus the reported text corresponds to a local missing request signature, before the normal transport path. It is not evidence of a remote login rejection. Subsequent device controls reproduce it in no-op rebuilds and in original-layout splits signed with a personal key. A diagnostic probe at the AppKey lookup records SecurityGuard error 202, which Alibaba [documents](https://help.aliyun.com/zh/linkvisual/api-channel-sdk) as a security-image/APK-signature mismatch. A scoped legacy certificate wrapper was exercised but did not resolve the failure; see the handoff for the latest experiments.

`InnerProtocolParamBuilderImpl` has multiple signing paths, including `ISign.getUnifiedSign`. In that path it reads `x-sign` from the returned map and copies it into `sign`; missing/blank output leaves the request without a usable signature. `InnerSignImpl` contains diagnostic paths for missing app key, missing unified signer, empty sign data, no output, and `SecException` codes. `SecurityGuardInitConfig.initSecurity(Application)` calls the security SDK initializer using the application context.

Useful local log tags include `mtopsdk.ProtocolParamBuilderBeforeFilter`, `mtopsdk.InnerProtocolParamBuilderImpl`, and `mtopsdk.InnerSignImpl`. Preserve the first underlying exception and numeric code when present. Logs can contain session/device/request identifiers; retain raw captures only locally.

Do not replace `STOP` with `CONTINUE`, inject a dummy signature, or hide this message as a supposed fix. Those changes would not establish valid request signing.

### Scoped signing compatibility (2026-11-02)

The certificate-only Context/PackageManager wrapper was exercised but failed. Giving only SecurityGuard an APK path pointing at the untouched original restored AppKey generation and real guest search results. Further controls reduced the required archive to three entries: the public `META-INF/BNDLTOOL.RSA` signer container and original `res/drawable/yw_1222.jpg` / `yw_acs.jpg` security images. No original DEX, native libraries, manifest, resource table, or private key is included. Without the images the SDK reports 203; without the signer container initialization fails. These results establish native APK-file reads in addition to Java package-manager lookups.

`SigningCompatibilityPatch.kt` is a shared hidden bytecode dependency of both visible patches. Its resource dependency validates the original `classes2.dex` SHA-256 and each image hash, then constructs the identity archive from those images and public signing metadata. It uses Morphe's resource patch API to read just those image files; its raw-only API does not expose `res/` entries in this mode. No images or original APK are stored in the patch bundle. Java helper sources under `patches/src/xianyuRuntime/java/` compile separately to an embedded extension (`extensions/xianyu/runtime.rve`).

The exact SecurityGuard initializer `initialize/b.b(Context,String,boolean,boolean):int` receives `SdkContext.wrap(Context)` in v12 before its original first instruction. Original initialization, real login state, request signing algorithms, lifecycle callbacks, explicit login, and error handling remain. The wrapper exposes a private immutable identity file and a delegating PackageManager scoped to this SDK context; it does not replace the process's normal PackageManager. Own-package legacy signature queries return a cloned PackageInfo, never a modified shared cache entry. Runtime initialization fails back to the real context with a diagnostic if preparing the file fails.

All three Desktop selections (search, sharing, combined) process successfully. Across 58,137 original classes2 methods only the initializer changes; across 56,458 classes9 methods only the two original sharing methods change. Other original DEX files and `resources.arsc` match the no-op output. Resource processing reserializes the binary manifest, but its decoded XML matches the no-op manifest exactly. The combined native edit remains the same eight bytes. Apply selected features together to a fresh original; the new integrity guard rejects previously processed classes2 outputs.

Device testing of the integrated combined Desktop output confirms home products, guest search results, and opening a real product. One Share attempt led to `FishUserLoginActivity`; a later product showed a share panel with Copy Link under the independent RSA4096 key. The screen changed between captures, so the user was asked to leave the phone idle for a reliable check. These observations do not yet establish repeatable guest link copying or locate any remaining gate. Do not label sharing fixed.

## Java search gate

`classes9.dex` contains `com.taobao.idlefish.router.interrupter.pre.SearchResultInterrupter.checkInterrupt(Context, String, IRouteRequest)`.

Its relevant instruction offsets, in 16-bit code units relative to the method body:

| Offset | Meaning |
| --- | --- |
| `0x228` | Loads `SearchTabs.SEARCH_TAB_AI_SEEK`. |
| `0x232` | Compares that enum's name with the route's tab parameter. |
| `0x237` | `if-eqz` skips the login block to `0x25e` when the names differ. |
| `0x245` | Invokes `LoginInfo.isLogin()`. |
| `0x249` | `if-nez` skips the login block to `0x25e` for a logged-in user. |
| `0x25a` | Invokes `LoginOperation.login(LoginCallBack)`. |
| `0x25d` | Returns true to interrupt navigation. |
| `0x25e` | Continues route processing. |

This particular gate applies to the **AI-search tab**, not every search route. JADX reconstructs a negated condition in one duplicated branch; the actual DEX conditional above determines the scope. A patch at this site alone cannot be described as suppressing every search popup.

`search_implement.tool.LoginUtil.loginIfNot(Runnable)` also starts `loginUntilDone` and invokes its continuation after success. Its callers include tab navigation and user-selected search controls. Patching the shared utility or globally forcing `isLogin` would change unrelated behavior.

The separate Java AI-search gate remains unchanged. The implemented popup suppression targets the dedicated Dart callback described below.

## Dart search callback

Blutter source revision `4a60ac648bf448c5a7596437243bcd0b9376fdf0` was built locally against Dart `2.19.6` using the input's snapshot hash and flags. Its initial ELF file mapping crashed in `dart::BSS::Initialize`: this library's writable load segment has a virtual address `0x10000` above its file offset. The local analyzer was adapted to map load segments at their virtual addresses and allocate zero-initialized BSS. Only the analysis tool was changed; original inputs were retained unchanged. The executable segment has identical file offsets and virtual addresses.

The analyzer recovered the object pool and surviving closure metadata, but many code sizes are unavailable (`-1`) in this stripped snapshot. Native instructions were therefore disassembled directly with Capstone and cross-checked using pool entries, actual branch instructions, and the matching SDK layouts. Do not treat the generated function listings as complete decompilation.

`package:idle_search/src/page/login.dart` identifies a `SearchLoginPlugin` closure at `0xd6a428`. Its sole pool entry at `pp+0xba4a0` is loaded by the scheduling code at `0xd6a3e8`. The caller selects `search_suggest` or `search_active`, and the wrapper schedules the closure via a delayed Future. The closure builds `url`/`from` arguments, loads channel `idlefish/login_plugin` (`pp+0xba4a8`), and invokes `tryExtraOpenLogin` (`pp+0xba4b0`). It does not await the method result and ends by returning Dart null.

The Java receiver is `com.idlefish.flutterbridge.login.LoginMethodPlugin` in `classes6.dex`: it maps that exact channel method to `PLogin.extraOpenLogin(url, from)`. This is separate from the explicit `FlutterLoginPlugin.login/loginUntilDone` methods.

The experimental search patch replaces the callback's first eight bytes at file/virtual offset `0xd6a428`:

```text
fd79bfa9 fd030faa  ->  e00316aa c0035fd6
frame prologue        mov x0, x22; ret
```

In this function's calling convention, `x22` holds Dart null; its original epilogue uses the same return value. The replacement returns before creating a frame, preserving the caller's stack and avoiding a fabricated authentication-success result. A unique 64-byte signature plus exact original/output SHA-256 checks guard the edit. It changes eight bytes only; signing, session setup, request generation, explicit login, and other search behavior are outside the edit.

Expected search-only ARM64 native SHA-256: `b47b6f8024f81d4e9b4c0ebdacd1a91ddccc6b676df545e2fc86b82f6459a592`.

## Java sharing routes

Two concrete gates are present in `classes9.dex`:

- `router.interrupter.pre.NavInterrupterFunShare.checkInterrupt(Context, String, IRouteRequest)` handles `fleamarket://FunShare?`, transfers `shareInfo`, and opens the newer share web page. Both release and prerelease page URL constants contain `needLogin=true`. Incoming route query parameters are subsequently merged into the page URL, so changing a default alone needs verification against callers and overrides.
- `preinstall.glue.weex.activity.FunShareActivity.onCreate(Bundle)` calls its superclass and performs orientation/background setup, then checks `LoginInfo.isLogin()`. For a guest it calls `LoginOperation.login(null)` and finishes the activity. Preserve setup and the usable activity if editing this fallback path; simply dropping the login invocation leaves `finish()` behind.

The experimental sharing patch changes only those two route constants to `needLogin=false`, and changes the fallback activity's conditional branch to an unconditional branch to the existing return. It preserves superclass initialization, background setup, real account state, and the existing callback/network implementations. Both URL matches and the fallback control flow must validate before either method is edited. The validation dependency checks the exact original `classes9.dex` hash and the ARM64 native hash, allowing the original or the registered search-only native output so either selection order is valid.

An older product bridge, `com.idlefish.flutterbridge.ItemDetailShare` in `classes6.dex`, exposes `shareItem`, builds the product menu, and reports share/cancel callbacks. No direct login invocation was found in its handler. `ShareAction.convertDetailShareInfo` creates a local `fleamarket://item?id=<id>` reference; this is evidence for the app's internal product reference, not yet a validated external share URL.

`ShareInfoFilter.preRequest` calls `mtop.taobao.idle.share.data` to obtain the share link and metadata. Its request annotation does not enable `needLogin` (the annotation default is false), but that alone does not prove the backend accepts guest requests. Its success and failure callbacks must remain functional. The newer share web page and its live behavior remain to be examined.

`FlutterLoginPlugin` in `classes9.dex` is shared across Flutter features. It exposes real user info and login/logout methods; callback results distinguish success, failure, cancellation, and logout. Returning fake success or changing its `isLogin` field globally would affect unrelated callers and is not a narrow feature patch.

## No-op packaging control

`XIANYU_TEST_APKM=/path/to/original.apkm ./gradlew build generatePatchesList --no-daemon` passed with JDK 27. The five Xianyu tests cover optional experimental compatibility, native return/preservation/rejection, sharing control-flow and setup preservation, missing/ambiguous/modified target rejection before mutation, and integration against the authorized original.

Morphe Desktop `1.19.1` processed the complete original APKM with the existing bundle, `--exclusive`, and no enabled patches. The result report confirms zero applied/failed patches and successful processing. The merger included all seven APK modules. Comparing uncompressed entry content against the original confirms all 11 DEX files and all 156 ARM64 native libraries are identical. Resources and the merged manifest are necessarily rebuilt; this check does not assert full-archive identity.

The resulting aligned APK was signed using the existing personal keystore without changing the key or exposing its password. Signature verification passed. Local files:

| Output | SHA-256 |
| --- | --- |
| `.work/xianyu/noop-unsigned.apk` | `0a5da04ad18572f3d286033c931c13ae1bb55a23cc2276ae020a31283addf6f9` |
| `.work/xianyu/noop-signed.apk` | `71bbf1ec6dcc3e58b62575eca9746199fee3942d203e8c69a6de7dd0aa925457` |

Signing certificate SHA-256: `bc82fb0bbbb0e931e5d38891f7d4f147b331b4c9dc577cc5b906a9a74648e289`.

The signed no-op output is a **diagnostic control, not a guest-sharing/search patch**. It has not been installed or run. No Android device was connected during analysis. Do not uninstall or clear an existing app to test it without authorization; differently signed installations cannot simply update the original. Use an appropriate separate test device/profile or an explicitly authorized reset.

## Experimental patch packaging results

Morphe Desktop successfully applied search-only, sharing-only, and combined selections using its default `STRIP_FAST` bytecode mode and `--validate`. The sharing dependency verified the original DEX/native inputs. Two modified classes were emitted into `classes12.dex` and stripped from `classes9.dex`; all 56,458 original methods from that DEX remain present exactly once. Comparing instruction operands, references, register counts, branch offsets, and exception handlers identifies exactly two changed method bodies: the intended share interceptor overload and share activity `onCreate`.

Relative to the no-op control, uncompressed APK entry comparisons show:

| Selection | Changed existing entries | Added file |
| --- | --- | --- |
| Search | ARM64 `libapp.so` only | None |
| Sharing | `classes9.dex` only | `classes12.dex` |
| Combined | `classes9.dex` and ARM64 `libapp.so` | `classes12.dex` |

All other existing entries, including all other native libraries and DEX files, match the no-op control. Applying sharing to the search-only output, and search to the sharing-only output, also succeeded. Both orders produced identical DEX/native entry content to the combined selection.

The three experimental APK outputs were aligned and signed using the same existing personal key as the no-op control; signature verification passed for each. They are local device-test artifacts, not evidence of working guest requests:

| Local signed output | SHA-256 |
| --- | --- |
| `.work/xianyu/search-signed.apk` | `471d3eb2dcc0579f589481c7515ec562465e8c50e233676821bf6b4433346e5b` |
| `.work/xianyu/share-signed.apk` | `118d8d3d28e2d3fe51c4e168bc7c8f5d448e156b20cbd38a4fc9cbaffcca59b0` |
| `.work/xianyu/combined-signed.apk` | `1e5c02fdd935794712866f8b7a844fe635258543873153caae8cc8319f850f69` |

The normal `.mpp` includes both JVM patch classes and Android `classes.dex`, and the generated catalog contains both Xianyu patches. No separate Xianyu build or release exclusion is used. The exact CI command `./gradlew build --no-daemon` also passed without external fixture variables; all external-archive tests skipped as intended.

## Outstanding validation

Determine whether the untouched publisher-signed split installation works, whether the signed no-op control reproduces the Mtop failure, and the underlying signing error code. Test search-only, share-only, and combined outputs on-device against the same baseline, including the live share web page's behavior. Until these checks pass, keep Xianyu experimental and do not describe the signing issue as fixed or guest backend access as established.

## Reported splash-screen hang

The owner subsequently reported that the tested app remains on the splash screen. The exact patch selection, installation/signing path, Android version, original/no-op startup behavior, and runtime logs have not yet been established. No Android device was connected when investigating this report. Packaging and signature checks above do not establish successful startup.

Decoded original/combined manifest comparison found the expected removal of split requirements and store split/stamp metadata; the application and launcher activity names remain intact. The icon references decode to the same resource identity after density-split merging. This does not establish runtime resource correctness or exclude a packaging/signing issue.

The app includes `LocalSoInit`, `SoLoaderManager`, and `CustomFlutterJNI` loading paths. The custom JNI wrapper catches exceptions from Flutter initialization and native attachment, so startup logs must include native-loader/Flutter exceptions as well as `AndroidRuntime`. Its activation depends on runtime/build configuration; the presence of this wrapper alone does not identify the cause of the reported hang.

Next evidence: capture the failing installation's startup logs and package/device details, identify the installed artifact and patch selection, then compare the untouched original and a no-op control in a suitable test installation. Diagnose the first startup failure before introducing a speculative loader, integrity, or authentication edit.

### Device evidence

The owner confirmed both patches were selected and the untouched original starts normally. Wireless ADB connected to an ARM64 Samsung SM-S931B running Android 17. The installed APK was copied to ignored local scratch space; its modified DEX files and ARM64 `libapp.so` match the combined test output exactly. Its signing certificate differs from the desktop test key. APK signature verification succeeds for the installed APK on API 24+; its lack of v1/JAR signing differs from the original and desktop control but has not been established as the cause.

Android recorded repeated input-dispatch ANRs for `InitActivity`, including a focus event unhandled for 10 seconds. The system ANR trace identifies the main thread executing native SecurityGuard initialization:

```text
libsgmainso-6.7.260202.so + 0x1651e4
libsgmainso-6.7.260202.so + 0x16381c
libsgmainso-6.7.260202.so + 0x0c18c0
JNICLibrary.doCommandNative
SecurityGuardMainPlugin.onPluginLoaded
SecurityGuardInitConfig.initSecurity
BlinkNewEngine / FishNewBlink.prepare
InitActivity.enterAppAfterPrivacyAgree
```

The main thread accumulated approximately 10 seconds of CPU time during the focus timeout. Other login and Mtop threads wait for SecurityGuard's initialization locks. This establishes the blocking location before the feature actions run, not the underlying trigger. No SecurityGuard initialization has been skipped or altered as a supposed fix.

Direct thread dumps and profiling were rejected by Android because the installed release is neither debuggable nor shell-profileable. A system bug report supplied the ANR traces; only the relevant app trace was extracted for analysis. Raw device reports remain in ignored `.work/xianyu/` and must not be committed.

Prepared diagnostic controls include the merged no-op APK, search-only/share-only/combined APKs, and an independently re-signed seven-APK split installation retaining the original layout. All use the same existing desktop test key. Installing them over the current Manager-signed APK requires either Manager's signing key or explicit authorization to uninstall/reinstall Xianyu, which removes its local data. That choice is pending; no uninstall or data reset has been performed. The merged and split controls will distinguish packaging/layout changes from re-signing and feature changes before choosing a compatibility fix.

## Alternate archive integration validation (2026-11-02)

The owner supplied `~/Downloads/xianyu-7-28-86-1.xapk`, SHA-256 `a6241363bb03efee4e9262fba7360ec62eb110b91532581a4ccb09f67473d7ef`. Running `XIANYU_TEST_ARCHIVE=/home/wunderwungiel/Downloads/xianyu-7-28-86-1.xapk ./gradlew test --tests io.github.wunderwungiel.patches.xianyu.XianyuPatchTest --no-daemon` passed all seven Xianyu tests, including the external-original integration check.

The XAPK contains the expected initialization DEX, sharing DEX, SDK security images and ARM64 `libapp.so`; all existing input hashes, edit checks and native output hash checks pass unchanged. The fixture loader locates entries inside APK modules without requiring the original APKM's split filenames. This validates the required patch inputs from this XAPK; it does not constitute a full Morphe merge/patch/sign run or device validation of this archive.

## Screenshots (2026-11-02)

Xianyu blocks capture with `Window.addFlags(0x2000)` (`FLAG_SECURE`) in 11 methods: `BaseFragment.onCreate`, `TbAuthWebViewActivity.onCreate`, `ActivityHelper.handleStartParams` (classes), `AppUtil.setFlagSecure` (classes2), the two `AbsPayPwdActivity.forbidCapture`, `H5PayActivity.onCreate`, and both `bindModule` password plugins (classes3), and `MeetBusinessActivity` / `LocalQrCodeActivity.onCreate` (classes8). Each has `const/16 vX, 0x2000` directly before the invoke. `ScreenshotEdits` verifies method signature, register count and that adjacency, then replaces the invoke with `nop`; the constant and all registers remain. No other `addFlags` or `setFlags(…, 0x2000)` call was found in the decompiled base. `clearFlags` calls and the mini-app `WindowUtils.setFlags(0, 0x2000)` are left alone.

Detection: `ScreenshotCaptureInit$1.onScreenshotCreated` (classes9) queues `ScreenShotUpload.uploadScreenshotInfo`, `FeedbackWatermark.reportWatermarkInfo` and the delayed feedback popup. A `return-void` is inserted at index 0, after verifying it starts with `new-instance ScreenshotCaptureInit$1$1`. Mini-app `H5ScreenShotObserver` JS events and dynamically loaded code are not changed.

All edits are validated before the first mutation. Input DEX hashes: classes `e0738fb3…2c1f`, classes2 `2d1ba493…51eb`, classes3 `902f3a9f…2a6b`, classes8 `a0e24923…8f49`, classes9 `30a50917…f297`. Automated tests and the external-APKM integration pass. Device validation has **not** been done: confirm a capture on the login page and a rental QR page, and that no popup appears.
