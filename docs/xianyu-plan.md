# Historical Xianyu guest sharing and search plan

**Historical record (2026-11-01–02).** This investigation plan predates the released implementation. Its status, proposed edits, local paths and pending checks describe earlier stages and are retained for analysis history. Use [the current analysis and validation record](xianyu-analysis.md) and [README](../README.md#xianyu) for current behavior and remaining validation. The [session handoff](xianyu-session-handoff.md) is also historical.

Status (2026-11-02): two experimental, independently selectable patches are included in the normal bundle/catalog. They share a scoped SecurityGuard compatibility dependency. Synthetic/original-archive checks and all three Desktop patch selections pass; the combined build loads home products and guest search results. Sharing acceptance is incomplete: one attempt opened login and a later product showed a share panel; reliable link copying needs an isolated check. See [the analysis record](xianyu-analysis.md) and the handoff for current device/control results. Apply desired patches together to the complete original app containing the analyzed ARM64 libraries; incremental patching of already processed APKs is intentionally rejected by the original-Dex guard.

## Intended behavior

For a logged-out user, allow copying/sharing a product link without a login gate and suppress unsolicited login popups during search. Preserve home loading, search requests/results, product details, intentional login, and existing logged-in behavior. A local UI change cannot guarantee access to endpoints that require an authenticated account.

## LICENSE and delivery

Read [the Xianyu permission notice](LICENSE). It permits personal-use modification and reverse engineering, and explicitly prohibits sharing patches or modified components with third parties. Keep original files, extracted binaries, logs, and signed outputs local; redact session identifiers and device identifiers from analysis notes.

The owner explicitly requested inclusion in normal release bundles and generated catalogs on 2026-11-01, confirming that this repository and its releases are used only by them. Include Xianyu in the existing Morphe bundle and release pipeline so the owner can track and install releases. Keep releases and do not distribute artifacts to third parties. Preserve existing eduVULCAN releases.

## Verified input

Original, retained outside the repository:

```text
/home/wunderwungiel/Downloads/com.taobao.idlefish_7.28.86.1-529_2arch_3dpi_1lang_544b67f0d46b61e1321daa1159d6a3ad_apkmirror.com.apkm
```

APKM SHA-256:

```text
3407cf4bda942f5aa782439795b80c5a3cd6f8b5ff58dd6659a4d5bb9f595e3f
```

The container's `info.json` reports package `com.taobao.idlefish`, version `7.28.86.1`, version code `529`, minimum API `21`, and ARM64/ARMv7. Confirm these against the binary manifests before registering compatibility; container metadata is not sufficient evidence.

The archive includes `base.apk`, two ABI splits, three density splits, and a Chinese language split. The base has 11 DEX files and Flutter assets; both ABI splits have `libapp.so`, `libflutter.so`, and `libsg*` libraries. Both Java/Kotlin and Dart/native routes therefore need investigation; the correct patch layer is not yet established.

| Component | Original SHA-256 |
| --- | --- |
| `base.apk` | `b6dcf91c4a15d7b25695a6976662e68dd1e4dec6679adb2b8e7e911dc9cd1f5e` |
| `split_config.arm64_v8a.apk` | `ef251f8af1127478d771e0d1e4a45215bddd33c6a0cf5bafa2268acf6e92119d` |
| `split_config.armeabi_v7a.apk` | `d530d931191399c6ee6133267d8a279cf3a52163be359eb70cbb151c7b5cd44b` |
| ARM64 `libapp.so` | `fb407bc03a5b964e8e7c45ca159bbc9634390e95891f980f5ca8e24b35eb8e2f` |
| ARMv7 `libapp.so` | `85eea99b992f6f738e8dfd7ccc3c3e52f15e5257a3d5a1426b6397bf6c14069e` |

Inventory and hashes do not imply either ABI is supported. Start with ARM64 if that matches the test device; analyze ARMv7 separately only if needed.

## 1. Establish where the existing failure begins

Reported symptoms:

- Home: `小闲鱼太累了 / 过会再试试吧~` (a generic try-again-later message), with no products.
- Opening search: `生成Mtop签名sign失败` (failed to generate the Mtop signature).
- Submitting search: the same signing failure and no products.

These reports do not establish whether the failure exists in the untouched original, starts after rebuilding/re-signing, or follows an earlier login modification. Do not assume the popup patch caused it or that suppressing the error fixes requests.

On the same device and network, compare these stages in order:

| Stage | Purpose |
| --- | --- |
| Original, publisher-signed split installation | Establish real guest behavior and whether home/search work before modifications. |
| No-op processed/re-signed installation | Isolate changes introduced by packaging, split handling, and signing. |
| Share-only change | Detect regressions attributable to the share gate change. |
| Search-only change | Detect regressions attributable to search popup suppression. |
| Combined changes | Verify interaction after each change passes separately. |

Use matching initial app state for comparisons and record installation mode, installed split names, ABI, Android version, signing certificate fingerprint, and processing tool versions. Preserve signing material. Do not erase an existing installation's data without explicit authorization; use a suitable separate test device/profile or document an authorized reset. Repeat cold launches to distinguish initialization races from persistent failures.

Capture local logs from process startup through home, search entry, and search submission. Trace the displayed error to its producer and collect the first underlying exception/error code, signer initialization outcome, native loading failures, and whether a network request was sent. Distinguish local signing failure from a remote login-required response.

If the original fails, investigate the baseline/environment before interpreting any patch result. If only the no-op build fails, investigate split/resource preservation, ABI/native loading, compression/alignment, initialization, and certificate/integrity dependencies first. These are hypotheses, not diagnosed causes. Any necessary compatibility fix must be isolated and validated separately from the guest UI edits.

**Checkpoint:** home and search request behavior in the processed baseline must match the original before claiming a working patch. Static analysis and experimental patch builds can proceed while a device is unavailable; they do not satisfy this checkpoint. If signing remains broken, record the blocker.

## 2. Trace the two login gates independently

Extract only needed inputs into ignored local scratch space or a temporary directory. Record tools and versions; fetch current documentation with Context7 before relying on tool/platform APIs. Verify actual manifest identities, split dependencies, and supported processing of this APKM rather than renaming it to another archive extension.

Trace share tap → login decision → share panel/link generation → copy/share completion. Determine whether canonical product URLs are already available locally and whether a share endpoint requires a session. Preserve the continuation after removing a gate: merely hiding the login dialog could leave the action blocked. Validate any fallback URL using observed original behavior, including its item identifier and destination.

Trace search entry, query submission, result loading, pagination, and popup navigation. Identify whether each popup comes from a local guest check, a Flutter/native bridge, a navigation interceptor, or a server response. Trace Java and Dart callers as necessary. Keep explicit user-requested login functional and preserve request completion/error callbacks.

Record exact callers, conditions, expected instructions, and why each selected edit is limited to the intended action. Do not globally force the account/session predicate to true or disable all login handling: unrelated code may then assume valid credentials or skip initialization. Do not alter Mtop signing, device/session setup, or generic error handling as an incidental part of hiding a popup.

**Checkpoint:** identify narrow, evidenced edit sites for both features and document any endpoint that still requires authentication.

## 3. Implement small, independently selectable patches

Create separate share-login and search-popup changes under an app-specific package, using the existing combined bundle and release pipeline. Prefer the smallest verified layer; do not assume the existing eduVULCAN native patch architecture is appropriate for this app.

Register only the exact analyzed build and ABI. Native edits must verify original hashes, unique signatures, expected bytes, non-overlap, executable address mapping, and independently established output hashes. If DEX edits are appropriate, require exact compatibility plus unambiguous method/instruction fingerprints and explicit failure for missing or ambiguous matches. Check input integrity before writing and preserve unrelated content. Keep search and sharing independent so a regression can be isolated.

Generate release catalogs through the existing tooling and include Xianyu in the release artifact. Document all changed functions and bytes/instructions with the evidence for their purpose.

## 4. Validate behavior and preservation

Add meaningful synthetic tests for matching/rejection, ambiguous targets, unrelated byte/instruction preservation, and combined-patch compatibility where relevant. Add optional local integration validation against an external original archive; never require proprietary app files in CI. Run the repository build/tests with JDK 27 and confirm eduVULCAN behavior remains unaffected and release contents include only the intended supported patches.

On-device acceptance checks:

- Logged out: home loads as in the original; opening search, submitting queries, filters, pagination, and returning to search introduce no signing errors or unsolicited login popup.
- Logged out: product share/copy produces a usable link, finishes the action, and does not trigger login. Verify multiple products and opening the resulting links.
- Explicit login remains reachable. Where an authorized test account is available, verify login/logout and logged-in search/sharing remain functional.
- Cold starts, process restarts, back navigation, slow/offline requests, and repeated operations preserve completion and error handling.
- Search-only, share-only, and combined builds each pass against the same baseline. Verify installed signatures and splits for each build.

Popup suppression alone is insufficient evidence of success if requests or share completion are broken. If a server requires login, document that limitation without representing the UI edit as guest API access.

## Completion evidence

Produce a local analysis record, exact supported input identities/hashes, reproducible build and release instructions, tested output hashes, automated test results, and device results with limitations. Keep unsupported builds rejected. Initial experimental implementations and automated checks are complete; all device checkpoints remain pending.
