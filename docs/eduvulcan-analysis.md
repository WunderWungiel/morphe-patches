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
| Refresh | `0xb3eb64` | `daf920f5a4101f1c2c5deba88bd657f4c0cf62ba9952562037c897a553912c3d` |
| Premium + refresh | `0xb3eb64` | `78a5f8b6a51899d0d6e0411094343a3ddc11990e5df2b1e24510b0b63d204c9d` |
| Web portal + refresh | `0xb3eb64` | `ebdd47293b013834f62af19d733ffed904e36e7eb5808be69b0f6aa73577244d` |
| All three | `0xb3eb64` | `561d2d64884118e39f09d785567d99c02de3bd12d444b76432e8cc17a9d7d7be` |

## Patches

All three are independent and selected by default.

- **Unlock premium** changes local entitlement checks and removes purchase prompts.
- **Load messages from the web portal** requires a saved portal login to use Messages without a subscription.
- **Add pull-to-refresh** uses Flutter’s `RefreshIndicator` to refresh the selected Messages folder through the active backend. It retains cached rows on failure.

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
| `Messages refresh callback` | `0xe46448` | After `InitAsync`, reads canonical true (`MessagesCubit`) or false (`AttendancesWeekCubit`) marker contexts; ordinary timeline path still runs its throttler |
| `Messages refresh invoke` | `0xe464d0` | Tail-dispatches the original timeline throttle, cubit read and week refresh; normal callback awaits the original future |
| `Attendance week vacation wrapper` | `0xc0fc48` | 12 bytes: routes `SingleChildScrollView` initialization through the shared wrapper in the vacation branch |
| `Attendance week loaded wrapper` | `0xc106a8` | 12 bytes: same wrapper for the loaded branch, preserving the FAB slot at `-0x20` |
| `Attendance week loading wrapper` | `0xc113ec` | 12 bytes: same wrapper for the loading branch |
| `Attendance week refresh force` | `0xf5f5b4` | Stores canonical true so the manual reload sets `force: true` |
| `Attendance week refresh return` | `0xf5f5d0` | Skips clearing `x0`, returning the `getAttendances` Future from `onRefresh` |
| `Messages refresh payload` | `0x129e3c4–0x129eb64` | 1952 bytes of linked ARM64 hooks, allocation stages, phase checks, stale-state validation and the Attendance week wrapper/callback path; 36 bytes at `0x129e3a0` stay zero unless the web selector is present |

- **Dart constants.** `x22` holds null, true is `x22+0x20` and false is `x22+0x30`.
- **Left alone on purpose.** `HebeDomainCallback.onSync` checks premium at `0x11fa6e8` before `push-configure`. That request registers every notification category, not only Messages. The messages patch does not touch the check, but the premium patch opens it through the shared predicate.

## School pull-to-refresh baseline (Task 1)

### Baseline checks

- Verified `EDUVULCAN_TEST_ARCHIVE=/home/wunderwungiel/Downloads/eduVULCAN_26.09.01+(G)_APKPure.xapk`; SHA-256 `51676ff5b4f52c48fc5d9a8d5888904b83c7f9575d5a2b5e8093e69d34ccad49` matches the original analysis.
- `manifest.json`: `pl.edu.vulcan.hebe.ce`, version `26.09.01 (G)`, version code `1037`, min SDK `32`, target SDK `36`, splits `base`, `config.arm64_v8a`, `config.en`, `config.fr`, `config.hdpi`.
- Extracted `lib/arm64-v8a/libapp.so` SHA-256 `c64f7c56544fc1f908e21924c6db69b673315a0aeabdaf74892832e05d8bf364` matches the original profile.
- `java -version`: OpenJDK `27.0.1.1` (2026-11-17).
- `EDUVULCAN_TEST_ARCHIVE=... ./gradlew :patches:test --tests 'io.github.wunderwungiel.patches.eduvulcan.*' --no-daemon`: 174 tests, 0 skipped, 0 failures; `EduVulcanArchiveTest > integration - the build profile matches the original archive()` ran and passed. No baseline failure to record.
- Blutter output used for the trace is `/tmp/tmp.7MB4PgAMvK/out/asm` (Blutter commit `fe935fd`); the analysis document's old `.work/eduvulcan-baseline/` path is absent in this checkout.

### Route and label map

Labels below are from the build's `LocaleKeys::t` branches; the visible route and Polish/English labels still need the on-device confirmation checked in Task 1's device item.

| Target | Route path(s) | Base screen / widget | Visible title (PL / EN) | Cubit(s) |
| --- | --- | --- | --- | --- |
| Messages (existing) | `messages` | `MessagesBaseScreen`, `MessagesScreen` | Wiadomości / Messages | `MessagesCubit` (unchanged; existing `RefreshEdits`) |
| School announcements | `school_announcements` | `SchoolAnnouncementBaseScreen` → `SchoolAnnouncementScreen` | Informacje / School announcements | `SchoolAnnouncementCubit` |
| Separate announcements route (out of scope) | `announcements` | `AnnouncementsBaseScreen` → `AnnouncementsList` | Ogłoszenia / Announcements | `AnnouncementsCubit` → `AnnouncementComponent.getAll` |
| Attendance | `attendances` | `AttendancesBaseScreen` → `AttendancesPortraitScreen` / `AttendancesLandscapeScreen`; tabs Week, Month, Year, Statistics, Subjects | Frekwencja / Attendance; Tydzień / Week, Miesiąc / Month, Rok / Year, Statystyki / Statistics, Przedmioty / Subjects | `AttendancesWeekCubit`, `AttendancesMonthCubit`, `AttendancesYearCubit` (and out-of-scope stats/kindergarten cubits) |
| Grades | `grades` | `GradesBaseScreen` → `GradesScreen` | Oceny / Grades | `GradesPartialCubit`, `GradesListCubit`, `GradesSummaryCubit`, `GradesDiagnosticCubit` (plus `GradesCubit` for periods) |
| Homework | `homework` | `HomeworkScreen` → `HomeworkPortraitScreen` / `HomeworkLandscapeScreen` | Zadania domowe / Homework | `HomeworkCubit` |
| Exams | `exams` | `ExamsScreen` → `ExamsPortraitScreen` / `ExamsLandscapeScreen` | Sprawdziany / Tests | `ExamsCubit` |
| Praises and remarks | `notes` | `NotesBaseScreen` → `NotesList` | Pochwały i uwagi / Behaviour notes; tabs Pochwały / Praises and Uwagi / Remarks | `NotesCubit` |
| Calendar | `timetable` | `TimetableScreen` → `TimetablePortraitScreen` (no separate landscape screen class found) | Kalendarz / Calendar; tabs Dzień / Day and Tydzień / Week | `TimetableCubit`, `TimetableConfigCubit`, `TimetableCache` |
| Lesson plan | `lessons` (separate `lessons_extra` and `lessons_planned` routes exist) | `LessonPlanScreen` → `LessonPlanPortraitScreen` / `LessonPlanLandscapeScreen` | Plan lekcji / Schedule; tabs Plan / Schedule and Zastępstwa / Substitutions | `PlanCubit` |

Grades tabs include current grades (`Oceny bieżące / Current grades`), diagnostic grades (`Oceny diagnostyczne / Diagnostic grades`), and conditional summary labels (`Oceny śródroczne / Summary grades`, `Oceny roczne / Final assessment`, `Egzaminy semestralne / Midterm`); confirm which tabs the test account exposes on-device. Attendance statistics and kindergarten variants are outside the initial target.

### Screen and scroll structure

No target school screen has a stock `RefreshIndicator`; the only stock refresh indicators found in the build are Timeline and Dashboard. `EmptyResultInfo` is a `SliverToBoxAdapter` when its `sliver` flag is true and a plain centered `Padding`/`Text` otherwise.

| Screen | Layout / tabs | Vertical scrollable, controller, physics | Ancestors / neighbours | Empty and short-content branch |
| --- | --- | --- | --- | --- |
| School announcements | Single `BlocBuilder<SchoolAnnouncementCubit, SchoolAnnouncementState>` body | `CustomScrollView` at `0xe597d0`, vertical, `AlwaysScrollableScrollPhysics`, no explicit controller | Body of `Screen`; slivers are `SliverList` via `SliverChildSeparatedBuilderDelegate` | Empty state returns `EmptyResultInfo(sliver: true)` with "Brak nowych informacji / No school announcements"; remains scrollable |
| Attendance week, portrait | Outer `AttendancesPortraitScreen` `TabBarView` at `0xc0f700` (Week/Month/Year/Statistics/Subjects tabs, default paging physics); inner `AttendancesWeekPortraitScreen` state branches | Three branch `SingleChildScrollView`s, vertical, default physics, no explicit controller: `0xc0fc08` (loaded body), `0xc10668` (alternate loaded/vacation branch), `0xc113ac` (empty). Inside loaded body, `AttendancesList` `ListView.separated` at `0xdd337c` and `AttendancesSlotList` `ListView.builder` at `0xdd4a04` use `NeverScrollableScrollPhysics` | Column contains `WeekSwitcherPro`, conditional `_SelectAllButton`, legend/list; FAB on `Scaffold`; outer TabBarView owns horizontal tab swipe | Empty branch is a Column inside `SingleChildScrollView` with "Brak frekwencji / No attendances"; loaded body itself is the vertical scroller, while inner list/slot lists never scroll |
| Attendance week, landscape | Outer `AttendancesLandscapeScreen` `TabBarView` at `0xc0f2f4` (same tabs, default paging physics); inner `AttendancesWeekLandscapeScreen` branches | Three branch `CustomScrollView`s at `0xdcf658`, `0xdd0634`, `0xdd1938`, all vertical with `AlwaysScrollableScrollPhysics`, no explicit controller | Header/date columns are CustomScrollView slivers; outer TabBarView owns horizontal tab swipe | Empty/vacation branches also use the AlwaysScrollable `CustomScrollView` |
| Attendance month | `AttendancesMonthBaseScreen` provides `AttendancesMonthCubit` and calls `getAttendances()` in its provider factory; `AttendancesMonthScreen` is a BlocBuilder | Populated branch `AttendancesMonthList` (HookWidget) uses `useScrollController()` at `0xd6708c` and a vertical `ListView.builder` at `0xd67390`, default physics; controller also drives `animateTo` at `0xd677cc` | Screen body inside outer attendance TabBarView; no inner tab bar | Empty state returns plain `EmptyResultInfo` ("Brak danych / No data") with no scrollable ancestor inside the page |
| Attendance year, portrait | `AttendancesYearPortraitScreen` calls `getAttendanceSummary()` during build, then BlocBuilder → `AttendancesYearPortraitList` | `AttendancesYearPortraitList` builds a Column with summary/legend items and vertical `ListView` at `0xdd7da8`, default physics, no explicit controller | Outer attendance TabBarView page; no inner tab bar | No explicit empty text branch found; filtered list is passed to the ListView, so short/empty content needs device confirmation |
| Attendance year, landscape | `AttendancesYearLandscapeScreen` BlocBuilder | Branch at `0xdd6ea4` builds vertical `CustomScrollView` with `AlwaysScrollableScrollPhysics`; main branch wraps content in a vertical `SingleChildScrollView` at `0xdd7244`, default physics | Outer attendance TabBarView page; no explicit controller | "Brak danych / No data" branch builds `EmptyResultInfo` inside the AlwaysScrollable `CustomScrollView`; verify the >=12-row main branch layout on-device |
| Grades current / partial | `GradesScreen` uses `useTabController` and a `NestedScrollView` with header slivers; `GradesTabs` owns a `TabBar`; `TabBarView` at `0xd7630c` (default horizontal paging) wraps the tab pages; `GradesPartialScreen` is the current-grades tab | `GradesPartialScreen` has vertical `CustomScrollView` at `0xe2de68` with `AlwaysScrollableScrollPhysics`; sticky slivers for average options and labels; `GradesPartialList` inserts per-subject `GradesListCubit` providers and `SliverList`s | Per-tab vertical scroll lives inside the `NestedScrollView`/`TabBarView`; horizontal tab swipe depends on the TabBarView | `GradesPartialList` returns `EmptyResultInfo` for no data; inner `GradesList` uses a `ListView.separated` at `0xe1c250` with `NeverScrollableScrollPhysics`; expansion lists are slivers |
| Grades list / details | `GradesListBaseScreen` provides `GradesListCubit`; `GradesListScreen` BlocBuilder | Outer `GradesListScreen` uses vertical `ListView` at `0xe1d8a8`/`0xe1d8bc` with default physics; nested `GradesList` ListView at `0xe1c250` is `NeverScrollableScrollPhysics` | Opened as a details/list screen; no tabs | Empty/no-rows branch not separately found; verify on-device |
| Grades summary | `GradesSummaryScreen` BlocBuilder | Vertical `CustomScrollView` at `0xe30338` with `AlwaysScrollableScrollPhysics`; sticky header slivers and `GradesSummaryList` slivers | Summary tab inside Grades `NestedScrollView`/`TabBarView` | Empty summary returns `EmptyResultInfo(sliver: true)` with "Brak danych / No data"; remains scrollable |
| Grades diagnostic | `GradesDiagnosticScreen` BlocBuilder | Main details area has `Expanded` + vertical `SingleChildScrollView` at `0xe19a88` (default physics); `DiagnosticGradeSelector` has its own `CustomScrollView` at `0xe19f1c` with `NeverScrollableScrollPhysics` | Diagnostic tab inside Grades `NestedScrollView`/`TabBarView` | Empty list returns plain `EmptyResultInfo` ("Brak ocen diagnostycznych / No diagnostic grades"), not a scrollable surface by itself |
| Homework portrait | `HomeworkScreen` OrientationBuilder selects `HomeworkPortraitScreen`; portrait body has `WeekSwitcherPro` + `HomeworkScreenPortraitList` BlocBuilder | Populated branch: vertical `ListView.builder` at `0xe34460` inside an `Expanded`, default physics, no explicit controller | Screen body inside `HomeworkScreen`; no tabs | Empty branch returns a `Center` + `Text` ("Brak zadań domowych / No homework") inside the list area, not a scrollable; short list has default physics |
| Homework landscape | `HomeworkLandscapeScreen` HookWidget | Vertical `CustomScrollView` at `0xd76e70` with `AlwaysScrollableScrollPhysics`; `UniversalAgenda` supplies slivers/header | Screen body inside `HomeworkScreen`; no tabs | Agenda handles empty content; AlwaysScrollable covers empty/short if preserved |
| Exams portrait | `ExamsScreen` OrientationBuilder selects `ExamsPortraitScreen`; body has `WeekSwitcherPro` + `ExamsScreenPortraitList` | Outer vertical `SingleChildScrollView` at `0xd6f17c`, default physics, no explicit controller; inner `ExamsScreenPortraitList` `ListView.builder` at `0xe18264` uses `NeverScrollableScrollPhysics` and `shrinkWrap: true` | Screen body inside `ExamsScreen`; no tabs | Empty branch returns plain `EmptyResultInfo` ("Brak danych / No data") inside the outer SingleChildScrollView; empty/short content may not drag without AlwaysScrollable |
| Exams landscape | `ExamsLandscapeScreen` StatefulWidget | Vertical `CustomScrollView` at `0xc29344` with `AlwaysScrollableScrollPhysics`; `UniversalAgenda` supplies slivers | Screen body inside `ExamsScreen` | Agenda/AlwaysScrollable covers empty content; verify |
| Notes / praises and remarks | `NotesBaseScreen` → `NotesList` BlocBuilder → `DefaultTabController(length: 2)` with `TabBar` (Pochwały/Praises, Uwagi/Remarks) and `TabBarView` at `0xe44760` (default horizontal paging); each page is `_NotesTabContent` | Each `_NotesTabContent` non-empty branch uses vertical `ListView.builder` at `0xe44b78`, default physics, no explicit controller | `Column` with TabBar + `Expanded(TabBarView)`; category selection is the TabController; no orientation branch found | Empty branch returns plain `EmptyResultInfo` ("Brak pochwał / No commendations" or "Brak uwag / No notes"), not scrollable |
| Calendar | `TimetableScreen` → `TimetablePortraitScreen` HookWidget; Column with `TabBar` (Dzień/Day, Tydzień/Week), `WeekSwitcherPro`, `HolidayLine`, `TabBarView` at `0xd8ff64` with `NeverScrollableScrollPhysics` | `WeekdayCalendar` / `WeekdayStream` read `TimetableCache` streams; `TimetableCanvas` has `useScrollController(initialScrollOffset: current time)` at `0xd91fac` and vertical `SingleChildScrollView` at `0xd9208c`, default physics; weekday header `_BottomLine` has horizontal `SingleChildScrollView` at `0xe6ef00` with `NeverScrollableScrollPhysics` | Outer Screen body; day/week switching via TabBar (TabBarView physics disables horizontal swipe); inner timetable canvas owns main vertical scroll | No separate empty message found in `TimetableCanvas`; empty data yields sparse 1440-high canvas and collection stream; verify empty behavior on-device |
| Lesson plan portrait | `LessonPlanScreen` OrientationBuilder selects `LessonPlanPortraitScreen`; Column with `TabBar` (Plan/Schedule, Zastępstwa/Substitutions), `WeekSwitcherPro`, `Expanded` tab body | Tab body is `LessonPlanListPortrait` or `LessonPlanSubstitutionListPortrait`; each uses vertical `ListView` at `0xe50834` / `0xe5219c`, default physics, no explicit controller | TabController owned by the state widget; no `TabBarView` found (tab body swapped in `Expanded`) | Empty branches show "Brak wprowadzonego planu lekcji / No schedule has been entered" and "Brak zastępstw / No substitutions"; verify whether they are scrollable |
| Lesson plan landscape | `LessonPlanScreen` OrientationBuilder selects `LessonPlanLandscapeScreen`; Column with `TabBar` and `Expanded` `CustomScrollView` at `0xb9e4d4` | Vertical `CustomScrollView` with `AlwaysScrollableScrollPhysics` and `SliverStickyHeader`/`AutoSliverSafeArea`; tab body swaps between `LessonPlanAgendaLandscape` and `LessonPlanSubstitutionAgendaLandscape` | Screen body; same Plan/Substitutions TabBar | Empty content rendering is inside the AlwaysScrollable `CustomScrollView`; verify agenda empty branch on-device |

### Sync, dataset and completion trace

| Target | Component / dataset / selected range | Trigger and call chain | Awaited fresh sync? | Completion and error path |
| --- | --- | --- | --- | --- |
| School announcements (candidate example) | `SchoolAnnouncementComponent.getSchoolAnnouncements(domain, setRead: true)` → `SchoolAnnouncementRepository.findAllAvailable` → `Dataset<SchoolAnnouncement>`; all available announcements; `setRead: true` calls `MarkerComponent.setRead` | `SchoolAnnouncementBaseScreen.initState` calls `SchoolAnnouncementCubit.forceRefresh` at `0xcf4d30`. `forceRefresh` awaits `DataSynchronizationComponent.synchronize(domains: [Domain<IAccount>], SynchronizationOptions(force: true))` at `0xb8b40c`, then calls `getAnnouncements` at `0xcf4e34`; `getAnnouncements` calls `Data.synchronize()` non-blocking, awaits `Dataset.data`, emits state | **Yes** in `forceRefresh` for the account-domain sync before local reload; `onRefresh` (`0xf603b0`) only calls `getAnnouncements` and is not a fresh awaited sync | `forceRefresh` is an `async` Future<void?> that completes after both awaits; errors from sync propagate to caller; `getAnnouncements` catches errors and emits state with previous `data` and `success: false`; `subscribed` is `[SchoolAnnouncement]` |
| Attendance week | `AttendanceComponent.getAttendances` + `JustificationComponent.getJustifications`/`getLessonTimeJustifications`/`getJustificationSlots`, `VacationsRepository.findForDate`, `GeneralComponent.getServerTime`; weekly page range around selected date; subscribed types `Attendance`, `JustifiedDay`, `JustificationLessonTime`, `AttendanceExtra`, `LessonExtra`, `DaycareAttendance` | `onRefresh` at `0xf5f584` checks `selectedDate` and calls `getAttendances(date)`; `getAttendances` at `0xb98e80` calls `buildPage` (calls `AttendanceComponent.getAttendances`, etc.), builds `SynchronizationOptions(force: synchronize)` where `synchronize` defaults `true`, calls `Data.synchronize(options: options)` at `0xb98f30` (WorkBus queue, non-blocking), then computes `dayStates` from cached page; `getAttendanceFuture` at `0xdcf73c` calls `buildPage`, queues `Data.synchronize` default, ensures day state, emits | Queues forced work, but **does not await** WorkBus sync; `Dataset.data`/`buildPage` reads cached data | Sync completion arrives via EventBus `subscribed` and `onRefreshFilter`; no single awaited Future for the whole week reload; errors from `getAttendances` handled by cubit state/emit paths; `initialize` at `0xb98be4` calls `getServerTime`, `TimetableComponent.getVacations` + `Data.synchronize` default, `buildPage`, then `getAttendances` |
| Attendance month | `AttendanceComponent.getCurrentPeriodAllLessonsCompleted(domain)` → `Dataset`/`AttendanceRepository`, grouped by month; no `subscribed` override found | `AttendancesMonthBaseScreen` provider factory calls `AttendancesMonthCubit.getAttendances` at startup; `onRefresh` at `0xf5f4f4` calls `getAttendances`; method at `0xdc74b8` calls component, queues `Data.synchronize` default (no force), awaits `Dataset.data`, groups by month and emits | **No** awaited fresh sync in `onRefresh`; queues default WorkBus work and reads local dataset | `onRefresh` returns before queued sync completes; no `subscribed`/event refresh found, so reload must be explicitly re-driven after an awaited sync |
| Attendance year | `AttendanceComponent.getAttendanceSummary(domain)` uses `AttendanceRepository.findSummaryBetween` and `_getChoppedAttendancesBetween` and calls `Data.synchronize` default on the chopped data; returns `List<Pair<int, AttendanceSummary>>`; no `subscribed` override found | `AttendancesYearPortraitScreen`/landscape call `getAttendanceSummary()` during build; `onRefresh` at `0xf5f5e8` reads `"HebeCE"` domain and calls `getAttendanceSummary`; method at `0xbc5530` awaits component then emits `_AttendancesYearState` | **No** awaited fresh sync; component queues default sync and calculates summary from repository | `onRefresh` is fire-and-forget; no event-bus subscription found for layout updates; year pull needs a scoped awaited sync plus re-read |
| Grades current / partial | `GradesPartialCubit.getData(period)` calls `getGrades` + `_getNotes`: `GradesComponent.getGrades(domain, period)` (`GradeRepository.findByPeriodId`, `SynchronizationArgs.withPeriodId`) and `NotesComponent.getNotesFromPeriod` (`NoteRepository.findBetween`); selected period/semester from `GradesCubit`; subscribed `[Grade, GradeAverage]` | `GradesScreen` period change handler calls `GradesPartialCubit.getData(period)` at `0xd7291c`; `onRefresh` at `0xf5fc78` checks period and calls `getGrades`; `getGrades` at `0xd73274` calls `GradesComponent.getGrades`, queues `Data.synchronize` default, awaits `Dataset.data`, updates rows and `GradeAverage` via `DashboardGradesCubit._avgStrategy`; `_getNotes` at `0xd72d28` likewise queues default sync | **No** awaited fresh sync; queues default WorkBus work; `Dataset.data` local read | Completion via `subscribed`/event bus; state includes selected rows, options, notes and bar config; `getData` on period change catches via emit handling; stale period guards are not present in the stock path |
| Grades list / details | `GradesListCubit.getOption` uses `UserKeyValueComponent` "global" grade-list bar config; `getGrades` calls `GradesComponent.getGradesBySubject(domain, period, subject)` → `GradeRepository`; no `subscribed` override found | `GradesPartialList` creates a `GradesListCubit` per subject (provider factory calls `getOption`); `GradesListScreen` build calls `updateContext()` then `getGrades()` at `0xe1c7e0`; `onRefresh` at `0xf5fc48` calls `getGrades`; `getGrades` queues `Data.synchronize` default, awaits `Dataset.data`, emits | **No** awaited fresh sync and no event subscription | Must be explicitly reloaded after a scoped awaited sync; errors handled in `getGrades` emit path |
| Grades summary | `GradesComponent.getGradesSummary(domain, periodId)` (`GradeSummaryRepository.findByPeriodId`, `SynchronizationArgs.withPeriodId`); selected period; subscribed `[GradeSummary]` | `GradesScreen` period handler calls `getSummaryGrades(periodId)` at `0xd71ca0`; `onRefresh` at `0xf5fce0` checks period and calls `getSummaryGrades`; method at `0xd71ca0` calls component, queues `Data.synchronize` default, awaits `Dataset.data`, calls `sendEvent(...)` at `0xd71e84`, emits state | **No** awaited fresh sync; queues default WorkBus work | Completion via `subscribed`/event bus; `sendEvent` propagates the summary update path (dependent averages/UI); errors handled in method path |
| Grades diagnostic | `GradesDiagnosticComponent.getDiagnosticGrades(domain, period)` at `0xd70e84` calls `ApiProvider.api<GradeApiService>().getDiagnosticGrades` directly with `domain.getCredentials()`; no `Data`/`Dataset`/sync worker; selected period | `GradesScreen` calls `GradesDiagnosticCubit.getDiagnosticGrades(period)` at `0xd70348`; `onRefresh` at `0xf5fc14` calls it; method awaits API call, emits `_GradesDiagnosticState` with result; `subscribed` is `[GradeDiagnostic]` | **Yes** direct network call (awaited); not routed through `DataSynchronizationComponent`/WorkBus | Method catches exceptions and emits failure state; stale period/account guard is not complete in stock path; needs caller-side cancellation/scope checks |
| Homework | `HomeworkComponent.getWeekHomework(domain, date)` → `getHomeworkBetween` → `HomeworkRepository.findBetween` (week bounds derived from selected date), `setRead: true` via `MarkerComponent`; subscribed `[Homework]` | `HomeworkScreen` provider factory calls `onChangeSelectedDate(state.selectedDate)` at `0xe333cc`; `onRefresh` at `0xf5fd48` calls `getWeekHomework(date)` with selected/state date; method at `0xd78350` calls component (which builds `Dataset<Homework>`), queues `Data.synchronize` default, awaits `Dataset.data`, emits state; `onRefreshFilter` filters date range | **No** awaited fresh sync; queues default WorkBus work, reads local week dataset | Completion via `subscribed`/event bus; date-range check in `onRefreshFilter`; errors handled in `getWeekHomework` path |
| Exams | `ExamsComponent.getWeekExams(domain, date)` → `getExamsBetween` → `ExamsRepository` (week bounds from selected date), `setRead: true` via `MarkerComponent`; subscribed `[Exam]` | `ExamsScreen` provider factory calls `onChangeSelectedDate(state.selectedDate)` at `0xe17494`; `onRefresh` at `0xf5fbd8` calls `getWeekExams()`; method at `0xd6f358` calls component, queues `Data.synchronize` default, awaits `Dataset.data`, emits state | **No** awaited fresh sync; queues default WorkBus work, reads local week dataset | Completion via `subscribed`/event bus; errors handled in `getWeekExams` path |
| Praises and remarks | `NotesComponent.getThisYearNotes(domain, setRead: true)` → `NoteRepository.findAfterDate` over the school-year starting date encoded in `SynchronizationArgs/withDate`; returns `Dataset<Note>`; splits positive vs other notes; subscribed `[Note]` | `NotesBaseScreen` provider factory calls `NotesCubit.getNotes` at `0xb88b44`; `onRefresh` at `0xf60010` calls `getNotes`; method calls component, queues `Data.synchronize` default, awaits `Dataset.data`, partitions/sorts notes, emits state | **No** awaited fresh sync; queues default WorkBus work, reads local year dataset | Completion via `subscribed`/event bus; `setRead: true` runs on load; errors caught in `getNotes` emit path; preserve category/grouping state |
| Calendar | `TimetableComponent.getTimetableSync(domain, range)`, `getTimetable`, `getVacations`; `UserEventsComponent.getCustomEvents`, `TimetableComponent.getExams`/`getHomework` feed `TimetableCache` per-date streams; selected date/visible span in cache | Screen calls `TimetableCubit.warmup()` at `0xd8e138`; `warmupSpan` at `0xd8e244` calls `TimetableCache.reload`; `_refresh` at `0xd906f8` calls `getTimetableSync`, builds `SynchronizationOptions(onCompletedCallback, onStepCallback)` and calls `Data.synchronize` at `0xd9080c` (queue, non-blocking); `onRefresh` at `0xf60410` handles `SyncEvent<Vacation>` via `TimetableCache.initialize`, otherwise parses event date span, checks range and calls `warmupSpan`; `TimetableCache.reload/_reload` calls `getTimetable`, `getCustomEvents`, `getExams`, `getHomework` and `Dataset.data` | **No** awaited fresh sync in `_refresh`; callbacks/events drive progress and completion; `warmupSpan`/cache reload local | Completion via `onCompletedCallback`/`onStepCallback` and EventBus (`subscribed` returns `[Schedule, ScheduleExtra, Exam, Homework, LessonPlanned, Attendance, AttendanceExtra, Vacation]`); cache streams update `WeekdayStream`; errors in cache/component paths need explicit handling |
| Lesson plan | `TimetableComponent.getTimetable` (lesson plan) and `getTimetableSubstitutions`, plus `GeneralComponent.getVacation`; selected date/week; `setRead` via `_markScheduleEntriesAsRead`; subscribed `[Schedule, Attendance, LessonPlanned, ScheduleExtra, AttendanceExtra, Trip, Vacation]` | `LessonPlanScreen` provider creates `PlanCubit` and calls `onChangeSelectedDate`/`onChangeSelectedTab` at `0xe4d6a8`/`0xe4d6b8`; `onRefresh` at `0xf600cc` handles `SyncEvent<Vacation>` via `getVacation().then(...)`, otherwise calls `getLessonPlan`; `getLessonPlan` at `0xba0450` / `getSubstitutions` at `0xb9f548` call `getVacation`, then `getLessonPlanFuture`/`getSubstitutionsFuture`, which call `TimetableComponent.getTimetable`/`getTimetableSubstitutions`, build `SynchronizationOptions(onCompletedCallback: ...)`, call `Data.synchronize` at `0xba0a04`/`0xb9fbd8` (queued), then `Dataset.data`; `_markScheduleEntriesAsRead` runs; `_normalizeLessonPlanData`/`_collapseTripLessons` transform data | **No** awaited fresh sync; queues default/options sync and reads local dataset; callbacks emit updates | Completion via `onCompletedCallback` and `subscribed`/event bus; `getSubstitutions`/`getLessonPlan` emit state and mark read; errors in component/cubit path and `onCompletedCallback` need explicit retry/error handling; stale selected date/tab guard must be added |

### Candidate callback and manual sync findings

- **Best verified example:** `SchoolAnnouncementCubit.forceRefresh` (`0xcf4d30`) is the only school-screen path that awaits `DataSynchronizationComponent.synchronize(domains: [Domain<IAccount>], SynchronizationOptions(force: true))` (component `0xb8b40c`) and then reloads the screen's local dataset. It awaits a real completion Future and has a clear error propagation path. It is broader than one screen (the HebeCE account profile's `HebeDataSync` pulls multiple account datasets), so reuse should be paired with one logical sync and duplicate suppression.
- **Other `onRefresh` methods** (`0xf5f584` Week, `0xf5f4f4` Month, `0xf5f5e8` Year, `0xf5fc78` GradesPartial, `0xf5fc48` GradesList, `0xf5fce0` GradesSummary, `0xf5fc14` GradesDiagnostic, `0xf5fd48` Homework, `0xf5fbd8` Exams, `0xf60010` Notes, `0xf60410` Timetable, `0xf600cc` Plan) are mostly local reload handlers or event-bus handlers. They either call `Data.synchronize()` (WorkBus queue, normally without `force`, and never awaited) or call a direct API (`GradesDiagnosticCubit`). They do not provide a single awaited completion Future for a user pull. Several cubits also read `Dataset.data` immediately, so `onRefresh` can return before WorkBus sync finishes.
- **Existing manual account sync:** `SyncCubit.synchronize` (`0xc37e04`) calls `DataSynchronizationComponent.synchronize` with `SelectedAccount`'s domain, a default `SynchronizationOptions`, `onProgress` updating `SyncState(current,max,state)`, and `onComplete` clearing/finishing state. `SyncScreen` is routed from `bootstrap_navigation_builder` and is not a per-screen control. The developer-only button “Uruchom synchronizację kont” sends `ExternalAccountSyncEvent`, handled by `EventBusHandler.handleExternalAccountSyncEvent`, which calls `ProfilesSynchronizationComponent.synchronize` for the selected account domain (profile/account sync, not the per-screen dataset reload). Neither is an existing per-screen callback; `SchoolAnnouncementCubit.forceRefresh` is the closest scoped reference for awaited account sync with completion/error semantics, and `SyncCubit`'s progress/state shape is the reference for tracking current/max progress.
- **Gaps that must not be advertised as verified without further work:** `AttendancesYearCubit.onRefresh` has no verified awaited fresh sync or subscribed event refresh; `AttendancesMonthCubit` and `GradesListCubit` have no `subscribed`/event refresh; `GradesDiagnosticCubit` is a direct API call without the WorkBus completion path; `TimetableCubit`/`PlanCubit` complete through callbacks/events rather than an awaited screen Future. Homework, Exams and Notes queue default sync work with date/period-scoped arguments and rely on subscribed events. Attendance week queues forced work but does not await it. Preserve cached rows until successful sync/reload and add explicit stale-scope checks during implementation.

### On-device baseline results (SM-S931B, API 37)

Device: SM-S931B, API 37, 1080×2340, Polish UI, package `pl.edu.vulcan.hebe.ce` version `26.09.01 (G)` / code `1037`. The installed native library is the previous plan's combined output (`2afaed…`, Premium + web portal + Messages refresh); the school screens below have no native hooks in that output, so their baseline behavior is unchanged. No credentials, account identifiers or student data are recorded here.

- **Route labels confirmed:** menu shows both `Informacje` and `Ogłoszenia` as separate entries and routes; `Frekwencja`, `Oceny`, `Zadania domowe`, `Sprawdziany`, `Pochwały i uwagi`, `Kalendarz` and `Plan lekcji` are present. Screen titles match the PL labels in the route table.
- **Visible variants on this account:** Attendance exposes only `Tydzień`, `Statystyki`, `Przedmioty` (Month and Year tabs are absent); Grades exposes only `Oceny bieżące` and `Oceny śródroczne` (Diagnostic tab is absent). Notes exposes `Pochwały` and `Uwagi`; Calendar exposes `Dzień` and `Tydzień`; Lesson plan exposes `Plan` and `Zastępstwa`.
- **Stock refresh check:** downward pulls (1.2 s, from below the app bar to the lower body) on `Informacje`, `Frekwencja` week, `Oceny`, `Zadania domowe`, `Sprawdziany`, `Pochwały i uwagi`, `Kalendarz`, and `Plan lekcji` produced no refresh indicator, no new request observation, and no visible list/state change over 2 s. This matches the static finding: only Timeline and Dashboard have `RefreshIndicator`. `Informacje` already forces a sync on open; its current view showed the empty branch (`0` items), and `Ogłoszenia` is a separate empty list.
- **Baseline item counts (no student content):** `Informacje` 0; `Ogłoszenia` 0; Attendance week 1 attendance row plus legend; Homework 0; Exams 0; Notes Praises 2, Remarks 1; Lesson plan 1 row; Grades list populated; Calendar holiday/event rows populated. Opened week variants showed the same 1-row count; no empty or short Attendance week variant was reachable from this account.
- **Attendance gesture baseline:** a horizontal body swipe changed the selected top tab (`Tydzień` → `Statystyki`); a horizontal-dominant diagonal swipe (dx −400, dy +250 px) also changed the tab. Downward-dominant swipes with sideways drift (dx −200, dy +800 px; dx −200, dy +500 px) and a straight downward pull left `Tydzień` selected and showed no refresh. A horizontal swipe on the date strip changed the displayed week. This reproduces sideways capture on the stock screen; the remaining long/short/empty Attendance variants and Month/Year layouts are recorded as not reachable on this profile.
- **Device-check procedure for later gates:** apply a controlled server-side change from another client, note the changed dataset/range and timestamp, compare the screen row count and content after a normal open versus a second pull less than 60 s after a completed sync, and account for background/periodic sync activity. The baseline run above sets the no-pull control; controlled-change and timing comparison remain to be recorded after the screen hooks are installed.

### Attendance week prototype outcome (Task 2)

- **Widget placement confirmed in Blutter:** the three portrait weekly branches are `c0f944` (vacation `SingleChildScrollView` at `0xc0fc48`), `c100d4` (loaded at `0xc106a8`) and `c1107c` (loading at `0xc113ec`). Each branch's `Scaffold.body` becomes a `RefreshIndicator` directly wrapping that `SingleChildScrollView`; the existing inner `AttendancesList` and `AttendancesSlotList` remain `NeverScrollableScrollPhysics`. `SingleChildScrollView.physics` is field `0x1f` in this Flutter build (`0x1b` is `primary`).
- **Refresh path:** the new marker-false context reuses the existing Timeline async callback, reads `AttendancesWeekCubit` through `ReadContext.read`, calls the cubit's `onRefresh` with `force: true`, and awaits the returned `getAttendances` Future. The completion hook marks both true and false markers. WorkBus sync completion and subscribed reload still run through the app's existing paths.
- **Automated verification:** `RefreshEditsTest`, `SchoolRefreshEditsTest`, `EduVulcanCompositionTest` and the full eduVULCAN suite pass; the linked payload has no relocations and fits inside `[0x129e3c4, 0x12a0000)`.
- **On-device (SM-S931B, API 37):** after installing the patched build signed with `Morphe.p12`, straight downward pulls and left/right diagonal downward pulls from the list/legend showed one `RefreshIndicator`, kept `Tydzień` and the selected date (22 Dec), and did not switch tabs; a horizontal-dominant diagonal swipe still switched to `Statystyki` with no refresh, and swiping back returned to `Tydzień`. A horizontal swipe on the date strip changed the week range (28 Dec–3 Jan) without refreshing. The owner also confirmed the physical pull works. Empty/short Attendance branches and the landscape week remain unverified on this account (landscape and remaining Attendance layouts are Task 3).

## Disassembly
Blutter commit `fe935fd003462a8e124b99e0c5a5aef5a28de5fc` supports this snapshot. It reports one harmless analysis error near `0x8d3e98`. On the owner's machine, the ignored `.work/eduvulcan-baseline/` holds the tool (`blutter/`) and its output (`blutter-out/asm/` by Dart package, object pool in `pp.txt`). Search the assembly for a symbol, or for an address in the tables above.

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

Expect no relocations. Compare each section with `RefreshEdits` using its linker address. Keep the payload frameless and free of calls and safepoints. Preserve Dart SP (x15), FP (x29), LR (x30), pool (x27), heap (x28), thread (x26) and null (x22). Check caller PCs before suspension.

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

- **Automated checks** cover hook bytes and branch destinations. Archive tests verify the original DEX hashes, all native patch orders, ELF sizes, unrelated bytes and rejection of modified inputs. These tests do not execute Dart.
- **Earlier checks** included Unicorn simulations at two image bases with moved references. Morphe Desktop 1.19.1 produced the expected native hashes for all seven selections. Only web portal builds included `webmsg/` and the Java helper.
- **Galaxy S25** (API 37, Polish, no subscription) with the web portal and refresh, with and without Premium, showed the spinner settling in all folders on repeated pulls under 60 seconds apart. Overlapping swipes showed one spinner. Pagination, offline cache, reconnect, tab switches, backgrounding and memory pressure passed. Refresh alone preserved the locked screen.
- **Earlier device checks** before runtime refactoring covered contacts, composer, attachments, read, star, trash, delete, withdrawal, account switching, rejected passwords, overnight renewal, reboot and the background widget.
- **Still unverified** are request counts and folder isolation, empty folders, timeouts, partial progress, the current widget, subscribed accounts, live sending and replies, push delivery and links, saved login removal, 2FA, consent, proof of work, folder moves, recipient-side withdrawal, other languages, API 32 and fresh installs.

## Testing an update

```bash
EDUVULCAN_TEST_ARCHIVE=/absolute/path/to/original.xapk ./gradlew build generatePatchesList --no-daemon
```
