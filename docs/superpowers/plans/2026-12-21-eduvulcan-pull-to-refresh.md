# eduVULCAN Messages pull-to-refresh implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans or superpowers:subagent-driven-development to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A pull in Received, Sent or Deleted immediately syncs the **visible folder of the selected mailbox**, even seconds after the last sync.

**Architecture:** Wrap the shared Messages scrollable in Flutter's existing `RefreshIndicator`. Use the current cubit to construct a folder-specific dataset, await a forced sync and reread the local data. Keep Dart calls at existing mapped return PCs and put only frameless routing and field initialization in ELF padding.

**Tech stack:** Kotlin, Morphe raw resource patches, ARM64 Flutter AOT, Kotlin Test/JUnit 5, JDK 27. Blutter and LLVM are analysis tools only.

**Spec:** The behavior below incorporates the owner's 2026-12-22 preference for the simpler folder scope. See [the build record](../../eduvulcan-analysis.md) and [validation guide](../../updating-app-support.md). This is a plan. Archive, symbols and stack maps were checked on the host. The proposed instructions, patched hashes and device behavior remain to be verified.

## Global constraints

- Offer **Add pull-to-refresh** by default, independently of the other two patches. Honor existing Messages access and backend selection. No new entitlement, network, Java, DEX, login or database edits.
- One gesture starts one folder sync. The worker takes one folder and chooses one API method. Refreshing all three would require three jobs, additional completion handling and up to three portal walks. Leave other folders to their existing sync triggers.
- Preserve automatic throttling, pagination, tab and account selection, list actions, the widget, dashboard, notifications and compose. Keep the spinner until sync and the local reread settle. Preserve cached content on failure and allow another pull.
- Support only the exact build below. Keep original files, analysis output, test APKs and keys out of Git. Commit only when requested.
- The owner requires a device test gate between larger milestones, with installation approved for the test key in ignored `.local/signing/eduvulcan-test/`. Stop at a gate when no device is attached.

## Review focus

1. A zero-row folder retains its localized message and accepts a drag. A one-row folder also refreshes.
2. A second completed pull within one minute fetches again. Simultaneous drags never enqueue a second manual run.
3. Changing folder or mailbox, closing the screen or disposing the cubit during an await cannot publish old rows into the new view.
4. Offline, API failure, timeout and partial portal results settle the indicator without clearing cached rows or duplicating a write.
5. Collection during allocation or suspension must preserve every live Dart reference. A normal notification pull must still run the timeline throttler.

## Evidence from the original

Reproduce outside the repository with Bash and an Android manifest reader.

```bash
export EDUVULCAN_TEST_ARCHIVE="$HOME/Downloads/eduVULCAN_26.09.01+(G)_APKPure.xapk"
work="$(mktemp -d)"
unzip -Z1 "$EDUVULCAN_TEST_ARCHIVE"
sha256sum "$EDUVULCAN_TEST_ARCHIVE"
unzip -q "$EDUVULCAN_TEST_ARCHIVE" '*.apk' -d "$work"
aapt2 dump badging "$work/pl.edu.vulcan.hebe.ce.apk" | head -3
for apk in "$work"/*.apk; do
    echo "$apk"
    unzip -Z1 "$apk" | awk -F/ '/^lib\/.*\.so$/ {print $2}' | sort -u
done
unzip -j "$work/pl.edu.vulcan.hebe.ce.apk" 'classes*.dex' -d "$work"
unzip -j "$work/config.arm64_v8a.apk" '*/libapp.so' '*/libflutter.so' -d "$work"
sha256sum "$work"/*.dex "$work/libapp.so"
readelf -lW "$work/libapp.so"
```

Verified `pl.edu.vulcan.hebe.ce`, `26.09.01 (G)`, code 1037, min SDK 32, target 36. Only `config.arm64_v8a.apk` contains native code, all `arm64-v8a`. The remaining splits are en, fr and hdpi. Both DEX hashes match `EduVulcanBuild.dexSha256`.

| Input | SHA-256 |
| --- | --- |
| Complete XAPK | `51676ff5b4f52c48fc5d9a8d5888904b83c7f9575d5a2b5e8093e69d34ccad49` |
| Original libapp.so | `c64f7c56544fc1f908e21924c6db69b673315a0aeabdaf74892832e05d8bf364` |

Built Blutter at `fe935fd003462a8e124b99e0c5a5aef5a28de5fc` (upstream PR 213) with Dart 3.14.0, compressed pointers, snapshot `6b959e9909a17b8e29b0663a6d99e646`. Run `python blutter.py "$work" "$work/out"` from that checkout with Capstone 5, pyelftools and requests available. The analysis warning at `0x8d3ea8` was outside the targets. Search `out/asm` by address and `out/pp.txt` by pool offset. File offsets equal virtual addresses in the executable segment.

| Original path | Verified behavior |
| --- | --- |
| `messages_screen.dart` → `messages_list.dart` | `0xb87560` allocates MessagesList. Its build at `0xe4199c` installs the shared BlocBuilder closure `0xe419f8`. Empty returns EmptyResultInfo, a secondary fallback returns SizedBox, populated returns Expanded around ListView.builder. |
| `messages_cubit.dart` | `reload` at `0xb878a8` accepts context, force and type. Force selects offset zero and a limit of max(20, loaded count). Even with force it calls ordinary `Data.synchronize` at `0xb87c78`. Existing `onRefresh` already passes force at `0xf5fff4`. Using that flag alone would affect automatic reloads. |
| `message_component.dart` → `messages_sync_worker.dart` | `getMessagesByBox` at `0x87ecb8` returns a Future of Dataset<Message>. It binds folder and ID at `0x87ee20/2c`. `doCallApi` at `0xab70f4` reads folder at `0xab71f8` and selects Sent `0xab762c`, Deleted `0xab76b0` or Received `0xab771c`. The widget demonstrates the two awaits at `0x86d3bc` and `0x86d3d8`. |
| `sync_worker.dart` | Dispatch table origin indexed by MessagesSyncWorker CID 4308 + `0x3c4e` resolves to `0xfb12fc` (60,000 ms). The override and 120,000 ms cap precede the force test at `0x87d2ec–f4` and `isThrottled` at `0x87dca0`. `SynchronizationOptions` writes force at tagged offset `+0x17` at `0x87ebf4`. Dashboard passes true at `0xb8b3a8–bc` and synchronizes domains. |
| `timeline_screen.dart` | `0xe462ec–0xe46358` initializes RefreshIndicator. The callback at `0xe4640c` invokes a timeline-specific throttler at `0xe464d0`. Reuse the closure signature and frame with a separate context. |
| Excluded targets | `0xe3dfb4` is ContactsSuggestionsList and `0xc2e890` is NewMessageCubit.loadContacts. Neither belongs to the folder list. |

### GC constraints measured on this snapshot

For reproduction, instrument a temporary Blutter checkout after `app.LoadInfo()` inside the Dart scope. Follow Dart's `runtime/vm/stack_frame.cc` visitor. Call `ReversePc::FindStackMap(Thread::Current()->isolate_group(), app.base()+pc, true, &start, &table)`, wrap the result and table in `CompressedStackMaps::RawPayloadHandle`, and call the iterator's `Find(app.base()+pc-start)`. Print `IsObject(i)` from zero through `SpillSlotBitCount()-1`. The first bit corresponds to FP−8. Unlisted outgoing argument slots are tagged. These PCs are **return addresses**.

| PC | Spill bitmap | Use |
| --- | --- | --- |
| `e41c1c` | `101000` | Two roots at −8 and −0x18 for allocation stages |
| `e41c40`, `e41c4c` | `00010`, `000100` | Only −0x20 retains the child across the constructor and Expanded allocation |
| `e464d4`, `e464e0` | `110`, `1110` | Callback call and await, with context at −0x10 |
| `b87c60` | `1101100000000000` | Dataset creation, −0x18 is untracked |
| `b87c6c`, `b87c7c` | `1111100000000000` | Await and sync, −0x18 can retain the dataset |
| `b87cb4`, `b87cc0` | `1101110000000000`, `1101111000000000` | Local read and await, keep the captured state at −0x20 |
| `87c958` | `1001100000000` | Fresh options at −0x28 |

## File map and execution

Kotlin paths below are relative to `patches/src/main/kotlin/io/github/wunderwungiel/patches/eduvulcan/`. Tests use the corresponding `src/test/kotlin` package. Keep assembly source in `docs/eduvulcan-refresh.S` for reproduction. Ship verified bytes in `RefreshEdits.kt`. Do not add a compiler or archive requirement to Gradle.

Use `EduVulcanArchive.read(EduVulcanBuild.nativePath)` only in separate integration tests so an unset archive cannot skip the synthetic assertions. Run focused tests with `./gradlew :patches:test --tests '*eduvulcan.*' --no-daemon` after exporting the archive above. For each task run its new assertions first, observe the missing behavior, then rerun after implementation. Check the archive tests actually ran.

### Task 1 — Prove the call routing and build the indicator

**Files** — Create `docs/eduvulcan-refresh.S`, `docs/eduvulcan-refresh.ld`, `RefreshEdits.kt` and `RefreshEditsTest.kt`. Expose `internal object RefreshEdits` with `val edits: List<NativeEdit>` for code and payload only. Keep the patch unregistered until the full path works.

- [ ] Add tests named `allocation stages use mapped returns` and `empty and populated branches preserve their child`. Decode each little-endian branch target independently. Check the original words below, the allocator sequence, both roots at each stage, original controller, item count, localized child and final Expanded layout. Reject calls from padding, a changed source instruction, duplicate anchors and payload overflow.
- [ ] Assemble with LLVM's AArch64 target. Use `clang --target=aarch64-linux-android32 -c docs/eduvulcan-refresh.S -o "$work/refresh.o"` and `ld.lld -T docs/eduvulcan-refresh.ld "$work/refresh.o" -o "$work/refresh.elf"`. In the linker script place each hook at its table address and the payload at 0x129e3c4. Extract sections individually with `llvm-objcopy`, check `llvm-readelf -r` for unresolved relocations and disassemble the linked image with `llvm-objdump -d`. Use PC-relative branches, preserving Dart SP (x15), FP, LR, pool, heap and thread registers. No absolute host addresses, new frames, calls or safepoints in padding.
- [ ] Start the payload at `0x129e3c4`. The original RX segment starts at `0x760000` and ends at `0x129e3a0`. Reserve the next 36 bytes for the portal selector. Verified zero space to `0x12a0000` leaves 7,228 bytes. Use the actual aligned payload length. Anchor its NativeEdit on the 32 original bytes before the selector with offset 68 and exact zero preimage.
- [ ] At `e41c14` save the item builder as before. Route allocation via a BL at `e41c18` to a leaf dispatcher that tail-branches to the allocator. Branch from `e41c1c` to the continuation. Use an unboxed stage at FP−0x28 and initialize both tracked roots before every call. For the original ListView allocation retain controller and builder, replay the displaced store, then resume at `e41c20`. At `e41c40` set only this list's physics at tagged +0x1b to PP+0x39158 (AlwaysScrollableScrollPhysics). Keep the original constructor and item builder.
- [ ] Divert `e41b14` with the initialized EmptyResultInfo in x0. Route the fallback at `e41ba4` through the same scroll wrapper after loading its original SizedBox. Allocate SingleChildScrollView via `0xb63c04`, copy the vertical defaults at `da1940–da1974`, set +0x1f to PP+0x39158 and +0x23 to the original child. Never index an empty message list.
- [ ] For either scrollable keep the child at −8. Allocate a two-slot Context via `129c280`, store canonical true at +0xf as a discriminator and the builder BuildContext (FP+0x18) at +0x13. Allocate the closure via `129c660` with x1 from PP+0x44f58, x2=64 and x3=context. Retain the closure at −0x18 and allocate the indicator via `b8abc4`. Populate the fresh object in one leaf step using the timeline constants, callback +0x1f and child +0xb. Store it at −0x20, restore the FlexParentData type argument and resume at `e41c48`. Leave Expanded outside the indicator.
- [ ] Verify emitted bytes against the original. The following words are in file order. A 64-byte window starting 32 bytes before each listed hook was unique in the original. The shorter 32-byte window at `e41ba4` matched nine times. Resolve all edits against the preimage and combine adjacent overwritten words into one edit.

```text
e41b14 ef031daa    e41ba4 601b6ff9    e41c14 a0831ef8
e41c18 4028f697    e41c1c a0031ef8    e41c40 61df4091
e46448 403f40f9    e464d0 6ba0ea97    e464d4 e10300aa
b87a34 a4835ef8    b87b60 a0835ef8    b87c6c e10300aa
b87c78 fed5f897    b87c7c a2835af8    b87cc0 e30300aa
87c95c 02000014
```

### Task 2 — Await exactly one manual sync and publish safely

**Files** — Extend the Task 1 files. Keep the same `RefreshEdits.edits` interface.

- [ ] Add `only the marked closure forces a blocking sync` and `stale and failed pulls cannot emit`. Exercise the assembled branches with synthetic tagged frames in a temporary Unicorn ARM64 harness, mocking allocator, provider, worker and await returns. Check ordinary timeline, ordinary reload including force=true, manual first and second resume, closed cubit, changed selection, null result and normal completion. Pin the verified branch destinations, option store and unchanged throttle bytes in Kotlin.
- [ ] At `e46448` after InitAsync inspect the context at FP−0x10. The normal timeline stores TimelineView at +0xf. For every unmarked context replay the original load and keep its throttle call. On the marked path perform the synchronous `read<MessagesCubit>` shown at `b87868–78` using PP+0x3e248, descriptor PP+0x1f8 and `8f6b80`. Never retain a BuildContext for lookup after an await.
- [ ] Reuse `e464d0` as a BL to a tail dispatcher and `e464d4` as its continuation. Distinguish the original throttle descriptor PP+0x144d8, provider read and reload PP+0x348. For read, SP holds context and SP+8 holds only the snapshot type arguments. Verify the latter are immovable because −0x18 is untracked here. On read return replace the marked context slot with Dart null as the completed-lookup marker, pass the cubit in x1, and call reload via the same BL. Restore `mov x1,x0` and use the original await at `e464dc` for the resulting Future. Never use a volatile register as a phase flag across a call.
- [ ] Identify a manual reload at `b87a34` by its saved caller PC (FP+8 equals relocated `e464d4`) **before suspension**. All other callers replay displaced code. Keep the original null-mailbox exit. Save folder x5 at −0x68, current cubit state at −0x20 and canonical true at −0x10 (normally nullable integer type). Skip the loading emit to keep the indicator mounted. Enter `b87b0c` for the loaded-count calculation. At `b87b60` only for this marker save x5 at −0x50 and jump to `b87bdc` for offset zero. Preserve the original domain, folder and dataset arguments at `b87c48–5c`.
- [ ] At `b87c6c` distinguish true (dataset ready), false (sync finished) and normal nullable integer. Keep the dataset at −0x18 via the original store. Route the BL at `b87c78` through a leaf tail branch to `87c86c` only for true, otherwise to `9bd470`. At `87c95c` set +0x17 on the newly constructed default options in x5 to Dart true only for saved caller PC `b87c7c`. Resume at `87c964`. Preserve the existing lock, capability checks, history and default options for all other callers.
- [ ] At `b87c7c` replay the normal offset load for automatic runs. For manual, set −0x10 to false, move the worker Future to x1 and branch directly to `b87c68` for a second await without overwriting the dataset. On second resume skip the enqueue and enter `b87c98` to read Dataset.data. The widget's two-await sequence is the reference. On null worker result finish at `b87a00` and keep cached rows.
- [ ] Check the captured state against cubit +0x13 before sync, after sync and at `b87cc0` after the database await. Drop stale results or a closed controller (mirror `970b4c–78`, guard the late sentinel before dereference). On success restore −0x10 and −0x20 to Dart null, replay `mov x3,x0` and resume at `b87cc4`. Preserve the normal state-copy and emit path. Check event-driven reloads for duplicate network traffic and stale overwrites. If the event bus already replaced the state, leave the newer state intact.
- [ ] Trace failures through the worker catch at `87d3dc` and indicator completion at `b3fdbc–b3fdf8`. Test transport timeout and exceptions outside the worker too. Require a settling Future, no uncaught async error and an immediately reusable gesture. If the callback leaks errors, use an existing mapped Future error handler in the manual path before enabling the patch. Keep the app's network deadlines and the portal's partial-result semantics. The 60-second history interval is unrelated to request timeout.
- [ ] Disassemble every changed range and rerun the focused tests. Verify both original and manual paths with relocated image bases and simulated moving roots. Stop before registration if any call lacks a matching stack map, a live reference is untracked, or an exception can strand the spinner. A host routing test alone cannot establish Dart runtime safety.

### Task 3 — Compose exact native profiles and register the patch

**Files** — Modify `EduVulcanBuild.kt`, `MessageEdits.kt`, `PremiumEdits.kt`, `RefreshEdits.kt`. Create `PullToRefreshPatch.kt`, `PullToRefreshPatchTest.kt` and `EduVulcanCompositionTest.kt`. Keep existing MessageEditsTest and UnlockPremiumPatchTest assertions for old outputs.

- [ ] Write the composition test first. Use bits P=1, W=2, R=4 for premium, web and refresh. For each missing bit apply the patch to the corresponding input and assert the exact digest for the union. Cover 12 directed transitions, all 15 nonempty ordered selections and eight distinct byte states including original. Reject reapplication, a one-byte mutation inside or outside an edit, wrong metadata and missing ARM64.
- [ ] Independently produce R, PR, WR and PWR hashes in temporary copies of the four existing verified states using the linked bytes and ELF sizes. Pin all four literal SHA-256 values beside the current four in `EduVulcanBuild`. Never derive expected hashes at patch time. Compare every byte outside the union of allowed ranges with the original, including untouched DEX inputs for R alone.
- [ ] Extract the two existing header edits into `fun elfSizeEdits(from: Int, to: Int): List<NativeEdit>`. Change RX p_filesz and p_memsz at `0xd0/0xd8` and .text sh_size at `0x12a02f8` as little-endian 64-bit values. Original size is `0xb3e3a0`, W size `0xb3e3c4`, R and WR size `0xb3e3c4 + payload.size`. R alone leaves the selector area zero. W after R installs the selector and skips resizing. R after W preserves selector bytes and grows from W size. Verify both with readelf.
- [ ] Add `fun buildsFor(bit: Int, edits: List<NativeEdit>): List<NativeBuild>` to EduVulcanBuild. Emit one exact build per source mask lacking the bit, with source and destination digests, state-specific size edits and empty compatibleInputs. Preserve the existing metadata. Delegate each object's `fun apply(library: ByteArray): ByteArray` to `NativePatcher.apply(library, builds)`. Keep shared native code unchanged.
- [ ] Add metadata assertions and mirror `UnlockPremiumPatch.kt` with `val pullToRefreshPatch = rawResourcePatch(...)`, name `Add pull-to-refresh`, description `Pull down in Messages to refresh the current folder immediately.`, default true, existing compatibility, validation and `patchNative(..., RefreshEdits::apply)`. No patch dependency. Verify all old hash fixtures, portal bridge and startup tests still pass.

The archive test should check the transition table independently of the profile builder. Here `states` holds the eight independently verified byte arrays and `digests` their pinned hashes in mask order.

```kotlin
val patches = mapOf(1 to PremiumEdits::apply, 2 to MessageEdits::apply, 4 to RefreshEdits::apply)
for (mask in 0..7) {
    for ((bit, applyPatch) in patches) {
        val input = states.getValue(mask)
        if ((mask and bit) != 0) {
            assertFailsWith<PatchException> { applyPatch(input) }
        } else {
            val result = applyPatch(input)
            assertEquals(digests.getValue(mask or bit), NativePatcher.sha256(result))
            assertContentEquals(states.getValue(mask or bit), result)
        }
    }
}
```

Construct the test states in memory from the original using the independently recorded offset and byte fixtures. Do not store patched libraries in the repository. Separately fold each ordered selection from the original and assert its final digest.

### Device gate A — registered patch smoke test

Do not start Task 4 until this gate passes on a connected device. Use the test key in ignored `.local/signing/eduvulcan-test/` and never open, mark, send, delete or modify a message for testing. Stop and ask the owner to connect a device when none is attached.

- [ ] Build the registered bundle with `EDUVULCAN_TEST_ARCHIVE` exported. Apply the default selection (all three patches) to the complete original with Morphe Desktop, sign the rebuilt APK with the local test key, then install with `adb install -r`.
- [ ] Confirm launch and all three Messages folders render. Pull once in Received, Sent and Deleted; verify each accepted pull settles its indicator and produces one selected-folder fetch. Check logcat for uncaught Dart exceptions. Record timings, folders and counts in the handoff or analysis before continuing.

### Task 4 — Validate the bundle and record results

**Files** — Update `docs/eduvulcan-analysis.md` and the eduVULCAN row in `docs/updating-app-support.md`. Use normal generated catalog and release tooling.

- [ ] Run `./gradlew test --no-daemon` without the archive variable to verify synthetic coverage. Then export the original as above and run `./gradlew build generatePatchesList --no-daemon`. Require BUILD SUCCESSFUL, no skipped eduVULCAN archive cases and three default-enabled patches for the single verified target.
- [ ] Run `./scripts/setup-tools.sh`. Follow [Desktop validation](../../updating-app-support.md#validate-the-bump) on the complete XAPK for all seven nonempty selections, including defaults. Extract and hash libapp.so from each result. Verify the portal paths and helper are present only with W. Keep signing material private.
- **Device gate B.** Stop before the exhaustive device matrix and confirm the attached device still passes gate A with the default output from this matrix. If no device is attached, stop and ask the owner to connect one.
- [ ] With owner approval (approved for device gates), update in place using the same test key, without clearing data. Use an authorized API account for R and a configured portal account for WR. Repeat the smoke test with all defaults. Never open, mark, send, delete or modify a message for testing. Record only timing, folder and counts.
- [ ] In each tab test empty, short and long lists, two completed pulls less than 60 seconds apart, a drag away from the top, overlapping gestures and pagination afterwards. Verify one actual selected-folder fetch per accepted pull, a visible reread, no other folder request attributable to the pull and unchanged throttling on a normal revisit. Check the original locked state separately where Messages is inaccessible.
- [ ] Test offline then reconnect, timeout, partial portal progress, background/resume, tab and mailbox switches during sync and leaving the screen. Stress repeated rebuilds and pulls under memory pressure. Check for Dart exceptions, GC faults, ANRs, stale content, stuck indicators and duplicate jobs. Recheck Notifications, dashboard, compose suggestions and the widget. Report unavailable scenarios as pending.
- [ ] Record tool revision, original and output hashes, hook ranges, register and stack assumptions, Desktop matrix and separate device results. Keep future screens outside this change. If requested, commit as `feat(eduvulcan): add pull-to-refresh to Messages`.
