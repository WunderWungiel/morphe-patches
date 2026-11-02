# Historical Xianyu session handoff — 2026-11-01–02

**Historical record.** This file preserves the investigation sequence, including superseded implementations, old package paths, session-specific authorizations, installed artifacts and uncommitted-work snapshots. Those statements describe the recorded session; they are not current workspace or device instructions. Use [the current analysis and validation record](xianyu-analysis.md) and [README](../README.md#xianyu) for maintained behavior and remaining validation. Check the actual working tree and device before continuing work.

## Local item sharing replacement — 2026-11-02

This section supersedes the older sharing implementation and installed-app status below.

- The user reproduced login after opening the original share panel and after pressing Copy Link, followed by `分享失败` (sharing failed). Opening that panel alone was not success. This does not prove that plain item URLs require a server request.
- Replaced the two login-gate bypasses with a six-instruction hook in `NavInterrupterFunShare.checkInterrupt(Context,String,IRouteRequest)`, after the original route/null guards and before any share-page navigation. The hook reads the request extras and calls `LocalItemShare.open(Context,String,Bundle)`. A handled item returns true immediately; otherwise the original method continues. Original share URL constants and `FunShareActivity.onCreate` are now untouched.
- `LocalItemShare.java` reads `shareInfo` from extras, the Flutter `__cstm_url_params__` map, or URI query parameters. It supports raw/URL-encoded JSON, recognized item IDs and item URL fields, and generates `https://www.goofish.com/item?id=<digits>` locally. It opens `ACTION_SEND`, `text/plain`, `EXTRA_TEXT` through `Intent.createChooser`; application contexts receive `FLAG_ACTIVITY_NEW_TASK`. It does not invoke Xianyu's link-generation service or change account state. Unknown/non-item data falls back to the publisher flow. Payload size/depth are bounded and payload values are not logged.
- Original classes9/classes2/native guards and the shared SecurityGuard compatibility dependency remain. Only the intended route method changes in classes9 for sharing; the search native edit is unchanged. Both patches are now non-experimental and selected by default, as requested by the owner; this metadata change does not add device validation.
- At session start, the installed app used the **Manager** certificate `ea0f02df9a9567a2d2264d4b7d040aa02fd6c0e81720fc489e7122d343fccfd1`, contrary to the previous handoff. Saved it to ignored `.work/xianyu/local-share-before-installed.apk` before the previously authorized uninstall/reinstall. An initial update attempt failed with `INSTALL_FAILED_UPDATE_INCOMPATIBLE` and made no changes.
- **Current installation:** `.work/xianyu/local-share-combined-signed.apk`, built from the original APKM with both features, signed by the existing independent RSA4096 control key (`62ab6539ed4781bafe0338b50a32b77ff9b39aa76d781687368223881937d574`). Home populated with real products after launch. Local app data was reset by the authorized reinstall.
- Device validation: two different home products opened real detail pages. Their Share buttons directly opened Samsung's native share sheet with `https://www.goofish.com/item?id=1094561575034` and `https://www.goofish.com/item?id=743661460857`, respectively. Pressing the native Copy Link control returned to each item's detail page without login or sharing failure. This verifies the visible URL and native copy action; clipboard contents have not been independently read back. No messages were sent to share targets.
- `XIANYU_TEST_APKM=<authorized original> ./gradlew build generatePatchesList --no-daemon` passed, including all seven Xianyu tests and external-APKM integration. Morphe Desktop processed the combined output with `--validate`; APK signature verification passed. The generated catalog describes native local item sharing. Device artifacts/UI dumps/logs stay ignored under `.work/xianyu/local-share-*`.
- Remaining: separately validate a fresh **Manager-generated** build of this replacement and other share entry points. Only recognized item shares are replaced; profiles/posts/custom actions retain the original behavior. Nothing committed, pushed, or released.

## Follow-up diagnostics — 2026-11-02

This section supersedes the older device/control/prototype status below. Read the latest implementation status first; subsequent bullets preserve the diagnostic sequence.

### Latest implementation and device state

The production compatibility implementation has since passed the checks below, superseding the earlier prototype-only status in this section:

- `SigningCompatibilityPatch.kt`, `SigningIdentity.kt`, and Java runtime sources under `patches/src/xianyuRuntime/java/` are now implemented. Both visible features share one hidden dependency. It wraps only the exact analyzed SecurityGuard initializer and creates a 64,440-byte identity ZIP with the original public signer container plus the two hash-validated security images from the input app. No original APK/code or security images are stored in the `.mpp`.
- Runtime helper `SdkContext` copies the identity archive atomically to private app storage, verifies the original public certificate, preserves lifecycle callbacks, and uses a scoped delegating `SdkPackageManager`. All app signing keys remain unchanged. The AppKey probe in classes11 is **not** part of the production patch.
- The images-only archive without `BNDLTOOL.RSA` fails initialization (125/103 observed). The three-entry signer-plus-images archive works. Retain all three entries.
- All three production Desktop selections pass: `.work/xianyu/signing-search-unsigned.apk`, `signing-share-unsigned.apk`, `signing-combined-unsigned.apk`. Helpers and modified classes may occupy classes12/classes13. Across the original classes2/class9 method sets only the initializer and two intended sharing methods change. `classes11.dex`, all other original DEX files, the two original images, and `resources.arsc` remain unchanged. The binary manifest is reserialized with identical decoded XML.
- `SigningCompatibilityPatch` uses a **resourcePatch** dependency: `rawResourcePatch.get("res/...")` fails with “Package ... not found” in this patcher mode. Resource processing reads only three files on request and leaves the original resource table untouched.
- Source `classes2.dex` has SHA-256 `2d1ba49369d8cd5cd0f048234c3f08770de3079b5d1232b7030ea0012ccd51eb`; the original guard remains strict. All three processed outputs have classes2 SHA-256 `e9127092ab7a2edd2734676eeb8141772c361ef7cd9fa6d71242d78fb7e96fff`. **Apply both desired features together to a fresh original APKM.** Older successful sequential-patch controls below predate this compatibility dependency; incremental patching is now intentionally rejected.
- Installed production combined output signed with the personal key: home shows real products, guest search (`okia` in the captured run) shows products/prices and the logged-out banner, and real product detail opens. No signing-error workaround or fake login state was used.
- Signed the same production combined output with the independent RSA4096 control and performed the previously authorized uninstall/reinstall. It gets past the splash hang and reaches product/share UI. This is a positive control against the earlier RSA4096 startup failure, not a direct Manager-runtime test.
- **Current installed app:** `.work/xianyu/signing-combined-rsa4096-signed.apk`, both features plus production compatibility, certificate SHA-256 `62ab6539ed4781bafe0338b50a32b77ff9b39aa76d781687368223881937d574`. Leave this working home/search installation in place unless continuing authorized tests. No publisher-original restoration was necessary once a working patched variant existed.
- One product's Share attempt led to `FishUserLoginActivity`; a later product under the RSA4096 control showed a Flutter share panel with **复制链接**. Screen/product changes occurred between captures, so the user was asked to leave the phone untouched for two minutes or test sharing themselves. Do not infer reliable copying from the panel alone. Captures are `signing-share-*`, `signing-rsa4096-*`; no clipboard URL has been verified.
- Working variants also log static-decryption error 310 in some `DecryptUtils` paths. This has not been compared against the publisher original; it does not negate the captured home/search results, but do not suppress it or claim every SDK feature is validated.
- Standard `./gradlew build generatePatchesList --no-daemon` passes (21 tests, 3 external-fixture skips). Final `XIANYU_TEST_APKM=... ./gradlew build generatePatchesList --no-daemon` also passes, including Xianyu integration. Morphe's catalog is regenerated through tooling. Bundle: `patches/build/libs/morphe-patches-1.1.0.mpp`, SHA-256 `bbcbb124a8d2d3fe31fe458c258e5e4d502f35354b61dfafaad5edc9e998bcf3`.
- Nothing committed, pushed, or released. Next priority: coordinate an isolated guest Copy Link check, determine the caller of any remaining login gate if reproducible, and separately validate a real Manager-generated installation. Do not redo the eliminated packaging controls without new evidence.

- Verified the initial installed APK byte-for-byte against `manager-content-local-signed.apk`. A fresh launch reached `MainActivity` and reproduced `ANDROID_SYS_GENERATE_MTOP_SIGN_ERROR(AppKey is null)`.
- Installed the independently generated RSA4096 control. It remained on `InitActivity`; a screenshot captured the system's app-not-responding dialog over the splash screen. This reproduces the startup failure with a second RSA4096 certificate, but does not establish a key-size threshold or the exact native cause.
- Installed all seven original-layout splits signed with the personal key, then continued first-run setup. Search suggestions reproduced the same AppKey-null error. Split merging is therefore not necessary for the failure.
- Fixed `GeneratePackageManager.java` execution by adding `.cache/morphe/morphe-desktop.jar` to its classpath alongside the Android stub; the missing class was `org.xmlpull.v1.XmlPullParser`.
- Built and installed a scratch `SigningContext extends Application` and delegating `SigningPackageManager`. Only SecurityGuard's initialization context is wrapped. Own-package legacy `GET_SIGNATURES` lookups receive a cloned `PackageInfo` containing the original public certificate; lifecycle callbacks delegate to the actual application. No account/login predicates or request signatures are fabricated.
- Verified all 58,137 existing methods in `classes2.dex`: exactly `initialize/b.b(Context,String,boolean,boolean):int` changes, with a two-instruction wrapper call using register v12. Helpers are in a separate `classes12.dex`. Common APK entries change only in classes2; uncompressed `resources.arsc` remains four-byte aligned; APK signature verification passes.
- Device logs confirm SecurityGuard actually receives the original public certificate through the wrapper. **The certificate-only wrapper does not fix the AppKey failure.** Do not integrate it as a working fix.
- A second scratch probe wraps the `IStaticDataStoreComponent.getAppKeyByIndex` invocation in `mtopsdk.security.InnerSignImpl` (classes11) to log exceptions while preserving the result/exception. It records SecurityGuard error **202** on the ordinary Mtop initialization path, and **106440107** on an SSR initialization path. No key values, auth-code contents, passwords, or tokens are printed by this probe.
- Alibaba's [API-channel documentation](https://help.aliyun.com/zh/linkvisual/api-channel-sdk), section “常见错误”, describes 202 as a mismatch between the security image and the current APK signature. The original includes `res/drawable/yw_1222.jpg` and `yw_acs.jpg`. This supports certificate-bound SDK configuration as the cause of the ordinary AppKey lookup failure; the newer compound error 106440107 has not been decoded.

New ignored scratch tools/artifacts: `InjectSigningProbe.java`, `InjectAppKeyProbe.java`, `CompareSigningProbe.java`, `build-signing-probe.py`, `sdk-context-prototype/` (Java sources, compiled helper, dex files, diagnostic APKs), and bounded local logs named `resume-*`, `rsa4096-*`, `split-control-*`, `probe-*`, and `appkey-probe-*`. Original inputs and signing keys remain unchanged. The scratch builds use neither guest feature patch.

**Working diagnostic result:** exposing the untouched original base APK only through the scoped SecurityGuard context's APK-path/ApplicationInfo APIs restores AppKey lookups. Logs record successful lookups in the main, channel, and windowChannel processes. Guest `nokia` search displays real product listings and prices while the screen still identifies the user as logged out. A login-required response on the separate messaging endpoint remains; that is distinct from signing failure. This scratch build contains neither guest feature patch, so it does not establish acceptance of those features.

`build-signing-probe.py --original-path` embeds the original base only in the ignored diagnostic APK. A smaller identity archive containing original META-INF signing metadata, binary manifest, resource table, and both security images also restores AppKey generation. Certificate-container-only and signed-metadata-plus-manifest archives fail; the latter records SDK error 203 (missing security image), supporting direct image reads from the supplied APK path. `repack-probe.py` creates further archive variants without recompressing the whole app. Production integration and the minimal required archive contents remain under investigation. Verify the actual final device state before resuming.

## User intent and authorization

- Remove the login requirement for sharing links and suppress unsolicited search login popups while logged out. Preserve real account state, explicit login, SDK initialization, and working home/search requests.
- Include Xianyu in the repository's ordinary release bundle/catalog. The user explicitly rejected excluding it: this repository and its releases are for their own use, including installation through Morphe.
- Read `LICENSE`. Keep proprietary archives, modified app binaries, raw logs, signing material, and device reports out of Git. Release artifacts are for personal use.
- **The user explicitly authorized uninstall/reinstall and loss of Xianyu's local data** for these tests ("yeah u can"). Several installs/resets have already happened. Do not ask the same permission again. This authorization concerns Xianyu only.
- The user stopped work to continue tomorrow in a new session. No further device changes should be performed just to prepare this handoff.
- Follow `AGENTS.md`, JDK 27, and Context7 requirements for platform/library-specific questions. Do not spawn agents without an applicable explicit instruction.

## Workspace and implemented changes

Repository: `/home/wunderwungiel/Projects/morphe-patches`.

Nothing has been committed, pushed, or released. Modified tracked files: `README.md`, `patches-list.json`, `patches/build.gradle.kts`. New files include the LICENSE supplied by the user, this handoff, `docs/xianyu-plan.md`, `docs/xianyu-analysis.md`, implementation under `patches/src/main/kotlin/pl/edu/patches/xianyu/`, and `patches/src/test/kotlin/pl/edu/patches/xianyu/XianyuPatchTest.kt`. Preserve all existing changes.

Two independently selectable experimental patches, both **disabled by default**, are included in the normal bundle:

1. **Suppress search login popup**: `GuestSearchPatch.kt`, `SearchLoginNativePatch.kt`. For the exact ARM64 build, replaces eight bytes at file/virtual offset `0xd6a428` in `libapp.so`: `fd79bfa9fd030faa` → `e00316aac0035fd6` (`mov x0,x22; ret`, returning Dart null). This is the dedicated delayed `SearchLoginPlugin` closure that invokes channel `idlefish/login_plugin`, method `tryExtraOpenLogin`, from `search_suggest`/`search_active`. It does not fabricate successful login. Unique 64-byte signature and original/output hashes guard the edit.
2. **Allow guest link sharing**: `GuestSharingPatch.kt`, `GuestSharingEdits.kt`. In `classes9.dex`, changes two exact release/prerelease URL constants in `NavInterrupterFunShare.checkInterrupt(Context,String,IRouteRequest)` from `needLogin=true` to false. In `FunShareActivity.onCreate(Bundle)`, replaces the post-`LoginInfo.isLogin()` conditional with a jump to the existing return, preserving activity setup and skipping the guest login-plus-finish block. Validates all edits before mutation. A hidden dependency checks original classes9/native identities and permits the known search-patched native output.

`XianyuBuild.kt` registers only package `com.taobao.idlefish`, version `7.28.86.1`, code `529`, ARM64. Do not advertise ARMv7 or other builds without analysis.

## Inputs and important hashes

Original APKM (keep outside Git):

```text
/home/wunderwungiel/Downloads/com.taobao.idlefish_7.28.86.1-529_2arch_3dpi_1lang_544b67f0d46b61e1321daa1159d6a3ad_apkmirror.com.apkm
```

| Input/output | SHA-256 |
| --- | --- |
| Original APKM | `3407cf4bda942f5aa782439795b80c5a3cd6f8b5ff58dd6659a4d5bb9f595e3f` |
| Original base.apk | `b6dcf91c4a15d7b25695a6976662e68dd1e4dec6679adb2b8e7e911dc9cd1f5e` |
| Original ARM64 split | `ef251f8af1127478d771e0d1e4a45215bddd33c6a0cf5bafa2268acf6e92119d` |
| Original classes9.dex | `30a50917b7d584613d9432f9356694454abaaf268c7438871dff1f5573dcf297` |
| Original ARM64 libapp.so | `fb407bc03a5b964e8e7c45ca159bbc9634390e95891f980f5ca8e24b35eb8e2f` |
| Search-patched ARM64 libapp.so | `b47b6f8024f81d4e9b4c0ebdacd1a91ddccc6b676df545e2fc86b82f6459a592` |
| Built morphe-patches-1.1.0.mpp | `d1c9bc7cebb0e9bd5563f497f8276d2b7f44df623025a5b4c40a34b210160a75` |

Binary manifests confirm min SDK 21, target SDK 35, `extractNativeLibs=true`. Seven APK modules: base, two ABI splits, three density splits, Chinese language split. Base has 11 DEX files. Dart 2.19.6, compressed pointers, no null safety, snapshot hash `adb4292f3ec25074ca70abcd2d5c7251`.

## Validation already completed

- `XIANYU_TEST_APKM=/absolute/path/to/original.apkm ./gradlew build generatePatchesList --no-daemon` passed on JDK 27. Five Xianyu tests cover guards, preservation, intended control flow, metadata, and optional original archive integration.
- Normal CI command `./gradlew build --no-daemon` passed with optional external fixtures unset. Existing eduVULCAN support remains present.
- Morphe Desktop 1.19.1 (patcher 2.0.1) successfully processed no-op, search-only, share-only, combined, and both sequential patch orders.
- Compared all 56,458 original methods from classes9: exactly the two intended methods change. Sharing moves the two classes to classes12; all original methods remain exactly once. Other existing DEX/native/assets match the no-op output. Search changes exactly eight native bytes. Both selection orders yield identical DEX/native contents.
- `.mpp` contains Android classes.dex and JVM patch classes. Generated catalog contains two Xianyu and two eduVULCAN visible patches; no release exclusion.

## Confirmed runtime findings

User confirms untouched publisher-signed original works, while the Manager-patched app with both patches hangs on splash.

Wireless ADB was connected to an ARM64 Samsung SM-S931B (Galaxy S25), Android 17. Connections can drop and auto-reconnect. Use `adb devices -l` and `adb mdns services`; do not assume a saved transport is still live. ADB needs execution outside the default sandbox. Last in-sandbox probe failed to start its server due permissions; a subsequent escalated probe was interrupted by the user. This is not proof the device disconnected.

The failing Manager-installed APK was pulled to `.work/xianyu/device-installed.apk` before uninstall. Its modified DEX/native bytes exactly match the desktop combined build. Compared with the desktop combined output, the only differing common uncompressed entry is `resources.arsc`, with some resource path normalization differences. Manager has no v1/JAR signature. Signature verification passes on API 24+.

System ANR evidence identifies the startup blockage on the main thread in SecurityGuard native initialization:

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

Main-thread CPU time was approximately 10 seconds during the timeout; login/Mtop threads wait on initialization locks. The native PC is in obfuscated computed-branch code, not a simple `b .` loop. Do not blindly patch this instruction or skip SecurityGuard initialization. Direct profiling/thread dumps were denied for the nondebuggable app; a system bug report supplied the trace. `BuildConfig.USE_REMOTE_SO` is false in this Google Play build, excluding the earlier remote Flutter-loader theory.

**Separate confirmed request failure:** a no-op desktop rebuild signed with the existing local key starts successfully but home/search fail with `ANDROID_SYS_GENERATE_MTOP_SIGN_ERROR(AppKey is null)`. This reproduces the user's earlier `生成Mtop签名sign失败` message without either feature patch. It is a local signing/configuration failure before transport, not established evidence of server-required login.

`InnerSignImpl.getAppKeyByIndex(int,String)` delegates to `sgMgr.getStaticDataStoreComp().getAppKeyByIndex`; the observed value is null. Other logs include SecurityGuard codes 202 (encryptedpassword extra data) and 508 (loginhistory getStringDDpEx). `ProtocolParamBuilderBeforeFilter.doBefore` stops when the generated sign is absent. Suppressing that error or supplying a dummy sign is not a fix.

## Completed device test sequence and current state

All uninstalls/resets below were explicitly authorized:

| Control | Observed result |
| --- | --- |
| Local-key merged no-op, v1+v2 | Installs and launches; home/search fail, AppKey null. |
| Local-key combined features | Installs and launches; user searched `nokia`; same request signing failure. |
| Local-key no-op, v2 only | Installs and launches; same request failure. Absence of v1 alone does not explain splash hang. |
| Exact Manager APK contents re-signed with existing local key, v2 only | Installed, reset, launched; process observed alive. Latest UI capture was phone Settings, so successful arrival at app home is **not yet confirmed**. |
| Exact Manager contents signed with new RSA4096 diagnostic key | Built and verified, **not yet installed/tested**. |
| Seven original-layout splits re-signed with existing local key | Built and verified, **not installed/tested**. |

At interruption, the likely installed app is `.work/xianyu/manager-content-local-signed.apk` (both feature edits, existing local key). Verify before interpreting further results. The phone may be displaying Settings because the user was interacting with wireless debugging. No publisher-original restoration has been performed. Before eventually finishing diagnostics, leave a usable installation, ideally restore the original if no functioning patched variant exists; do not claim current runtime acceptance.

## Certificates and signing controls

| Certificate | SHA-256 | Properties |
| --- | --- | --- |
| Original publisher | `e4c15e30502f8da0e878e0fe73877403b8d99f8f761809507a6512ecfed84909` | CN=idlefish, SHA1withRSA, cert DER 575 bytes, public key DER 162 bytes (~RSA1024). |
| Original failing Manager installation | `ea0f02df9a9567a2d2264d4b7d040aa02fd6c0e81720fc489e7122d343fccfd1` | CN=Morphe, SHA256withRSA, cert 1192 bytes, public key 550 bytes (~RSA4096). |
| Existing desktop personal key | `bc82fb0bbbb0e931e5d38891f7d4f147b331b4c9dc577cc5b906a9a74648e289` | CN=eduVULCAN personal use, SHA384withRSA, cert 1003 bytes, public key 422 bytes (~RSA3072). |
| New diagnostic control | `62ab6539ed4781bafe0338b50a32b77ff9b39aa76d781687368223881937d574` | New RSA4096, SHA256withRSA, CN=Morphe. Not tested on device. |

Hypothesis only: certificate size/key algorithm or certificate-bound SDK configuration could explain startup/signing differences. **No certificate-size threshold or root cause has been proven.** Test the independent RSA4096 control before treating this as fact.

Keys are ignored and private: existing `.local/signing/personal.keystore`, password file `.local/signing/password`; new diagnostic `.local/signing/xianyu-rsa4096-control.p12`, alias `xianyu-control`, mode 600, uses the existing password file. Do not print passwords, replace existing keys, or commit any signing material.

## Local tools and artifacts

All items below are ignored scratch under `.work/xianyu/` unless stated otherwise:

- `original/base.apk`, `original/split_config.arm64_v8a.apk`, `original/lib/arm64-v8a/` with extracted native libraries.
- `device-installed.apk`: original failing Manager output, retained for comparisons.
- `noop-signed.apk`, `search-signed.apk`, `share-signed.apk`, `combined-signed.apk`; hashes in `output-hashes.json` and analysis notes.
- `noop-v2-signed.apk`, `manager-content-local-signed.apk`, `manager-content-rsa4096-signed.apk`.
- `split-control/original/` and `split-control/signed/`: seven APK modules, re-signed same desktop key.
- `startup-bugreport.zip` (~46 MB), `anr-app-only.txt`, device logs/exit/ANR files. Keep raw reports private and out of Git.
- `noop-after-search.log` and other no-op/v2 logs contain AppKey-null diagnostics.
- `jadx/bin/jadx` (invoke through Bash), full `jadx-base/sources/` (217 decompiler errors; verify important branches against actual DEX).
- Pinned Morphe Desktop JAR at `.cache/morphe/morphe-desktop.jar` includes dexlib2, ARSCLib, apksig.
- `DexInspect.java`, `DexCompare.java`, `ManifestDump.java`, `ManifestInspect.java`, `CertInspect.java`, `ExtractCertificate.java` are Java source-launch helpers. Typical invocation: `java -cp .cache/morphe/morphe-desktop.jar .work/xianyu/DexInspect.java <apk-or-dex> '<regex>' classes`.
- `SignBaseline.java` (v1+v2), `SignV2.java` (v2 only), `SignControl.java` (v2 only, optional third argument keystore path). Each silently reads existing password and selects the sole key entry. Verify signatures with suitable minimum platform: API21 for v1+v2, API24 for v2-only.
- `blutter/`: pinned analysis source revision `4a60ac648bf448c5a7596437243bcd0b9376fdf0`, locally fixed ELF mapping for RW virtual segment offset +0x10000 and BSS. `dart-analysis/pp.txt`, objects/asm, `disasm.py`, `pool-xrefs.py`. Many recovered code sizes are -1; use Capstone/pool xrefs to confirm native flow.
- `analysis-venv/bin/python`: capstone 5.0.7, pyelftools 0.32, requests.
- `sgmain-plugin/`: embedded Java plugin extracted from ARM64 `libsgmain.so`, which is actually a signed ZIP/JAR. Decompiled sources there. **Do not edit/repack that signed plugin casually**; it has its own trust checks. Native initialization uses router command 10101, followed by async SGLOAD.

Launch command:

```bash
adb shell am start -W -n com.taobao.idlefish/com.taobao.fleamarket.home.activity.InitActivity
```

For UI inspection, dump with `adb shell uiautomator dump --compressed /data/local/tmp/xianyu-layout.xml`, pull into ignored scratch, and capture via `adb exec-out screencap -p`. Actual screen is 1080×2340; use XML bounds for taps, not scaled screenshot coordinates. Confirm foreground activity before interpreting results. Device identifier/network addresses are deliberately omitted from this tracked handoff.

## Unfinished prototype idea — not an implemented fix

Possible next experiment: give **only SecurityGuard initialization** a scoped Context/PackageManager wrapper that reports the original public signing certificate for this package's legacy `GET_SIGNATURES` lookup, to test whether its app-key configuration is certificate-bound. This must not globally fake login/account state, alter other packages, replace request signatures, or skip security initialization. Native direct APK certificate reads or modern SigningInfo may make it ineffective; success is unproven.

Potential injection site: `Lcom/alibaba/wireless/security/open/initialize/b;` in **classes2.dex**, instance method `b(Context,String,boolean,boolean):int`. It initializes plugin manager `e`, passes context to `e.a(...)`, and calls `getPluginInfo(main)`. Wrapping the incoming Context before caching may cover main/login/Mtop initialization.

Proposed scratch-only implementation, before any production integration:

1. Build a Java `SigningContext` (possibly extending Application because the SDK may cast it) forwarding normal behavior to the real application; scoped `getApplicationContext()`/`getPackageManager()`. Delegate lifecycle callbacks as needed.
2. Delegating `SigningPackageManager`: only `getPackageInfo(ownPackage, GET_SIGNATURES=64)` returns a cloned PackageInfo (via Parcel) with original public cert; delegate all other calls/packages. Do not mutate shared PM cache.
3. Compile against cached Android API stubs with Java release 8, convert helper via cached D8/R8 to dex (min API21), inject helper plus the two-instruction call into classes2 with dexlib2.
4. Context parameter register is `registerCount - 4` for this instance method. Proposed instructions: `INVOKE_STATIC_RANGE` on that single register to `SigningContext.wrap(Context):Context`, then `MOVE_RESULT_OBJECT` back into it. Confirm method/register identity first.
5. Rebuild APK with only intended dex changes, preserve four-byte alignment of uncompressed resources.arsc, sign with existing local key, install/reset/launch, inspect AppKey/home/search.
6. Only if validated, consider a proper extensions module/hidden compatibility dependency for both feature patches with exact original classes2 integrity checks. No production compatibility change exists yet.

Prototype progress at pause:

- `.work/xianyu/ExtractCertificate.java` succeeded: `.work/xianyu/original-public-certificate.b64` exists (768 bytes). This is a public certificate, not a private key.
- `.work/xianyu/GeneratePackageManager.java` exists. It reflects abstract public PackageManager methods and generates delegate source, with special handling for getPackageInfo. Its attempted execution produced excessive output; **the destination source directory is empty**, so generation failed. Capture a bounded error on retry and resolve missing stub dependencies if appropriate.
- Intended destination: `.work/xianyu/sdk-context-prototype/src/pl/edu/patches/xianyu/runtime/SigningPackageManager.java`.
- Cached Android stub: `/home/wunderwungiel/.gradle/caches/modules-2/files-2.1/com.google.android/android/4.1.1.4/3fb039385e71e9aa2ba547ea9ea8caa34a4ffac7/android-4.1.1.4.jar`.
- Cached R8 version reportedly 9.1.31; locate its actual JAR rather than assume path.
- No SigningContext source, helper dex, injected test APK, or production compatibility code has been created.

## Suggested order for next session

1. Read this handoff and inspect git status; reconnect wireless ADB and verify actual installed app/foreground activity.
2. Confirm whether Manager contents signed with existing local key reaches home. Test the already prepared new RSA4096 control with an authorized uninstall/install/reset to isolate certificate-related splash behavior. Capture logs before concluding.
3. Isolate/fix the no-op AppKey-null failure before declaring feature success. Consider the original-layout re-signed splits control and scoped SDK-context experiment above. Keep hypotheses distinct from observations.
4. Once no-op home/search matches original, test search-only, share-only, combined, cold launches, real product link sharing/copying, and explicit login navigation. Popup suppression alone is insufficient.
5. Update stale analysis/plan sections, run appropriate build/integration checks after code changes, regenerate catalog through tooling. Keep Xianyu experimental until device acceptance passes. Include it in normal releases as requested.
