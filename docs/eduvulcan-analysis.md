# eduVULCAN analysis

## Supported build
- Package: `pl.edu.vulcan.hebe.ce`, version `26.09.01 (G)` (version code `1037`), ARM64, Android 12L / API 32+, target SDK 36
- Original archive: APKPure XAPK with the base APK plus ARM64, hdpi, English and French splits, SHA-256 `51676ff5b4f52c48fc5d9a8d5888904b83c7f9575d5a2b5e8093e69d34ccad49`.
- `classes.dex` `6c47630a8656be6f5e2a1b17fdc1f1fe3e28632bb3c7bf59759f3d9d00b3dd60`; `classes2.dex` `9075412a8d65396d0e28556affcb21a34fa45289c87ebc9490da62d21b5f499a`.
- `lib/arm64-v8a/libapp.so` (Dart 3.14.0 AOT, snapshot hash `6b959e9909a17b8e29b0663a6d99e646`, compressed pointers): original `c64f7c56544fc1f908e21924c6db69b673315a0aeabdaf74892832e05d8bf364`; premium only `b88c0dc720942a5fd024831bb2a700eb9b2a3fbb11267e1adc2adb6b326e24c1`; web portal only `7e45e51bdf5b5767b928db4a2a8aa9e22197004faf5ca8fca04005de547be8ae`; premium + web portal, in either order, `6e108a734c0a783782488a840aca70ef504c4a1a86d5a8d1cbbb89f5ba77f26f`; pull-to-refresh only `68b87a0a226646e5c7c3cb97b57ab9f9c255a7c7a7f5cc88b1082054f55c1fdf`; premium + refresh `71b26b4ec83a62544aa2ca108a53e3340dc1cca26215ccbd5a91ae35c4d614dc`; web portal + refresh `3bdcff717efe5a3b9508eb1f2d2c4a2a1c3e2f9e20785502098b26203d9410fd`; all three `2afaed7e258c17e60abce65431878116ddf99ab4d990b7c510c98d7245768615`.
- ELF RX `p_filesz`/`p_memsz` and `.text` `sh_size` are `0xb3e3a0` for the original and premium-only states, `0xb3e3c4` with the web portal selector installed, and `0xb3e798` with pull-to-refresh (980-byte payload from `0x129e3c4` to `0x129e798`).

## Patches
- **Unlock premium** — unlocks premium features and removes purchase prompts. Selected by default: yes. `PremiumEdits` changes only local entitlement checks.
- **Load messages from the web portal** — loads messages through the web portal so they work without a subscription; requires saving the portal login in the app. Selected by default: yes. Works with or without the premium patch.
- **Add pull-to-refresh** — pull down in Messages to refresh the current folder immediately. Selected by default: yes. Independent of the other two patches. `RefreshEdits` wraps empty and populated Messages lists in Flutter's existing `RefreshIndicator`, reads the current `MessagesCubit` synchronously on the marked callback, forces one blocking sync for its selected folder and rereads local rows only when context, state and selection still match. Cached rows remain on failure and the marked callback attaches `_Future.catchError` with `FutureExtensions._ignore` before `whenComplete`.

## Messages through the web portal
- **Bridge.** Dart sends HTTP through Cronet classes in the app's DEX. `BridgeEdits` wraps the engine returned by `CronetEngine$Builder.build()`, so `MessagesEngine` answers Messages requests in Java and passes every other request on, also in background engines without an Activity.
- **Fail closed.** `MessageEdits` renames `mobile/` to `webmsg/` in the nine Messages and address book paths. If the app falls back to `dart:io`, the server sees an unknown path instead of a mobile Messages request. The other native edits open the local Messages gates only.
- **Session.** The portal session expires overnight and no in-app page can renew it, so `WebSession` logs in again with the saved login. Each account has its own cookies, separate from the app's WebView. A read may be repeated after a renewal; a write only after a redirect, 401 or 403, never after a lost answer.
- **Sync.** `FolderSync` walks the whole web folder and returns only messages that are missing from or differ in the app's own `hebe.db`. The web cursor repeats the last row. The app keeps rows that an answer omits, so a message removed permanently on the web stays in the app. After 14 s the run returns what is finished; a large folder goes on from there next time. A message that cannot be mapped is left out silently, unless nothing in the folder is readable. A message whose request fails fails a sync without other news once, so that the app tries again soon; after that it is left out too, but every sync still requests it.
- **Changes.** Each change is confirmed on the web before it reports success. Importance is a toggle on the web. Lookups cover the newest 500 rows of a folder. A removal that the web already shows counts as done, so a lost answer can be retried. A permanent delete counts as done only if Received, Sent and Deleted were all read to their end, so in a mailbox with more than 500 rows in one of them such a retry keeps failing.
- **Sending.** The app generates new IDs on every retry, so `SendReconciliation` records a fingerprint before the POST and looks the message up in Sent afterwards. Only Sent rows newer than the submission are searched. An unconfirmed message is never posted again: the same text to the same recipients keeps failing until it appears in Sent. The receipt is dropped only if the portal certainly did not process the message, or if the owner withdrew the message or moved it to the trash, where its subject and text identify it. After a message was confirmed later than the app's 20 s limit, the same text counts as its retry for ten minutes, because the app showed a failure. Later it is sent as a new message.
- **Widget.** `WidgetLifetime` holds the widget broadcast open until the Flutter callback finishes, because Android otherwise evicts the process during a cold start.

| App request | Web request |
| --- | --- |
| GET `messages/{received,sent,deleted}/byBox` | GET `api/{Odebrane,Wyslane,Usuniete}Skrzynka`, then `api/WiadomoscSzczegoly`; Received also `api/WiadomoscOdpowiedzPrzekaz`, Sent also `api/WiadomoscOdbiorcy` |
| GET `addressbook` | GET `api/Pracownicy`, `api/Uczniowie`, `api/Opiekunowie` |
| POST `messages/status` (1 = read) | PUT `api/WiadomoscSzczegoly` |
| POST `messages/statuses` (2 = trash, 3 = delete) | POST `api/MoveTrash`, `api/Delete` |
| POST `messages/importance` | PUT `api/WiadomoscWazna` |
| POST `message/withdrawn` | PUT `api/WiadomoscWycofaj` |
| POST `messages` | POST `api/WiadomoscNowa`, for replies `api/WiadomoscOdpowiedzPrzekaz` |

The app answers `{"Envelope", "Status": {"Code", "Message"}, …}` and wraps request bodies the same way. Status codes 100, 108, 110 and 111 trigger account events and must never be returned. Web writes carry `X-V-RequestVerificationToken` and `X-V-AppGuid` from the `VParam` block of the `/App` page.

## Native edit map
Addresses are for the original `libapp.so` above, where file offsets equal virtual addresses in the code segment. After an update, find each target by its Dart symbol, then derive the new pattern. The names match the `name` fields in the code.

| `PremiumEdits` | Address | Effect |
| --- | --- | --- |
| `EvPremiumCapabilityCheck.isSatisfied` | `0xfb1f04` | Returns true |
| `EvPremiumOverrideCapabilityCheck.isSatisfied` | `0xfb1f8c` | Returns false. When it is true, `PremiumLockTapOverrider` sends taps to the purchase screen. |
| `BillingLockVisibilityCheck.isSatisfied` | `0xfb1d5c` | Returns false, which hides the `PaymentRequiredWidget` lock icons |
| `HebeAccount.getCapabilities` | `0xf3caf8` | Calls `Set.add` (`0x10fc808`) instead of `Set.remove` (`0x10f7654`) for the premium capability |
| `BillingVisibilityCapabilityCheck.isSatisfied` | `0xfd6f20` | Branches to its own async false exit, which hides the purchase menu entry and support prompts |

| `MessageEdits` | Address | Dart function |
| --- | --- | --- |
| Messages tab lock | `0xa08d60` | `HebeNavigationBuilder.getNavigationBar` |
| mailbox filter | `0xc2e608` | Closure in `MessageComponent.getBoxes` |
| Messages sync worker | `0x8b838c` | `MessagesSyncWorker` closure in `VanillaSyncInjector` |
| Messages widget refresh | `0x86d354` | `WidgetSubplugin.onMethodCall` |
| Messages widget action | `0x85dfd4` | `WidgetHandler.onWidgetAction` |
| Messages data sync | `0x120c574` | `HebeDataSync._getDataset` |
| Messages dashboard lock | `0xe0b2cc` | `MessageSection.build` |
| Message notification details | `0xe491dc` | `MessageNotificationTile.build` |
| Messages push deep link | `0x126cb1c` | `MessagePush.getRedirect` |
| Messages widget selector tap | `0xeeb050` | `AccountWidget.build`, shared by all widget types. Calls the added routine at `0x129e3a0`, which unlocks only the Messages type. |
| Shared `EduVulcanBuild.elfSizeEdits` | `0xd0`, `0xd8`, `0x12a02f8` | Grows RX `p_filesz`/`p_memsz` and `.text` `sh_size` between `0xb3e3a0`, `0xb3e3c4` (web selector at `0x129e3a0`) and `0xb3e798` (refresh payload at `0x129e3c4`). W after R installs the selector without resizing; R after W preserves selector bytes and grows from the W size. |
| Deleted list sender | `0xe40164` | `_MessageItemContent.build`. Not a gate: Deleted shows the sender instead of the recipients. |

| `RefreshEdits` | Address / range | Effect |
| --- | --- | --- |
| `Messages refresh options` | `0x87c95c` | Sets force on the freshly built default options only for the marked manual caller at `0xb87c7c` |
| `Messages refresh completion` | `0xb3fdb8–0xb3fdc4` | Marked `RefreshIndicator` callbacks get `_Future.catchError` with `FutureExtensions._ignore`; normal completion and other indicators are unchanged |
| `Messages refresh reload` | `0xb87a34` | Detects caller PC `0xe464d4`, saves the selected folder/state and enters the marked blocking path; other callers replay original code |
| `Messages refresh limit` | `0xb87b60` | Forces the marked manual reload to offset zero while preserving limit calculation and arguments |
| `Messages refresh resume` | `0xb87c6c` | After the worker await distinguishes dataset/worker/null phases, keeps the dataset at `-0x18`, and validates state/lifecycle |
| `Messages refresh sync` | `0xb87c78` | Routes only the marked manual path to `blocking`; ordinary reloads use the original `Data.synchronize` |
| `Messages refresh rows` | `0xb87cc0` | After the local await drops stale, closed-cubit or null results before emitting; normal copy path resumes at `0xb87cc4` |
| `Messages refresh empty` | `0xe41b14` | Routes the empty-list branch through the shared RefreshIndicator wrapper without losing the localized empty child |
| `Messages refresh fallback` | `0xe41ba4` | Routes the fallback SizedBox through the same wrapper; scrollable physics set to `AlwaysScrollableScrollPhysics` |
| `Messages refresh allocation` | `0xe41c14` | Frameless stages preserve builder/controller roots across `ListView`, `SingleChildScrollView`, context, closure and indicator allocation |
| `Messages refresh populated` | `0xe41c40` | Sets the populated list physics and keeps the original constructor and Expanded layout |
| `Messages refresh callback` | `0xe46448` | After `InitAsync`, reads the marked context synchronously and finds the current `MessagesCubit`; ordinary timeline path still runs its throttler |
| `Messages refresh invoke` | `0xe464d0` | Tail-dispatches the original timeline throttle, cubit read and reload; normal callback awaits the original future |
| `Messages refresh payload` | `0x129e3c4–0x129e798` | 980 bytes of linked ARM64 hooks, allocation stages, phase checks and stale-state validation; 36 bytes at `0x129e3a0` stay zero unless the web selector is present |

- **Pull-to-refresh native assumptions.** Hook sources are in `docs/eduvulcan-refresh.S` and `docs/eduvulcan-refresh.ld`; Android NDK LLVM 21 linked them with no relocations. The added padding instructions are frameless and contain no calls or safepoints; only the original mapped BL/BLR trampolines (`0xe41c18`, `0xe464d0`, `0xb87c78`, `0xb3fdbc`) invoke Dart with verified return PCs. It preserves Dart SP `x15`, FP `x29`, LR `x30`, pool `x27`, heap `x28`, thread `x26` and `x22` null. The caller-PC test is performed before any suspension and synthetic Unicorn checks ran at two image bases with moved references. Blutter probe at commit `fe935fd003462a8e124b99e0c5a5aef5a28de5fc` (Dart 3.14.0, snapshot `6b959e9909a17b8e29b0663a6d99e646`) confirmed the spill maps used: `e41c1c` at `-8/-0x18`, `e41c40`/`e41c4c` at `-0x20`, `e464d4`/`e464e0` at `-0x10`, `b87cb4`/`b87cc0` at `-0x20`, `87c958` at `-0x28`, and `b3fdc0` with no tracked `-8` but two tagged outgoing argument slots. Unlisted outgoing argument slots are tagged. Device behavior and remaining limits are recorded under Validation.

- **Dart constants.** `x22` holds null, true is `x22+0x20` and false is `x22+0x30`.
- **Left alone on purpose.** `HebeDomainCallback.onSync` checks premium at `0x11fa6e8` before `push-configure`. That request registers every notification category, not only Messages. The messages patch does not touch the check, but the premium patch opens it through the shared predicate.

## Disassembly
Blutter commit `fe935fd003462a8e124b99e0c5a5aef5a28de5fc` supports this snapshot. It reports one harmless analysis error near `0x8d3e98`. On the owner's machine, the ignored `.work/eduvulcan-baseline/` holds the tool (`blutter/`) and its output (`blutter-out/asm/` by Dart package, object pool in `pp.txt`). Search the assembly for a symbol, or for an address in the tables above.

## App behavior that answers must respect
- **Success.** `EnvelopeResponseVerifierInterceptor` (`0xfec674`) accepts only status code 0. The app retries only GET requests.
- **Paging.** `SyncListWorker.makeRemoteSync` (`0xf50b78`) starts with `lastId=-2147483648` and asks for another page only after exactly 500 rows. There is no details request, so every row needs its body and attachments.
- **Message** (`Message.fromJson`, `0x869220`). Required: `Id`, `GlobalKey`, `ThreadKey`, `Subject`, `Content`, `SentAt`, `Status` and `Sender`, plus the lists `Receiver` and `Attachments`. `Folder` is 1 received, 2 sent, 3 deleted.
- **Stored rows.** `id` is the only primary key, so a moved message replaces its old row. `MessagesSyncWorker.doPostProcess` (`0xac6b24`) overwrites `Folder` and `Owner`.
- **Recipients.** A sent message without recipients breaks the list (`Message.initials`, `0xe40f40`). In Deleted, `doPostProcess` drops recipients with another mailbox key unless the sender has the owner's key, and the preview fails when none remain (`Message.receiversSummary`, `0xb9ddec`).
- **Contacts.** `ContactsSyncWorker.doPostProcess` (`0xac6690`) stores `Id` as `<mailbox key>-<GlobalKey>`. Only `GlobalKey` is the web recipient key. Groups are `P` employees, `U` pupils and `O` guardians.
- **Sending.** `MessageComponent.sendMessage` (`0xc30e8c`) uses the new `GlobalKey` as the `ThreadKey` of a new message. A reply passes on the stored `ThreadKey`, which the bridge sets to the web list row's key.
- **Failures.** While Messages is open, the app repeats a failed request about once a second. `WebSession` therefore fails without contacting the portal when there are neither cookies nor a usable login.
- **Databases.** The app opens `credentials.db` and `hebe.db` with `sqflite`, so it shares Android's SQLite with the helper. `AppDatabase` still replaces the default error handler, which deletes a database that looks corrupt.

## Portal behavior
- **Two keys per message.** `apiGlobalKey` from `WiadomoscOdpowiedzPrzekaz` differs from the one in the folder list and in `WiadomoscSzczegoly`. Match the reply context by numeric `id` and mailbox. In a reply, `odpowiedziana` is the list row's key and `watekGlobalKey` is the reply context's key.
- **Missing list fields.** Folder rows have no body, thread key or sender mailbox key, and the portal does not say when a received message was read.
- **Reading.** GET `WiadomoscSzczegoly` does not mark a message as read. The PUT does.
- **Read counter.** `nieprzeczytanePrzeczytanePrzez` is unread, then read, as `x/y`.
- **Login page.** An expired session can end in HTTP 200 with login HTML, so a status check alone is not enough.
- **Rejected login.** The wording of the wrong-password page was never captured. A saved login is deleted only when a visible error mentions `hasł`. Any other returned login form, and any 4xx answer except 408 and 429, counts as a failure and is retried after a pause, three times at most.

## Approaches that failed
- **Reusing an app session.** The authenticated "Add access" page, its cookies, and opening Messages in that same WebView all ended at the login form. The app's bearer token was not sent to other addresses.
- **Keeping the login cookies.** Skipping the cookie clear after registration (`0xe7f284`) worked only until the session expired overnight. This is why the patch saves the login.

## Validation
- Verified current change (2026-12-22): `./gradlew test --no-daemon --rerun-tasks` without the archive passed synthetic coverage (archive cases skipped as expected); `EDUVULCAN_TEST_ARCHIVE=/absolute/path/to/original.xapk ./gradlew build generatePatchesList --no-daemon` passed 201 tests, including all 172 eduVULCAN tests with no archive skips, and generated the catalog with three default-enabled eduVULCAN patches for the single verified target. The focused archive suite passed 172/172.
- Composition and ELF coverage used eight exact states built from literal fixtures: 12 directed transitions, 15 ordered selections, 8 distinct digests, rejected reapplication and inside/outside single-byte mutations, unchanged bytes outside allowed ranges and untouched DEX hashes. Readelf confirmed RX `p_filesz`/`p_memsz` and `.text` `sh_size` of `0xb3e3a0` (original/premium), `0xb3e3c4` (web selector), and `0xb3e798` (refresh payload); R alone leaves the selector area zero, W after R skips resizing and R after W preserves selector bytes.
- Morphe Desktop 1.19.1 (`./scripts/setup-tools.sh` checksum verified) patched the complete original XAPK for all seven nonempty selections. Every extracted `libapp.so` matched its pinned hash; `webmsg/` and the `io.github.wunderwungiel.patches.eduvulcan.runtime.WebMessages` helper were present only with the web portal patch.
- Device gate A/B and current-change checks on SM-S931B (Android 17 / API 37, Polish, no subscription, configured portal account; test signing key kept outside Git) with data preserved: default PWR and WR outputs launched, rendered all three folders, and each accepted pull's mid-gesture screenshot showed the spinner and its after screenshot showed it settled; two completed pulls less than 60 s apart in every tab; drags away from the top on Received and Sent showed no indicator; two concurrent swipes produced one spinner and settled; after-pull pagination on Received loaded older rows; offline airplane-mode pull kept cached rows and settled, and a reconnect pull worked; background/resume, tab switch during sync, leaving to Start and returning, notifications, dashboard and compose screen completed without Dart/FATAL logcat errors; nine stress tab switches/fast pulls with `RUNNING_MODERATE`/`RUNNING_LOW` trims left the process alive and usable. R-only showed the original locked purchase screen and locked Messages tab.
- Pending/unavailable device checks for this change: request-level per-folder portal counts and proof that no other folder was fetched (not instrumented on device; one refresh cycle per gesture was observed and code tests pin one manual blocking run); an empty folder (current mailbox folders are non-empty and no data was changed); R-only on an authorized API account with a subscription (test account has none; original locked state was checked instead); a real request timeout and partial portal progress (not simulated); widget recheck (not placed on either current home page; prior validation recorded below).
- Earlier verified on a Samsung Galaxy S25 (API 37, no subscription, Polish) before the final refactoring and the later error-handling fixes: all three folders, contacts, composer, attachments, read, star, trash, delete and withdrawal; offline use, account switching, a rejected password and silent renewal after overnight expiry and after a reboot; the Messages widget in the background; no purchase prompts or locks.
- Still not verified: live sending and replies (synthetic tests only); push delivery and notification links; deletion of the saved login on logout or account removal; 2FA, consent and the portal's proof of work; messages moved on the web between syncs; recipient-side withdrawal; an enabled subscription, other languages, API 32 and a fresh install.

## Testing an update
EDUVULCAN_TEST_ARCHIVE=/absolute/path/to/original.xapk ./gradlew test --rerun-tasks
