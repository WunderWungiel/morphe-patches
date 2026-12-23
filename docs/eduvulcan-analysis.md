# eduVULCAN analysis

## Supported build
- Package: `pl.edu.vulcan.hebe.ce`, version `26.09.01 (G)` (version code `1037`), ARM64, Android 12L / API 32+, target SDK 36
- Original archive: APKPure XAPK with the base APK plus ARM64, hdpi, English and French splits, SHA-256 `51676ff5b4f52c48fc5d9a8d5888904b83c7f9575d5a2b5e8093e69d34ccad49`.
- `classes.dex` `6c47630a8656be6f5e2a1b17fdc1f1fe3e28632bb3c7bf59759f3d9d00b3dd60`; `classes2.dex` `9075412a8d65396d0e28556affcb21a34fa45289c87ebc9490da62d21b5f499a`.
- `lib/arm64-v8a/libapp.so` uses Dart 3.14.0 AOT with compressed pointers and snapshot `6b959e9909a17b8e29b0663a6d99e646`.

RX `p_filesz`, `p_memsz` and `.text` `sh_size` share the size below in every patch order.

| Selection | Size | libapp.so SHA-256 |
| --- | --- | --- |
| Original | `0xb3e3a0` | `c64f7c56544fc1f908e21924c6db69b673315a0aeabdaf74892832e05d8bf364` |
| Premium | `0xb3e3a0` | `b88c0dc720942a5fd024831bb2a700eb9b2a3fbb11267e1adc2adb6b326e24c1` |
| Web portal | `0xb3e3c4` | `7e45e51bdf5b5767b928db4a2a8aa9e22197004faf5ca8fca04005de547be8ae` |
| Premium + web portal | `0xb3e3c4` | `6e108a734c0a783782488a840aca70ef504c4a1a86d5a8d1cbbb89f5ba77f26f` |
| Refresh | `0xb3f8b0` | `402dbc69e1fd99b14cda9ebfb1e896c19936dd7056328fd14cad5f270a9fbb3d` |
| Premium + refresh | `0xb3f8b0` | `b88b7c6e0a34d8eb58d27da3ced7db0870db2d4af1b0e0fa5327bf1228a9f315` |
| Web portal + refresh | `0xb3f8b0` | `705bff7c7f98806a1f13e34ec5817a8a36df3ffdf1dd7b20d7b07e1d7ebda43f` |
| All three | `0xb3f8b0` | `41ba6fb4c1912ba0c02ec1a71b5119a7d5faa5892dbd4d6cfba05508f2aab4cd` |

## Patches

All three are independent and selected by default.

- **Unlock premium** changes local entitlement checks and removes purchase prompts.
- **Load messages from the web portal** requires a saved portal login to use Messages without a subscription.
- **Add pull-to-refresh** uses Flutter’s `RefreshIndicator` to refresh Messages, the regular Attendance week/month/year layouts, School announcements, Grades, Homework, Exams, Praises/remarks, Calendar and the lesson plan through the app’s existing synchronization paths.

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
| Shared ELF sizes | `0xd0`, `0xd8`, `0x12a02f8` | Refresh preserves the selector slot. Installing the web portal after refresh requires no further growth. |
| Deleted list sender | `0xe40164` | `_MessageItemContent.build`. Not a gate: Deleted shows the sender instead of the recipients. |

| `RefreshEdits` | Address / range | Effect |
| --- | --- | --- |
| `Messages refresh options` | `0x87c95c` | Sets force on the freshly built default options only for the marked manual caller at `0xb87c7c` |
| `Shared refresh completion` | `0xb3fdb8–0xb3fdc4` | Marked `RefreshIndicator` callbacks get `_Future.catchError` with `FutureExtensions._ignore`; normal completion and other indicators are unchanged |
| `Messages refresh reload` | `0xb87a34` | Detects caller PC `0xe464d4`, saves the selected folder/state and enters the marked blocking path; other callers replay original code |
| `Messages refresh limit` | `0xb87b60` | Forces the marked manual reload to offset zero while preserving limit calculation and arguments |
| `Messages refresh resume` | `0xb87c6c` | After the worker await distinguishes dataset/worker/null phases, keeps the dataset at `-0x18`, and validates state/lifecycle |
| `Messages refresh sync` | `0xb87c78` | Routes only the marked manual path to `blocking`; ordinary reloads use the original `Data.synchronize` |
| `Messages refresh rows` | `0xb87cc0` | After the local await drops stale, closed-cubit or null results before emitting; normal copy path resumes at `0xb87cc4` |
| `Messages refresh empty` | `0xe41b14` | Routes the empty-list branch through the shared RefreshIndicator wrapper without losing the localized empty child |
| `Messages refresh fallback` | `0xe41ba4` | Routes the fallback SizedBox through the same wrapper; scrollable physics set to `AlwaysScrollableScrollPhysics` |
| `Messages refresh allocation` | `0xe41c14` | Keep the original `ListView` allocation and use its return address for the shared wrapper |
| `Messages refresh populated` | `0xe41c40` | Sets the populated list physics and keeps the original constructor and Expanded layout |
| `Shared refresh callback` | `0xe46448` | Recognize our closures by the type argument in their Context and preserve Timeline’s throttler for ordinary callbacks |
| `Shared refresh invoke` | `0xe464d0` | Dispatch lookup, Messages reload or a school pull through the mapped call site |
| Pull-to-refresh payload | `0x129e3c4–0x129f8b0` | 5,356 bytes, 1,872 left before the bound. Keep the preceding 36 bytes for the web portal selector |

| `SchoolRefreshEdits` | Hook sites | Effect |
| --- | --- | --- |
| Week portrait | `0xc0fc48`, `0xc106a8`, `0xc113ec` | Wrap the vacation, loaded and loading scroll views inside the Scaffold. Keep the floating action button and horizontal date controls |
| Week landscape | `0xdcf65c`, `0xdcf6b4`, `0xdd0638`, `0xdd0690`, `0xdd193c`, `0xdd1994` | Wrap the finished CustomScrollView at the builder epilogue, reusing its allocator’s return address |
| Month | `0xdc85c0`, `0xdc85d8`, `0xdc85f8`, `0xdc8600`, `0xd673b8` | Give empty content a scroll view and the populated list always-scrollable physics |
| Year portrait | `0xbc6bc0`, `0xbc6bc8`, `0xdd7d64`, `0xdd7d80`, `0xdd7dc4` | Wrap the outer list widget. Make short Padding scrollable and set populated list physics |
| Year landscape | `0xdd6ea8`, `0xdd6f08`, `0xdd7248`, `0xdd7280` | Wrap either the short CustomScrollView or full SingleChildScrollView |
| School announcements | `0xc37c24`, `0xc37c28`, `0xc37c3c` | Build the indicator before Screen and pass it as the body. Preserve the existing provider and cubit |
| Account sync | `0xcf4d78`, `0xcf4e10` | Resolve the captured cubit's domain, then validate the pull before dispatching its local reload |
| Grades tabs | `0xd76348` | Wrap each actual `TabBarView` child in a `RefreshIndicator`; keep unavailable diagnostic tabs absent and preserve the original closure context and `NestedScrollView` continuation |
| Grades list | `0xe1d8c0`, `0xe1d8c4` | Wrap the subject `ListView` before allocating `Screen`; resume the original Screen construction with the wrapped body |
| Grades diagnostic physics | `0xe19acc` | Give the diagnostic populated `SingleChildScrollView` always-scrollable physics |
| Notes tabs | `0xe44864` | Wrap both `_NotesTabContent` children in `RefreshIndicator`; preserve the `DefaultTabController`, `Column` and category order |
| Notes empty and populated tabs | `0xe44b58`, `0xe44b94` | Make an empty category a viewport-sized vertical scrollable and give the populated `ListView` always-scrollable physics |
| Homework portrait empty and populated | `0xe3443c`, `0xe34484`, `0xe34488` | Wrap the empty branch in an `Expanded` viewport with a viewport-sized scrollable, and wrap the populated list with always-scrollable physics while preserving the date selector and callbacks |
| Homework landscape | `0xd76d64`, `0xd76ed4` | Wrap the existing always-scrollable `CustomScrollView` before `Screen`. The cubit comes from a callback inside the body |
| Exams portrait | `0xd6f070`, `0xd6f1c0` | Make the outer `SingleChildScrollView` always-scrollable and wrap it before `Screen`. The cubit comes from a callback inside the body |
| Exams landscape | `0xc29248`, `0xc293a8` | Wrap the existing always-scrollable `CustomScrollView` before `Screen`. The `BuildContext` comes from a callback inside the body |
| Calendar week switcher | `0xd8fee4`, `0xd8fee8` | Put the day-name strip in its own always-scrollable view. This is where a pull starts |
| Calendar screen | `0xd90018`, `0xd900b4` | Wrap the screen’s `Column`. The `BuildContext` comes from the `onHorizontalDragEnd` callback inside it, because the app reuses the build Context’s frame slot at `0xd8ffb8` |
| Calendar reload | `0xd8e200`, `0xd8e204`, `0xd8e210` | For a pull, `TimetableCubit.warmup` waits for `_refresh`, then for `warmupSpan` |
| Calendar range sync | `0xd9072c`, `0xd907b0`, `0xd9080c`, `0xd90810` | For that call only, `_refresh` uses forced options without callbacks, runs `Data.synchronizeBlocking` and returns its Future |
| Lesson plan portrait | `0xe50710`, `0xe5078c`, `0xe50838`, `0xe50854`, `0xe521a0`, `0xe521bc`, `0xe521e4`, `0xe52258` | In both tabs wrap the populated list, the empty message and the vacation placeholder. Give the last two a scroll view and the list always-scrollable physics |
| Lesson plan landscape | `0xb9e548`, `0xb9e54c` | Wrap the existing always-scrollable `CustomScrollView` before `Screen`. The `BuildContext` comes from the State that registered the tab controller’s first listener |
| Week and Year returns | `0xf5f5d0`, `0xf5f618`, `0xf5f624` | Return the Future only to the manual caller at `0xcf4e18`. Preserve the non-HebeCE null return |

- **Dart constants.** `x22` holds null, true is `x22+0x20` and false is `x22+0x30`.
- **Push notifications.** `HebeDomainCallback.onSync` checks premium at `0x11fa6e8` before registering every notification category. Only the premium patch changes the shared predicate.

### School refresh lifecycle

The Polish routes are Frekwencja (regular Attendance) and Informacje (`school_announcements`). Ogłoszenia (`announcements`), Statistics and kindergarten layouts are separate. Wrap only the vertical scrollable within a tab. Keep Flutter’s default gesture handling. SingleChildScrollView stores physics at `0x1f`, while ListView and CustomScrollView use `0x1b`.

Every indicator uses one stage machine, `wrapper` in `eduvulcan-refresh.S`. It performs one allocation at a time and returns through a call site of the original function. Only the slots in that site’s stack map survive an allocation, and a stale reference left in one breaks the collector. The Homework landscape and Exams frames no longer track the cubit or `BuildContext` where the wrapper starts, so those come from a callback captured inside the finished body.

The callback reuses Timeline’s closure, whose Context holds a widget first. Ours hold the cubit’s `TypeArguments` (class 48) and then the pull target. A target below class 4560 is the cubit itself. Otherwise it is a `BuildContext`, and the type argument selects the provider. The type arguments are in the object pool: Messages `0x3e248`, Week `0x40820`, Month `0x5ccb8`, Year `0x40830`, announcements `0x3dad8`, Grades `0x3bbe8`, `0x3bbf8`, `0x3e488` and `0x3c1e0`, Notes `0x40d18`, Homework `0x3e400`, Exams `0x3e6d0`, Calendar `0x3d320` and lesson plan `0x3def8`.

A school pull keeps the cubit, state and selected account in a fresh Dart Context (class 30), so nothing in the reused closure changes between pulls. It reuses `SchoolAnnouncementCubit.forceRefresh` at `0xcf4d30`. All four cubits inherit the same domain lookup. The method constructs a single-domain list and forced options, then awaits `DataSynchronizationComponent.synchronize` at `0xcf4e0c`. This can update other datasets in the selected account. Passing no domains would enumerate all synchronizable domains.

Before the second await, discard the reload if the account or state changed or the controller is unavailable or closed. Dispatch by build-specific class ID to Year (4546), Week (4547), Month (4550), announcements (4492), Grades partial (4509), Grades summary (4508), Grades diagnostic (4512), Grades list (4510) or Notes (4498). The original announcements receiver bypasses the snapshot checks. Week keeps its stock `synchronize: false` event path. Its local `getAttendances` alone only queues WorkBus work. The original second await at `0xcf4e20` covers the local reload. The marked callback handles errors through the shared completion hook.

Grades and Notes use the same account-scoped sync. The Grades tabs also look up `GradesCubit` (`0x3bbd8`) and add it and its selected `Period` to the snapshot. `validatePull` compares that period with the current one and with the visible tab’s, which rejects a completion after a semester change. Grades reloads use the existing cubit paths (`getData`, `getSummaryGrades`, `getDiagnosticGrades`, `getGrades`) with their default period/subject state. Notes reload uses `getNotes` with the cubit's existing `markAsRead` value; category order and the tab controller are untouched. The diagnostic tab was absent on the baseline profile; its populated scrollable physics is hooked, while its empty and loading early returns remain non-scrollable and are an explicit coverage gap.

Homework and Exams use the same account-scoped sync and snapshot path. Class IDs 4506 and 4515 dispatch to `getWeekHomework` and `getWeekExams`; Homework omits the named date so the reload follows the snapshot state date, while Exams passes `state.selectedDate`. The snapshot account, state and controller checks reject a stale completion after switching weeks or accounts. The selected week comes from the existing state, so month and year boundaries use the app's own week bounds. Homework portrait wraps an empty page in an `Expanded` viewport around a viewport-sized scrollable and gives the populated list always-scrollable physics; Exams portrait gives its outer `SingleChildScrollView` always-scrollable physics; both landscape `CustomScrollView`s already have it.

### Calendar sync window

The account-scoped sync is not enough for timetables. `HebeDataSync._getDataset` (`0x120c44c`) fetches Monday plus five days for weeks −7, 0 and +7 days only (the array at `0x120c504`). Changing the selected week calls `_refresh` for it (`0xd906cc`), which queues a sync without waiting.

A Calendar pull therefore runs the account sync, then `warmup` (class 4486, with the config from `TimetableConfigCubit`’s state). The state itself is a smaller object: passing it makes `warmup` read a day count beyond its end. `warmup` computes the visible span. Its hooks keep cubit, start and end in a Context at `-0x10`, wait for the blocking `_refresh`, then reload through `warmupSpan`. `_refresh` recognises the pull by return address `0xd8e210` and marks it with a fourth Context slot. Other callers keep the stock path. `TimetableConfigCubit` is looked up with `0x3d2e0`.

### Lesson plan sync

`PlanCubit` (class 4494) shows one selected day in both tabs and orientations. Its own reloads (`getLessonPlan` at `0xba0450`, `getSubstitutions` at `0xb9f548`) queue a sync and return the cached rows, and the account sync covers only the three weeks above. A lesson plan pull therefore has three awaits:

1. The account sync, as on the other screens.
2. The Calendar's `_refresh` at `0xd906f8` for the selected day. It works on `PlanCubit` because both classes keep the same `TimetableComponent` at `0x2b`. `_refresh` recognises this caller by return address `0xcf4e10`.
3. The local reload of the visible tab, chosen by the state's tab index at `0xb`. Switching tabs reloads the other one anyway.

`forceRefresh` has only two awaits, so the second step returns to the first one's resume point `0xcf4e10`, whose map keeps the snapshot. The phase is a Smi at `0x1b` of the snapshot. Every return is validated again.

The sync itself re-emits the plan state, so state identity cannot detect a change here. The snapshot keeps the `selectedDate` object instead. Each re-emission copies that reference, and choosing a day replaces it. `getLessonPlan` and `getSubstitutions` also compare the date before they emit.

In landscape only −8 and −0x18 are tracked at `0xb9e54c`, and −0x18 holds the title. The wrapper parks the title in the scroll view's `restorationId` (`0x4b`), which the app leaves null, and clears that field afterwards.

## Disassembly
Blutter commit `fe935fd003462a8e124b99e0c5a5aef5a28de5fc` supports this snapshot. It reports one harmless analysis error near `0x8d3e98`. Search the generated assembly by address and inspect the object pool in `pp.txt`.

### Rebuild the refresh hooks

From the repository root with Android NDK LLVM 21 on PATH, run the following for analysis only.

```bash
work="$(mktemp -d)"
clang --target=aarch64-linux-android32 -c docs/eduvulcan-refresh.S -o "$work/refresh.o"
ld.lld -T docs/eduvulcan-refresh.ld "$work/refresh.o" -o "$work/refresh.elf"
llvm-readelf -r "$work/refresh.elf"
llvm-objdump -d "$work/refresh.elf"
llvm-objcopy --dump-section .payload="$work/payload.bin" "$work/refresh.elf" "$work/copy.elf"
```

Expect no relocations. Compare each section with `RefreshEdits` and `SchoolRefreshEdits` using its linker address. Use PC-relative `adrp` and `add` for mapped return addresses. A relocation-free file can still contain invalid absolute addresses. Keep the payload frameless and free of calls and safepoints. Preserve Dart SP (x15), FP (x29), LR (x30), pool (x27), heap (x28), thread (x26) and null (x22). Check caller PCs before suspension.

In Blutter after `app.LoadInfo()`, use `ReversePc::FindStackMap` at each relocated return PC. Resolve the entry with `CompressedStackMaps` at PC minus code start. Read `IsObject(i)` from FP−8 downwards. Unlisted outgoing argument slots are tagged.

| Return PC | Relevant FP offsets |
| --- | --- |
| `e41c1c` | −8 and −0x18 tracked, −0x28 untracked |
| `e41c40`, `e41c4c` | −0x20 tracked |
| `e464d4`, `e464e0` | −0x10 tracked |
| `b87c60` | −0x18 untracked |
| `b87c6c`, `b87c7c` | −0x18 and −0x20 tracked |
| `b87cb4`, `b87cc0` | −0x20 tracked |
| `87c958` | −0x28 tracked |
| `b3fdc0` | −8 untracked, two tagged outgoing slots |
| `c0fc50`, `c106b0`, `c113f4` | −0x10, −8 and −8 respectively tracked, −0x28 raw |
| `dcf65c`, `dd0638`, `dd193c`, `dd7d64` | −8 tracked, −0x10 raw |
| `c37c28` | −8 and −0x10 tracked, −0x18 raw |
| `e34488` | −8 (child) tracked; callback and stage in tagged argument slots |
| `d76d64` | 7 spill slots, −8, −0x10 and −0x18 tracked |
| `d6f070` | 10 spill slots, −8, −0x10, −0x18, −0x20, −0x28 and −0x30 tracked |
| `c29248` | 7 spill slots, −8, −0x18, −0x20 and −0x28 tracked |
| `bc6bc0`, `dc85c0`, `dc85f8`, `dd6ea8`, `dd7248` | Consumed tagged builder arguments at +0x10, +0x18 and +0x20 hold child, callback and Smi stage |
| `cf4e10` | −0x10 holds the original cubit or the pull snapshot |
| `d8e204` | Only −8 tracked. The three pushed arguments are tagged outgoing slots |
| `d8e210` | −8 and −0x10 tracked |
| `d907b0` | −8, −0x10 and −0x28 tracked |
| `d907f8` | −8, −0x10 and −0x18 tracked |
| `d90810` | Only −8 tracked. The options object is read from the outgoing slot |
| `e50838`, `e521a0` | −8 and −0x10 tracked. The builder arguments at +0x10, +0x18 and +0x20 hold child, callback and stage |
| `b9e54c` | −8 and −0x18 tracked, −0x10 raw |
| `d8fee8` | −8, −0x10, −0x20, −0x28 and −0x30 tracked |
| `d90018` | −8 to −0x20 tracked, −0x30 raw |

## App behavior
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

- **Automated checks** cover hook bytes and branch destinations. Archive tests verify the original DEX hashes, all native patch orders, ELF sizes, unrelated bytes and rejection of modified inputs. These tests do not execute Dart.
- **Emulation.** ARM64 emulation at two image bases runs the original code around the wrapper hooks and the pull path of every screen. Each modelled allocation and provider lookup moves all objects, updates only what the app’s own stack map tracks and invalidates the rest. It covers all 35 builder branches, two consecutive pulls for each of the 17 pull types, every stale-pull check, `warmup` and `_refresh`. It does not run Flutter, the real collector or the network.
- **Calendar on a device.** Builds up to 2026-12-23 crashed on every Calendar pull. The abort (`code_descriptors.cc: 825`, called from `0xe464d0`) came from a provider lookup on a `GestureDetector` field: the hook read a frame slot that the app had just reused. The emulator missed it because its test filled that slot by hand. The Calendar scenario now runs the app’s own code from the week switcher to the finished `Column`. Behind it, `warmup` also received the config cubit’s state instead of its config. The fixed payload was checked on a Galaxy S25 on 2026-12-23: repeated portrait pulls on Calendar (both tabs, a week in November), Exams, Homework and Attendance Week. On short pages a pull has to start on the content, because the blank area below it is outside the scroll view.
- **Device matrix (2026-12-23).** The all-patches build at the hash above ran on a Galaxy S25 (API 37, two registers) with scripted straight and diagonal drags and screen recordings. The process never restarted and the crash log stayed empty.

| Screen | Checked on the device |
| --- | --- |
| Messages | Pulls in Received, Sent and Deleted; folder change during a pull; an unread message stayed unread |
| Attendance, week | Populated and holiday pages, drift to both sides, day change during a pull, sideways swipe to the next tab, landscape |
| Grades | Current, summary, empty semester and subject list; semester change and register switch during a pull; tab swipe |
| Praises and remarks | Both categories, swipe between them, drift |
| School announcements | Empty list only, drift |
| Homework | Empty and populated weeks, week change during a pull (between empty weeks), a week across two months, landscape |
| Exams | Empty and populated weeks, week change during a pull, a week across two months, landscape (empty) |
| Calendar | Week tab, pull from the day names, app sent to the background and reopened during a pull. The app keeps this screen in portrait |
| Lesson plan | Both tabs, tab change and rotation during a pull, landscape, overlapping pulls (one indicator), an empty day six weeks back |
| Dashboard, Timeline | Own indicators still work. Timeline’s settles at once, as expected from its throttle |

  A second completed pull within 60 seconds in the same view was seen on Attendance, Grades, School announcements, Homework and the lesson plan.
- **Not verified on a device.** Attendance month and year and the diagnostic grades tab, which neither register offers (the patch description therefore names only the Attendance week); offline pulls, timeouts and retry on the school screens; a controlled server change; sync counts; populated school announcements; an empty praises or remarks category; editing homework completion or a justification during a pull; the locked Messages state and the mobile Messages backend on this payload; real-finger drags and five repeats per direction.
- **Short pages.** On holiday Attendance, Exams and empty Homework pages the area below the content does not start a pull. Start on the text. School announcements accept a pull below the text.
- **Earlier checks** included Unicorn simulations at two image bases with moved references. Morphe Desktop 1.19.1 produced the expected native hashes for all seven selections. Only web portal builds included `webmsg/` and the Java helper.
- **Galaxy S25** (API 37, Polish, no subscription) with the web portal and refresh, with and without Premium, showed the spinner settling in all folders on repeated pulls under 60 seconds apart. Overlapping swipes showed one spinner. Pagination, offline cache, reconnect, tab switches, backgrounding and memory pressure passed. Refresh alone preserved the locked screen.
- **Earlier device checks** before runtime refactoring covered contacts, composer, attachments, read, star, trash, delete, withdrawal, account switching, rejected passwords, overnight renewal, reboot and the background widget.
- **Still unverified** are request counts and folder isolation, empty folders, timeouts, partial progress, the current widget, subscribed accounts, live sending and replies, push delivery and links, saved login removal, 2FA, consent, proof of work, folder moves, recipient-side withdrawal, other languages, API 32 and fresh installs.

## Testing an update

```bash
EDUVULCAN_TEST_ARCHIVE=/absolute/path/to/original.xapk ./gradlew build generatePatchesList --no-daemon
```
