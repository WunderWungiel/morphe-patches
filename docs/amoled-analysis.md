# AMOLED dark theme analysis

The optional **AMOLED dark theme** patch is deselected by default (`default = false`). Its name follows [hxreborn’s AMOLED patches](https://github.com/hxreborn/morphe-patches). It changes the existing dark theme; select dark mode in the app settings to use it. It has no premium dependency.

## Analyzed build

The input is eduVULCAN `26.08.00 (G)` / `1017`, ARM64, minimum SDK 32, using Dart 3.13.4 with compressed pointers. See [native analysis](native-analysis.md) for the archive hashes and ELF mapping. Executable file offsets equal virtual addresses in this build.

| Native library state | SHA-256 |
| --- | --- |
| Original | `462b29716ace7bb6c6dde03ab01ec2bed5447df999d7d1f491164288f9140cce` |
| AMOLED alone | `5a7e414e6424e8ab48e85102529be500cc347848b97715cea8e50f9cd52d113d` |
| Premium alone | `8f4fe8cdbb494a644fb3207e3e363436810befdb3b4232e7a2819611e94aafaa` |
| Premium and AMOLED | `1b48facda087d14cb6db0b0b9c566453f9ae8da2077266c3d2731a96a24be80d` |

## Theme edits

Blutter at `fe935fd003462a8e124b99e0c5a5aef5a28de5fc` (the same Dart 3.13 support change used for premium analysis) identified `ModernThemeProvider`, `EduVulcanThemeProvider` and the stock legacy/high contrast providers. Modern dispatch selects the high contrast provider separately; the ordinary theme and color guide use `EduVulcanThemeProvider`. The stock provider similarly delegates to legacy or high contrast.

The edited loads are reached only through the dark branches of `isLightMode` checks. The original eight edits replace ARM64 ADD/LDR pairs with pairs targeting the existing opaque black Color object at `PP+0x9b10` (`Color@106db51`). This object has alpha 1, RGB 0 and sRGB color space. The original dark colors are `#121212` (`PP+0x13348`) and `#2a2835` (`PP+0x14688`). The destination register is preserved. Shared color objects and pool entries are not modified. The home background correction below also bypasses a dynamically allocated Color, and its card edits select a contrasting gray.

| File offset | Function | Dark palette load |
| --- | --- | --- |
| `0xfb68d4` | `EduVulcanThemeProvider.getColorGuide` | Home background, x2, black plus branch to `0xfb6920` |
| `0xfb689c` | `EduVulcanThemeProvider.getColorGuide` | Normal home cards, x2, `#2a2835` |
| `0xfb6934` | `EduVulcanThemeProvider.getColorGuide` | Rearrangement home cards, x3, `#2a2835` |
| `0xf70968` | `EduVulcanThemeProvider.getThemeFromStyle` | Canvas, x6 |
| `0xf70a3c` | `EduVulcanThemeProvider.getThemeFromStyle` | Snackbar surface, x6 |
| `0xf70ab0` | `EduVulcanThemeProvider.getThemeFromStyle` | Background and surface, x4 |
| `0xf70b34` | `EduVulcanThemeProvider.getThemeFromStyle` | Navigation background, x1 |
| `0xf6ef50` | `LegacyThemeProvider.getThemeFromStyle` | Canvas, x6 |
| `0xf6efd8` | `LegacyThemeProvider.getThemeFromStyle` | Background and surface, x5 |
| `0xf6eff4` | `LegacyThemeProvider.getThemeFromStyle` | Snackbar surface, x6 |
| `0xfb54dc` | `LegacyThemeProvider.getColorGuide` | Dark background, x3 |

In the modern provider, the background/surface local at `fp-0x60` feeds both `background` and `surface` in `ColorScheme.fromSeed`. `GenericDomainScreen` paints its background from the theme’s color scheme. The navigation edit feeds `BottomNavigationBarThemeData.backgroundColor`. Light branches, foreground colors, accents, borders, transparent colors and the separate high contrast provider are preserved. App-specific colored indicators and other decorative surfaces retain their existing colors.

`AmoledNativePatch.kt` contains unique exact instruction signatures with 32 bytes of preceding context. The three home signatures are 96 bytes. Most original signatures are 64 bytes; the legacy background and snackbar signatures need 192 and 128 bytes respectively to distinguish similar compiled functions. All sites resolve against the unmodified input before any edit is applied.

## Home screen background and card contrast

Device feedback confirmed the original patch made the toolbar, calendar and plans black but left the home background gray/blue. The dashboard uses `AppColors._colorguide` rather than the Material background for this area.

`_DashboardV3BodyState.build` loads `ColorGuide.field_df` at `0xbba718` for the main content decoration. Banner wrappers, the date row and the edit button use the same field at `0xbbb0a8`, `0xbbb204` and `0xbbb934`. In `ColorGuide`’s constructor, `field_df` is populated from `fp-0x38`, loaded from the positional argument at `fp + w9*4 + 0xf0`. The modern caller supplies 52 arguments (51 positional plus `barierColor`), so `w9` is 2, making this the caller’s `SP+0xe8` value: the local at `fp-0xe8` in `EduVulcanThemeProvider.getColorGuide`.

That local is initialized on the light path from the existing `#f2f2f2` color. The dark path allocates a Color with alpha `252/255` and RGB `#2b2735`. At `0xfb68d4`, the replacement loads existing opaque black into x2 and branches from `0xfb68dc` to the join at `0xfb6920`. The store to `fp-0xe8` and the subsequent `isLightMode` test remain intact; x0 still contains the incoming boolean because the replacement neither calls nor changes x0. The skipped allocation’s restore of x0 is consequently unnecessary. The light path retains its original color and jumps directly to that same join.

Normal home tiles read `ColorGuide.field_d3`, confirmed in `HomeworkTile` at `0xd684c0`, `GradeSummaryTile` at `0xd67174`, `ExamTile` at `0xd65b28` and `MessagesTile` at `0xd6c590`. For example, homework stores that color in `fp-0x28`, then assigns it to `BoxDecoration.color` at `0xd68514`. The constructor sources field_d3 from its `fp-0x10` local, originally loaded from `fp + w9*4 + 0x118`. With the same argument layout this is the caller’s `SP+0x110`, populated from `fp-0xd0`. Its dark initializer at `0xfb689c` now loads existing opaque gray `#2a2835` from `PP+0x14688` into x2. The adjacent light initializer still selects white.

The rearrangement decoration reads `ColorGuide.field_db` at `0xbbabcc` and copies its RGB channels into the card fill. `_buildReorderableContent` constructs this decoration only while rearranging; the normal path at `0xbbadb8` supplies no such decoration. The constructor sources `field_db` from its `fp-0x40` local, corresponding to the modern caller’s `SP+0xe0` / `fp-0xe0` value. Its dark initializer at `0xfb6934` now loads the same `#2a2835` pool entry into x3. Normal and rearrangement cards therefore share their dark surface color; each retains its original light initializer. The working home background edit at `0xfb68d4` is unchanged.

The new hashes in the reference table cover all eleven edits. Earlier AMOLED outputs are not registered as acceptable inputs: apply the updated bundle to the complete original app.

## Composition and validation

`NativePatcher.kt` shares the existing length, fingerprint, non-overlap and complete input/output hash validation between the two patches. Each patch explicitly registers the exact input/output hash pair for the case where the other patch has already run. This supports either execution order without a dependency. Unknown modified libraries are rejected, and the default premium-only output stays unchanged. Reapplying the same patch is rejected.

Validation on 2026-10-28: Capstone 5.0.9 independently decoded the original eight instruction pairs and all three home screen edits. Independent byte edits produced the hashes above. `EDUVULCAN_TEST_XAPK=/path/to/original.xapk ./gradlew build generatePatchesList --no-daemon` passed all 14 tests, including both native integration tests. Integration verified AMOLED alone, premium alone, both patch orders, exact black loads, the matching gray card loads, the normal and rearrangement card fill locals, the home branch destination and preserved light branches, rejection of unknown/already themed inputs, input preservation and preservation of every byte outside the registered edits. The generated catalog records `default: false` and the analyzed version/code/ABI only.

The Desktop/Manager bundle builds successfully. Device feedback validated the toolbar, calendar, plans and corrected home background. The revised normal-card contrast and light/dark switching still require device validation. No original or modified app archives are included in the repository.
