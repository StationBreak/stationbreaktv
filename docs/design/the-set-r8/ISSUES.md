# Proposed PR sequence: StationBreak redesign ("The set")

Small, independently shippable PRs (25 PRs total; PRs 24 and 25 added Dec 31, 2026 for the channel logos; former PRs 4 & 5 merged so the clock never vanishes between PRs). Each PR leaves the app working and never mixes amber focus with legacy lime focus on the same screen. Spec: `SPEC.md`. References: `refs/` (Round 8 references in `refs/round-8/` supersede C7 / Round 7 wherever they differ).

Order: guide first (tokens → frame asset → guide colours/focus → upper row + footer → grid → dial), then slates, then settings, then live chrome, then clean-up.

---

## Guide

### PR 1: Design tokens (`SetColors` & `SetFocus`), static fonts, and `TypeScale`
- **Scope:** Add a new `SetColors` and `SetFocus` token set alongside legacy `GuideColors` / `FocusStyle` (SPEC §2) — night & day palettes (day focus `#B86A00`, day progress `#17876B`, `2 dp` outline in both appearances), jadeite rim gradient, shape/spacing/safe-area tokens. Bundle **static** 400/500/600/700/800 `.ttf` files for Jost and Plus Jakarta Sans (minSdk 25 cannot use Compose variable fonts) with OFL licences, `core/ui/FONTS.md`, and `fonts.sha256`; verify `tnum` in the static exports (fall back to Space Mono for clocks/numbers if absent). Check bundled Ranchers glyph coverage for shipped locales. Replace `TypeScale.Min` with `TypeScale.Floor = 12.sp` (labels ≤ 3 words) and `TypeScale.Min = 14.sp` (sentences), and update `TypeScaleTest` and `DESIGN.md` in the same PR. No screen changes yet.
- **Acceptance:** Tokens match SPEC §2. Static fonts load cleanly on API 25 (e.g. Insignia Fire TV). `TypeScaleTest` and existing tests pass. Zero visual change on any screen.
- **Reference:** `refs/round-8/guide-c8-night-first.png`, `refs/round-8/guide-c8-day.png`
- **Depends on:** none

### PR 2: Tube frame assets (xhdpi WebP) and `TubeFrame`
- **Scope:** Add `assets/tube/drawable-xhdpi/*.webp` (lossless WebP only; no `drawable-xxxhdpi`) for guide (`686 × 416`) and slate (`1760 × 910`) sizes, night and day, to `core/ui`. Add `TubeFrame` composable with the pillow opening clip path (for Compose content) and overlay placement from `tube-manifest.json`. For video (`SurfaceView`), size the video to the opening bounding box and mask with `_bezel` opaque corners (`_bezel`, video, `_glass`). Add a preview/screenshot test.
- **Acceptance:** Overlay aligns with opening; drop shadow is unclipped; guide tube renders at `686 × 416 px` and slate tube at `1760 × 910 px` on 1080p; decoded bitmap footprint stays xhdpi-only. Not yet wired to screens (or behind debug flag).
- **Reference:** `refs/frame/c4-corners-2x.png`, `refs/round-8/guide-c8-night-first.png`, `refs/round-8/standby-night-r8.png`
- **Depends on:** PR 1

### PR 3: Guide colours, type and `SetFocus` migration
- **Scope:** Migrate **the guide only** onto `SetColors` and `SetFocus` (leave legacy `FocusStyle.kt` and `LocalGuideColors` untouched so setup, settings, and live chrome keep their existing look until their own PRs). Switch guide text to Jost (titles) and Plus Jakarta Sans (UI). Apply `2 dp` amber focus outline (`#FFB838` night / `#B86A00` day), `focusFill`, and lamp bar. Hold grid cell title weight at `700` on focus.
- **Acceptance:** Guide uses the set palette in night and day with exactly one amber focus. Untouched screens (settings, setup, live chrome) show zero amber/lime mixing.
- **Reference:** `refs/round-8/guide-c8-night-first.png`, `refs/round-8/guide-c8-day.png`
- **Depends on:** PR 1

### PR 4: Guide layout — upper row and footer (merged PRs 4 + 5)
- **Scope:** Remove the top bar (and its clock) and add the deck footer in the same PR so the clock never disappears. Upper row `416 px` tall: info panel 3/5 (`1030 px`) and Now Playing tube 2/5 (`686 × 416`, `TubeFrame(Guide)`) with `44 px` gap. Info panel meta/facts/time/synopsis at `14 sp`, synopsis max 4 lines (5 without episode line), jade progress (`#2BB592` night / `#17876B` day), later start time in `textMuted72` (no amber). Footer inside deck: `14 sp` hint labels (`OK` Watch, conditional `◀` About this channel only on first cell, `Back` Open the menu) with jade key caps left; horizontal brand wordmark (`40 px` tall in `67 px` reserved box) and `14 sp` clock right. Keep all text, key caps, and focus inside `ScreenLayout.safeArea(LocalScreenFit)`.
- **Acceptance:** Measurements match SPEC §4.1 within 2 px. Now Playing overlay always names the playing programme. `◀ About this channel` appears only when the focused cell is first in its row. Clock updates each minute. Safe area respected in both Safe and Edge modes.
- **Reference:** `refs/round-8/guide-c8-night-first.png`, `refs/round-8/guide-c8-night-later.png`, `refs/round-8/guide-c8-day.png`
- **Depends on:** PR 2, PR 3

### PR 5: Guide grid — 2-hour window, 5 rows, 84 px pitch & D-pad rules
- **Scope:** Jade time bar with four half-hour labels across a 2-hour window; 5 channel rows at **`84 px (42 dp)` pitch** (`66 px` cell + `18 px` gap, `28 px` line height, no vertical cell padding); logo bays; jade elapsed tint; coral now-line; `textMuted72` episode codes (never amber); cell title weight held at `700`; cap grid text at font scale 1.0 (or verify 1.3 without clipping). **Keep channel numbers visible in `ChannelCell` until PR 6 adds the dial.** Implement full D-pad rules (SPEC §4.1): `▶` at window edge pans 30 min (stops at +6 h), `◀` stops at now, `▲/▼` wrap at list ends, cells under `56 dp` inner width show `•••` even when focused.
- **Acceptance:** Window is 120 minutes, 5 rows = `402 px`, zero non-focus amber, channel numbers still visible, D-pad edge pan / wrap / short-cell `•••` all verified.
- **Reference:** `refs/round-8/guide-c8-night-first.png`, `refs/round-8/guide-c8-night-later.png`, `refs/round-8/guide-c8-day.png`
- **Depends on:** PR 3, PR 4

### PR 6: Channel dial
- **Scope:** Add the `116 × 412 px` brass `ChannelDial` at the left of the deck (`y 550`), numbers aligned to row centres (`y 588 + 84n`), `14 sp` Jost numbers (`16 sp` focused), **no zero-padding**, amber highlight stroke + pointer sharing the focused cell's single focus. Remove temporary channel numbers from `ChannelCell`. Ease `150 ms` on single steps only; snap with no tween on held keys.
- **Acceptance:** Dial numbers align with row centres with zero top-box clipping; no zero-padding (`"8"`, not `"008"`); single step eases 150 ms, held key snaps.
- **Reference:** `refs/round-8/guide-c8-night-first.png`, `refs/round-8/guide-c8-day.png`
- **Depends on:** PR 5

---

## Slates

### PR 7: Stan bezel in `StanPainter`, outlined assets and size rule
- **Scope:** Draw the jade face bezel in `core/ui/.../stan/StanPainter.kt` **between the cream cabinet and the face** so animations keep working (S4a thin when rendered height `≥ 180 dp`, S4b bold when `< 180 dp`). Add the static outlined VectorDrawable/SVG assets for Stan (all moods, night & light) and wordmarks (horizontal S4b, stacked night & day).
- **Acceptance:** No `<text>` in any wordmark or Stan Zs/"?" asset. Stan's shape unchanged from `art/brand`. `StanPainter` draws S4a/S4b cleanly at the 180 dp boundary without breaking animation.
- **Reference:** `refs/round-8/standby-night-r8.png`, `refs/round-8/signin-night-r8.png`
- **Depends on:** PR 1

### PR 8: Backdrop setting data and 1x assets
- **Scope:** Add 1x backdrop assets B1 (Jade glow) and B2 (Starburst), night and day (`.png` + `.svg`; no `@2x.png`). Add stored Backdrop preference (DataStore), default Jade glow. No UI yet.
- **Acceptance:** Default is Jade glow; choice survives restart; no `@2x` backdrops bundled.
- **Reference:** `refs/final-b1/standby-night.png`, `refs/final-b2/standby-night.png`
- **Depends on:** PR 1

### PR 9: Slate template (`SlateScaffold`)
- **Scope:** `SlateScaffold`: chassis background, large `TubeFrame(Slate)` at **`x 80, y 46`, `1760 × 910`** (opening `1655.6 × 814.6`), chosen backdrop in opening, optional `SignOffRow` at `y 970` with wordmark and clock inset to `safe.left` / `safe.right` (`96..1824 px` under Safe).
- **Acceptance:** Matches `standby-night-r8.png` frame and safe-area sign-off placement. No city skyline image referenced.
- **Reference:** `refs/round-8/standby-night-r8.png`
- **Depends on:** PR 2, PR 7, PR 8

### PR 10: Stan station screens
- **Scope:** Stand-by (tuning, warming up, building), off air, technical difficulties, no signal, nothing on the air, nothing on the shelf on `SlateScaffold` with Stan S4a (`≥ 180 dp`) and live Ranchers headlines.
- **Acceptance:** Each screen matches its reference in both backdrops and appearances. Wording unchanged.
- **Reference:** `refs/round-8/standby-night-r8.png`, `refs/final-b1/off-air-*.png`, `technical-difficulties-night.png`, `no-signal-night.png`, `nothing-on-the-air-night.png`, `nothing-on-the-shelf-night.png`
- **Depends on:** PR 9

### PR 11: Splash, launch check and first sync
- **Scope:** Splash and launch check without `SignOffRow`; first sync with jade progress bar. Outlined stacked wordmark (night & Phil-approved day version).
- **Acceptance:** Matches references; outlined stacked wordmark renders crisply in night and day.
- **Reference:** `refs/final-b1/splash-*.png`, `loading-checking-server-night.png`, `loading-first-sync-*.png`
- **Depends on:** PR 9

### PR 12: Station IDs and Coming up
- **Scope:** Classic, Split Card, Teaser station IDs and Coming up next on `SlateScaffold` with `STATIONBREAK` bug.
- **Acceptance:** Matches references; channel marks unchanged.
- **Reference:** `refs/final-b1/station-id-*.png`, `coming-up-next-*.png`
- **Depends on:** PR 9

### PR 13: Welcome and setup step 1 (server)
- **Scope:** Migrate onboarding scaffold onto `SetColors` / `SetFocus` inside `SlateScaffold` on washed backdrop; welcome; server step; small Stan S4b with live Ranchers speech bubble; `2 px` resting borders; amber caret at field **start**; IME opens on `OK` only (not on focus).
- **Acceptance:** Matches references. One amber focus. IME does not cover `Test` on entry. Caret starts at left.
- **Reference:** `refs/final-b1/welcome-night.png`, `setup-step1-server-night.png`
- **Depends on:** PR 9

### PR 14: Setup error and can't connect
- **Scope:** Error states with coral badge, `Retry` focused, `2 px` resting borders.
- **Acceptance:** Matches references; heading and buttons fully inside the tube.
- **Reference:** `refs/final-b1/setup-error-night.png`, `launch-cant-connect-night.png`
- **Depends on:** PR 13

### PR 15: Sign in and Quick Connect
- **Scope:** Sign-in form and Quick Connect code screen. Implement full sign-in focus matrix (SPEC §4.3: Username → Password → Show on Right → Sign in → Quick Connect last), `2 px` resting borders, caret at start, IME on `OK` only.
- **Acceptance:** Single amber focus on Username at entry with caret at start; full focus matrix tested; matches `signin-night-r8.png` and `quick-connect-night.png`.
- **Reference:** `refs/round-8/signin-night-r8.png`, `refs/final-b1/quick-connect-night.png`
- **Depends on:** PR 13

### PR 16: Libraries step and unmocked setup dialogs
- **Scope:** Step 3 libraries with `Continue` and `"Use my collections"` switch **pinned outside** the scrollable list; reuse setup panel, tube, washed backdrop and `SetFocus` for certificate trust prompt, Plex server picker, and cleartext dialog.
- **Acceptance:** Libraries matches reference; `Continue` and switch stay reachable regardless of list length; trust/Plex/cleartext dialogs match setup style with one amber focus.
- **Reference:** `refs/final-b1/setup-step3-libraries-night.png`
- **Depends on:** PR 13

---

## Settings

### PR 17: Settings panel shell
- **Scope:** Migrate `LeftSheet` / settings onto `SetColors` / `SetFocus`: consistent **`460 dp`** width on hub and all sub-pages (`Sheet.Width = 446.dp` from safe edge), text & focus inset to `safe.left`, jade header with breadcrumb & title, dimmed guide behind, `14 sp` help text and key hints in footer.
- **Acceptance:** Panel width never jumps between hub and sub-pages; text/focus stays inside 5% safe area under `ScreenFit.Safe`.
- **Reference:** `refs/round-8/settings-picture-night-r8.png`, `refs/round-8/settings-hub-night-r8.png`
- **Depends on:** PR 3

### PR 18: Settings rows, value rows and `OK` behaviour
- **Scope:** Row styling, `2 dp` amber focus with lamp bar, value rows with `14 sp` values, `‹ ›` and dots. Unfocused rows use `textSecondary` arrows and `jadeHighlight` active dot; amber on focused row only. `OK` cycles and wraps on value rows (`◀/▶` stop at ends); `OK` opens on hub.
- **Acceptance:** Matches Round 8 Settings references; zero amber on unfocused rows; `OK` wrap and `◀/▶` stop verified.
- **Reference:** `refs/round-8/settings-picture-night-r8.png`, `refs/round-8/settings-hub-night-r8.png`
- **Depends on:** PR 17

### PR 19: Backdrop row in Settings › Picture
- **Scope:** Add Backdrop after Screen fit, values Jade glow / Starburst, with `14 sp` help text. Row order: Appearance, Screen fit, Backdrop, 4:3 picture frame, CRT look.
- **Acceptance:** Changing Backdrop updates every slate. Order matches reference.
- **Reference:** `refs/round-8/settings-picture-night-r8.png`
- **Depends on:** PR 8, PR 18

### PR 20: Support and Pro
- **Scope:** Restyle Support StationBreak (left panel per Q4, inside safe area) and StationBreak Pro (inside large tube with small Stan S4b bottom right per Phil-approved Q5).
- **Acceptance:** Matches references and Q4/Q5 decisions.
- **Reference:** `refs/final-b1/support-stationbreak-night.png`, `pro-purchase-night.png`
- **Depends on:** PR 9, PR 17

---

## Live chrome (always night tokens)

### PR 21: Live banners
- **Scope:** Migrate Tune banner, Select banner, and Channel flip bar onto `SetColors` (night tokens always) and `SetFocus` over video, inside safe area. Implement Select banner D-pad rules: `◀/▶` across Info, Last, chips; `▲/▼` unchanged; auto-hide pauses while a picker is open; `Back` closes picker then banner.
- **Acceptance:** Always renders in night tokens regardless of Day setting. One amber focus on Select banner. Auto-hide pauses when picker opens.
- **Reference:** `refs/final-b1/live-tune-banner-night.png`, `live-select-banner-night.png`, `live-channel-flip-night.png`
- **Depends on:** PR 3

### PR 22: TrackPicker, ProgramInfoOverlay, TransportStrip & PictureLabelBar
- **Scope:** Restyle all four surfaces to SPEC §4.5 (always night tokens, `16 sp` primary text, `2.5 px` jadeite rim, `SetFocus`):
  - `TrackPicker`: `340 dp` popover above chip (clamped to safe area), `panelRaised`, Jost 16 sp header, `≥ 40 dp` rows (max 7 + scroll fade), `10 px jadeHighlight` playing dot, `14 sp` "Brief pause", `2 px jadeHighlight` outline on opening chip while open.
  - `ProgramInfoOverlay`: `515 dp` bottom-left at `safe.left`, `panel` at 96%, reuses guide info panel, `14 sp` scrollable synopsis with `24 dp` fade, `Back` Close + conditional `▲▼` Scroll, hides banner, no focus.
  - `TransportStrip` & `PictureLabelBar`: top-left `(safe.left, safe.top)`, `36 dp` pill, `panel` 92%, `2 px` rim, `16 sp` `tnum`, hollow `jadeHighlight` behind-live bead, `20 dp jadeHighlight` seek spinner, no focus.
- **Acceptance:** Matches Round 8 live-chrome references; only one amber focus when TrackPicker is open; zero amber on ProgramInfoOverlay / TransportStrip / PictureLabelBar.
- **Reference:** `refs/round-8/live-track-picker-night.png`, `refs/round-8/live-info-overlay-night.png`, `refs/round-8/live-transport-strip-night.png`
- **Depends on:** PR 21

### PR 23: Clean-up
- **Scope:** Delete legacy `FocusStyle.kt`, old `LocalGuideColors` / palette values, and any remaining city skyline artwork once all screens have migrated to `SetColors` / `SetFocus`.
- **Acceptance:** Zero references to skyline, legacy lime focus, or old focus helpers remain. Build and full test suite pass.
- **Reference:** all
- **Depends on:** all above

## Channel logos (added Dec 31, 2026)

### PR 24: Channel logo lettering redraws and the 033 name remnant
- **Scope:** Replace the channel-logo masters and renders for the ten option A redraws (002, 099, 212, 236, 264, 272, 276, 308, 424, 520) with the files in `../channelmarks-fixes-2026-12-31/svg/` and `svg-mono/`, by updating the generator `scripts/channelmarks/v2/` (`round1.py`, `round2.py`, `round4.py`, `round6.py`, `round7.py`, `round8.py`; patched copies are in `../channelmarks-fixes-2026-12-31/generator/`), then rebuild the PNGs with `build.py --png core/ui/src/main/assets/channelmarks` and regenerate `core/ui/channelmarks.sha256`. Also clear the 033 naming remnant: generator name for 33 becomes `Tots' Odds & Ends` (066 `Kids' Odds & Ends`, 099 `Teens' Odds & Ends`, matching the catalog); keys and file slugs stay as they are. Fix any other place that still calls 033 "Kids' Odds & Ends" (list in the Dec 31 report). No logo is recoloured, plated, renamed in its art, or given a new symbol.
- **Acceptance:** Smallest text at guide-bay size is at least 6.5 px on all ten (7 px or more on eight; 099 6.8, 308 6.6). Icons, colours and compositions otherwise unchanged; `CatalogMarksDriftTest` and the manifest test pass; 033 shows as Tots' Odds & Ends wherever it is named.
- **Reference:** `../channelmarks-fixes-2026-12-31/before-after.png`
- **Depends on:** none (asset-only; can land any time)

### PR 25: Corner-bug scrim
- **Scope:** Draw a soft dark scrim behind the one-colour channel logo when it is shown as the corner bug over video, per SPEC §9.4: black ellipse, 59% alpha, extending 26 px horizontally and 22 px vertically beyond the 120 x 68 bug box, Gaussian blur 16 px, fading with the bug. Guide logo bay unchanged.
- **Acceptance:** White corner bugs read over bright video; no hard edge; scrim fades with the bug; guide bays unchanged.
- **Reference:** `../channelmarks-review/options/v2/bug-scrim.png`, `../channelmarks-fixes-2026-12-31/before-after.png`
- **Depends on:** none
