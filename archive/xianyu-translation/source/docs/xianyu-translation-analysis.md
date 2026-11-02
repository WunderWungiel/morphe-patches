# Xianyu 7.28.86.1 English interface translation: analysis

Status: **Java text-sink layer implemented, not yet device-tested (2026-11-02)**. The Flutter, resource and web layers do not exist yet. Findings below come from static analysis of the original archive plus a guest-only device crawl on a Samsung SM-S931B. Raw inventories and captures stay in ignored `.work/xianyu/translation/`.

## Scope

Translate interface text only (tabs, buttons, search bar, filters, dialogs, toasts, login, settings, empty states). Product titles, descriptions, seller names and chat content stay unchanged. The goal is every visible interface string.

## Guest crawl limits

The owner has no Xianyu account, so only guest-reachable screens were captured: home, 同城 (screenshot only), login and its 更多 sheet, search activation, results, filter panel, product detail. Login gates 我的, 消息, 卖闲置, the home category entries, 签到 and 更多 on the results page. Logged-in screens (settings, orders, chat, publish, profile) can only be inventoried statically; their coverage cannot be verified on a device.

## Two UI stacks

| Stack | Seen on | Text path |
| --- | --- | --- |
| Android views | home, tab bar, results list, login, permission screens, dialogs | `TextView`, `Toast`, dialog builders |
| Flutter (`FishFlutterBoostActivity`, `...TransparencyActivity`) | search activation, filter panel, product detail | `ParagraphBuilder::addText` |

Weex (`WXText`) and WindVane WebViews (`WVUCWebViewClient.onPageFinished`) are present in the decompiled app but were not reached as a guest.

## Static inventory

| Source | Chinese strings |
| --- | --- |
| `strings.xml` (apktool) | 1,983 unique |
| Layout literals (`text`/`hint`/`contentDescription`) | 770 unique in 740 layouts |
| Java literals passed directly to UI sinks (`setText`, `Toast`, `setTitle`...) | 921 unique; a lower bound, since many reach sinks through variables |
| Dart object pool, UI-like (labels and messages) | about 3,350 of 4,108 attributed rows |
| Merged master list | 6,320 distinct strings |

Dart pool strings are attributed to a package by the nearest preceding `package:` pool entry. Against 223 strings verified through assembly references this agrees on the package 199 times; the misses are neighbouring packages (`idlefish_im` / `idlefish_im_core`). Largest UI packages: `idle_publish`, `idle_goods`, `idlefish_im`, `idle_trade`, `fwn_idlefish`, `idle_search`.

## Findings that shape the design

- **Dart strings are fragments.** The pool holds pieces such as `人在玩`, `人表态`, `发现你近期常搜“`; the visible string is composed at run time. Flutter translation therefore needs `{n}`-style templates, and some composites that mix fixed text with user content cannot be translated exactly.
- **Compound Java/server strings** such as `7小时前发布|0.1万公里以内`, `2人小刀价657人想要` and `包邮48小时发货` need templates and `|`-separated segment handling.
- **Flutter accessibility labels** contain U+200B between every character. Strip them before matching if accessibility text is translated. Paragraph text was not confirmed to have them.
- **Server-sent labels** (filter titles, product attribute names, category chips, hot keywords) vary by category and cannot be fully enumerated. Exact-match dictionary coverage will be incomplete for them.
- **Text baked into images** (`省钱神券`, `严选`, `包邮` badges) cannot be translated by a text hook.
- Everything in the 24 multi-line resource values was skipped by the TSV export and still needs handling.

## Flutter hook target (feasibility)

`libflutter.so` (ARM64, SHA-256 `89b1e6b77316291c16a9b6ca18fa9a3b42f6edde6945c07500372ce20e791548`) registers Dart natives in code, not data tables: each name is loaded with `ADRP`+`ADD` and passed with its length. For `ParagraphBuilder::addText` (length `0x19`):

- Name reference at `0x627690`; the registered callback is the thunk at `0x62e770`.
- The thunk reads the Dart string argument into a `std::string`, runs a UTF-8 conversion/validation helper (`0x38f98c`, status `0xf` is the expected preflight overflow), then calls a virtual-call stub at `0x83a5ec` that dispatches to vtable slot `0x28` of the paragraph builder held at `receiver+0x28`.
- Note: this segment's file offset differs from its virtual address (`0x31c340` vs `0x320340`); use virtual addresses for ADRP maths and subtract `0x4000` for file offsets.

Hooking either the thunk or the virtual `AddText` call is feasible. Which one, and whether the string reaching it is UTF-8 or UTF-16, must be pinned down by disassembly and a device test before writing the hook. This is not yet validated.

## Open items

1. Decide the hook point and string encoding for Flutter (above).
2. Classify the remaining Java literals that reach UI sinks indirectly.
3. Draft English translations and a glossary; the master list's `en` column is empty.
4. Handle the 24 multi-line resource values.
5. Identify where Weex and WebView text enters, and test on a device if a reachable screen is found.

## Java text-sink patch (implemented, packaging-validated)

`Translate interface to English` (not selected by default) rewrites call sites so text passes through `UiTranslator` first: `TextView.setText(CharSequence[, BufferType])`, `TextView.setHint`, `View.setContentDescription`, `Toast.makeText` and `Toast.setText`. Instance calls become static calls with the same registers (`TextSinks` in the runtime extension). Calls are rewritten only when the declaring class derives from a framework text or view class, resolved through the app's own class graph. `invoke-super`, resource-id overloads, accessibility-node and non-text `setText` methods are left alone. Runtime helper classes are never rewritten.

Against the original archive the rewriter redirects 4,930 call sites in 1,984 of 110,728 classes: 4,268 `setText`, 353 `Toast.makeText`, 231 `setContentDescription`, 70 `setHint`, 8 `Toast.setText`. Morphe Desktop applies it alone and together with the search and sharing patches (`--validate`, 1,986 changed classes in the combined run). The patch requires all 11 original DEX hashes (`XianyuBuild.dexSha256ByName`) and bundles the dictionary as `assets/morphe/xianyu/en.tsv`. This has not been installed or run on a device, and not every sink is covered yet (dialog builders, `Activity.setTitle`, notifications, `append`, and resource-id overloads, which need the planned resource patch).

## Resource layer and first device feedback (2026-11-02)

The first on-device test of the Java sink patch translated the bottom bar, home chips, results tabs and sort bar, and left the login page, the yellow Sell button, the guest banner, the search activation page and many other labels in Chinese. Static tracing explains the gaps: the login page and the Sell button are resource strings and layout literals (`activity_no_privacy_login.xml`, `fish_fragment_user_login.xml`, `dynamic_main_post_layout.xml`), the search activation page is Flutter, and strings such as `赶快登录打开新世界吧`, `鱼币抵钱` and `省钱神券` appear nowhere in the app's code, resources or Dart pool, so they are server-sent or baked into images.

The patch now also edits resources at patch time (`ResourceTextEdits`): `<string>` values, array and plural items, and literal `text`/`hint`/`contentDescription`/`title`/`summary`/`label` attributes in all `layout*`, `menu*` and `xml*` files (2,694 files; resource references are kept). `UiTranslator` also translates whole-string matches of styled text (keeping spans that cover the whole text) but never `Editable`/`EditText` content or text with partial clickable spans. The dictionary grew from 146 to 968 entries, resource strings first. About 5,300 inventory strings are still untranslated; the Flutter hook, server-sent text and baked-in images remain open.
