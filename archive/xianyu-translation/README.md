# Xianyu English interface translation (archived, 2026-11-02)

An unfinished, working-but-partial "Translate interface to English" patch for Xianyu 7.28.86.1 (`com.taobao.idlefish`).
It was taken out of the build on purpose: nothing in this directory is compiled, tested or bundled.
Everything is here to pick the work up again later. Original app files are not included; this directory holds
only our own code and text findings. Per `LICENSE`, keep it private.

**Resuming? Start with [`SESSION-SUMMARY.md`](SESSION-SUMMARY.md)** (decisions, commands, pitfalls, rules for using the phone).

## Layout

| Path | What |
| --- | --- |
| `source/` | Every new file, mirrored at its repository path (patch, runtime helpers, tests, dictionary, analysis doc) |
| `build-changes.patch` | The two edits to existing files (`patches/build.gradle.kts`, `XianyuBuild.kt`) |
| `SESSION-SUMMARY.md` | Handoff for future sessions |
| `restore.sh` | Copies `source/` back and applies the patch; then `./gradlew build --no-daemon` |
| `bundle/` | The last working `.mpp` (SHA-256 `14acf976339aaee4ef37e065d0ab6cf948a86e3df88b69ec5a8fa636dc397e31`) that was tested in Morphe Manager. `*.mpp` is gitignored, so this file is local only |
| `findings/` | Inventories, scripts, translation drafts and text-only UI captures (see below) |

`source/docs/xianyu-translation-analysis.md` is the design and findings document; read it first.

## What exists

- Java text-sink patch: rewrites 4,930 `TextView.setText/setHint`, `View.setContentDescription` and `Toast` call sites in 1,984
  classes to go through `UiTranslator` (`TextSinkEdits.kt`, runtime `TextSinks.java`).
- Resource edits at patch time: `<string>` values and literal `text/hint/contentDescription/title/...` in 2,694 layout, menu and
  settings files (`ResourceTextEdits.kt`).
- Dictionary `en.tsv` (about 990 entries) with exact entries, `{#n}` number, `{*n}` copied text and `{~n}` translated-capture
  templates, whitespace-tolerant matching, `|` and newline segment splitting, zero-width-space stripping, and run-by-run
  translation of styled text that keeps spans (`TranslationTable.java`, `UiTranslator.java`).
- Patch requires all 11 original DEX hashes (`XianyuBuild.dexSha256ByName`); applies alone and together with the search and
  sharing patches under Morphe Desktop `--validate`. Not selected by default.

## Device result (guest, Samsung SM-S931B, Manager install)

Translated: bottom bar, home chips, channel and category names that were in the dictionary, results tabs and sort bar, login
hints and buttons. Not translated: anything Flutter (search activation, filters, product detail, much of Messages/Sell/Me),
server-sent images with baked-in text (Sell button, welcome banner, category icon labels, `省钱神券`), server-sent labels not in
the dictionary, and the login LICENSE line (cause not found; needs on-device inspection). English is longer than some
fixed-width slots: shorten `Following`, `For you`, `Cars`, `Xianyu Authentication`.

## Open work, in order of value

1. Flutter text hook. `libflutter.so` (ARM64, SHA-256 `89b1e6b77316291c16a9b6ca18fa9a3b42f6edde6945c07500372ce20e791548`)
   registers `ParagraphBuilder::addText` in code: name reference at `0x627690`, native thunk at `0x62e770`, which reads the
   Dart string into a `std::string`, validates UTF-8 (`0x38f98c`), then calls the virtual stub at `0x83a5ec` (vtable slot `0x28`).
   The `.text` segment's file offset is `0x31c340` but its virtual address is `0x320340`. Still to decide: which function to hook
   and the string encoding at that point; needs a small native helper (planned: C helper `.so` built with a pinned toolchain,
   loaded early, hash-guarded, doing nothing on mismatch).
2. Server-sent lists (channels, categories, hot keywords): crawl them with the phone (`findings/tools/snap.sh`) and add to the dictionary.
3. Images: replace specific downloaded images with bundled English ones by hooking the image loader (needs URLs from logcat).
4. Remaining dictionary: about 5,300 strings in `findings/inventory.tsv` have no English yet (`en` column empty).
5. Other sinks: dialog builders, `Activity.setTitle`, notifications; Weex `WXText` and WindVane WebView DOM for web pages.

## Findings files

| File | Content |
| --- | --- |
| `NOTES.md` | Crawl notes and incidents |
| `inventory.tsv` | 6,320 candidate strings with tier, template flag, source and package; `en` column to fill |
| `seed-resources.tsv`, `java-sink-literals.tsv` | Resource and Java sink strings with origins |
| `dart-cjk-attributed.tsv`, `dart-candidates.tsv`, `dart-strings-by-file.tsv` | Flutter pool strings attributed to packages (about 89% package LICENSE with assembly references) and bucketed into label/message/log-like |
| `captures/*.xml` | Guest `uiautomator` dumps (home, login, search, results, filter, detail). Screenshots stayed in `.work/xianyu/translation/crawl/` |
| `translation-drafts/` | The English drafts, already merged into `en.tsv`, plus the batch list |
| `tools/` | Dart attribution/classification scripts, Flutter xref scripts, `snap.sh` (needs `ANDROID_SERIAL`), `merge-dict.py` |

Not archived because they are derived from the app and large: decoded resources (`apktool-base/`), decompiled sources, and the Dart analysis
under `.work/xianyu/`. They can be regenerated from the original archive with apktool and JADX.
