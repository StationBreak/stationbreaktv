# StationBreak redesign: build spec ("The set")

Status: the redesign was approved across the board by Phil on Dec 30, 2026, and updated after the Dec 30 design review (`/workspace/impeccable-review-2026-12-30/FINDINGS.md`). This spec turns the approved static mocks into something the engineering side can build in small PRs. The PR order is in `ISSUES.md`.

Code baseline: `StationBreak/stationbreaktv` at `9cca5dc` ("feat(live): On Demand playback engine for Play now (#1924)", Dec 30, 2026, 5:12 PM ET). Line numbers are left out on purpose because they move.

## 0. Sources and how to read this spec

| What | Approved source | Copy in this pack |
|---|---|---|
| Guide, "C8" (post-review, night 1st/later cell & day) | `overhaul-mocks/round-8/guide-c8-*.png` (built by `round-8/build_round8.py`) | `refs/round-8/guide-c8-night-first.png`, `guide-c8-night-later.png`, `guide-c8-day.png` |
| Guide, "C7" (pre-review baseline) | `overhaul-mocks/round-6/jade/variant-c7-*.png` | `refs/guide-c7-night.png`, `refs/guide-c7-day.png` |
| Moulded tube frame | C4 work, `round-6/jade/ref/c4-corners-2x.png`, Admiral reference photo | `refs/frame/` |
| Slates, default backdrop B1 "Jade glow" | `overhaul-mocks/round-7/final-b1/` (33 screens) + `round-8/standby-night-r8.png`, `signin-night-r8.png` | `refs/final-b1/`, `refs/round-8/` |
| Slates, backdrop B2 "Starburst" | `overhaul-mocks/round-7/final-b2/` (33 screens) | `refs/final-b2/` |
| Contact sheets | `round-7/contact-b1.png`, `contact-b2.png` | `refs/contact-b1.png`, `refs/contact-b2.png` |
| Settings hub & Picture (post-review, 460 dp) | `overhaul-mocks/round-8/settings-*-r8.png` | `refs/round-8/settings-picture-night-r8.png`, `settings-hub-night-r8.png` |
| Unmocked live chrome (TrackPicker, Info overlay, Transport strip, Picture label) | `overhaul-mocks/round-8/live-*.png` | `refs/round-8/live-track-picker-night.png`, `live-info-overlay-night.png`, `live-transport-strip-night.png` |
| Before/after compare sheets | `overhaul-mocks/round-8/before-after-*.png`, `unmocked-live-chrome.png` | `refs/round-8/` |

When this spec and an older (C7 / Round 7) reference PNG disagree, **Round 8 references and this spec win**.

All programme titles in the references are public-domain samples (The General (1926), Wings (1927), Steamboat Bill Jr., Metropolis, Sherlock Jr., Safety Last!, Big Buck Bunny, Sintel, Tears of Steel, Fantômas, Les Vampires, Nosferatu, The Phantom of the Opera). Nothing from Phil's real library is included.

## 1. Overview

**The set.** The whole app is one mid-century jadeite Bakelite TV set. Every surface is a part of that set: the chassis (page background), moulded panels, the jadeite picture-tube surround, the brass channel dial, the amber pilot lamp (focus) and the coral ON AIR bead.

Rules that apply everywhere:

1. **No city skyline anywhere.** Full-screen slates show one of two backdrops inside the tube: B1 Jade glow (default) or B2 Starburst, chosen in Settings › Picture › Backdrop.
2. **Every full-screen slate sits inside the large jadeite tube** (at y 46, 1760 × 910), with a sign-off row under it (wordmark left, clock right, both inset to the safe area). The splash and the launch check leave the sign-off row off so the wordmark is not shown twice.
3. **Stan appears only on full-screen moments, never on the guide.** Stan's shape is unchanged brand art. The only addition is a jade bezel around his face screen: **thin (S4a) when Stan is drawn 360 px tall or more at 1920×1080 (180 dp or more); bold (S4b) when he is drawn shorter than 360 px (under 180 dp)**, including the small Stan in the wordmark.
4. **Amber is focus only, and each screen has at most one amber focus.** The text caret counts as focus. On the guide, the brass dial's amber highlight stroke and amber pointer are **part of the same single focus** as the focused guide cell. Status lines on slates use a lighter amber, `#FFB86A`, so they are not mistaken for focus. Progress bars are jadeite, episode codes and later start times are dial cream at 72% opacity, and unfocused settings rows use `textSecondary` arrows and a `jadeHighlight` active dot.
5. **Brand lettering vs live Ranchers.** The **outlined-vector rule** covers the wordmark, Stan's sleepy Zs and Stan's "?" — never rely on runtime font loading for those (the live mock showed "Station Brea" when Ranchers failed to load). Slate headlines (`PLEASE STAND BY`, etc.) and Stan's speech bubbles (whose copy is dynamic) are **live text in the bundled Ranchers font**; verify Ranchers glyph coverage for all shipped locales.
6. **Two-tier text floor.** `TypeScale.Floor = 12.sp` (24 px at 1080p) for glanceable labels of 3 words or fewer (key caps, time bar, `•••`, chips, grid titles). `TypeScale.Min = 14.sp` (28 px) for sentences and secondary reading (footer hint labels, info panel meta/facts/time/synopsis, settings help text, settings values, dial numbers). Live chrome primary text (TrackPicker rows, TransportStrip, ProgramInfoOverlay) stays at **`16.sp` (32 px)**. Exception: the 40 px guide footer brand wordmark is brand lettering, not UI copy.
7. **Wording is not changed by this redesign.** Keep existing string resources.

## 2. Design tokens

### 2.0 Units: px, dp and sp

The mocks are 1920×1080 px. Compose for TV lays out a 1080p screen as **960×540 dp**, so:

- **1 dp = 2 px** and **1 px = 0.5 dp** at 1920×1080.
- Text: **sp = px / 2** (at font scale 1.0). So 24 px = 12 sp, 28 px = 14 sp, 32 px = 16 sp, 48 px = 24 sp.
- Every measurement below is given as `px (dp)`. On a 720p TV the same dp values scale down with density.

### 2.1 Colour

Night ("Dark" appearance) is the approved primary palette. Day ("Light") contrast tokens are tuned to pass ≥ 3:1 non-text contrast against `#EBF4F0`.

| Token (suggested Kotlin name) | Night | Day | Used for |
|---|---|---|---|
| `chassis` | `#091411` | `#D6E5DE` | Page background behind panels and the tube |
| `panel` | `#10221D` | `#EBF4F0` | Info panel, guide deck, settings rows (resting) |
| `panelRaised` | `#152D27` | `#F4FAF7` | Raised housings, TrackPicker popover |
| `seam` | `#21463C` | `#B2CEC3` | Panel borders, dividers, footer rule, resting row borders |
| `textPrimary` (dial cream) | `#F4EFE4` | `#0E1F1B` | Primary text |
| `textSecondary` (dial muted) | `#C8D5CF` | `#234038` | Secondary text, hints, unfocused settings arrows |
| `textMuted72` | `#F4EFE4` at 72% | `#0E1F1B` at 72% | Episode codes in guide cells, later-programme start times |
| `focusAmber` (amber lamp) | `#FFB838` (9.59:1) | `#B86A00` (3.67:1) | **Focus only**: 2 dp focus outline, focus lamp bar, focused chevrons, dial highlight stroke & pointer, focused settings arrows & active dot |
| `focusFill` | `#FFB838` at 18% | `#B86A00` at 16% | Fill of the focused cell, row or button |
| `onAmber` | `#160D02` | `#FFFFFF` | Text on a solid amber surface (rare) |
| `coralPilot` | `#E8642C` | `#D44D1A` | ON AIR / NOW bead, now-line, error badge, squiggle under slate headlines |
| `statusAmber` | `#FFB86A` | `#FFB86A` | Slate status line only (for example `TUNING CHANNEL 240`) |
| `jade` | `#1D9B7B` | `#1D9B7B` | Jadeite body colour |
| `jadeProgress` | `#2BB592` (6.41:1) | `#17876B` (3.97:1) | Progress bar fills on guide, slates, Coming up, live banners |
| `jadeHighlight` | `#8DF3D8` | `#17876B` | Bright jade accents, unfocused settings active dot, TrackPicker playing dot & open-chip outline, TransportStrip hollow bead & seek spinner, Support links |
| `logoBay` | `#07100E` | `#0E1D19` | Channel logo bay in the grid (dark in both appearances) |
| `fieldFill` | `#07100E` | n/a (setup is night only) | Text fields, Quick Connect code box |
| `fieldBorder` | `#2E6A58` | n/a | Resting field and button borders on setup screens (2 px) |
| `tubeGlass` | `#040A08` | `#040A08` | Empty picture opening behind content |

**Jadeite rim gradient** (key caps, time bar, settings header, dial rim, live chrome), 132°: `#8DF3D8` 0% → `#2BB592` 18% → `#17876B` 54% → `#0C5040` 88% → `#073128` 100%.

**Migration strategy:** Add a new `SetColors` / `SetFocus` token set alongside the existing `GuideColors` / `FocusStyle`. Migrate one screen at a time so untouched screens never mix amber and lime focus. Delete the legacy tokens and `FocusStyle.kt` in the final clean-up PR.

### 2.2 Typography

| Role | Font | Size px (sp) | Weight | Where |
|---|---|---|---|---|
| Guide detail title | Jost | 48 (24) | 700 | Info panel & ProgramInfoOverlay title |
| Slate headline | Ranchers (live font) | 120–128 (60–64) | Regular | PLEASE STAND BY, GONE TO BED, etc. |
| Setup / panel heading | Jost | 64–84 (32–42) | 700 | Welcome, setup steps, Support, Pro |
| Settings title | Jost | 44 (22) | 700 | "Picture", "Settings" |
| Live chrome primary | Plus Jakarta Sans / Jost | 32 (16) | 600–700 | TrackPicker header & rows, TransportStrip, PictureLabelBar |
| Setup body | Plus Jakarta Sans | 30–32 (15–16) | 500–600 | Setup & Support copy |
| Sentences & secondary UI (`Min`) | Plus Jakarta Sans | 28 (14) | 500–700 | Footer hint labels, info panel meta/facts/time/synopsis, settings help text & values, dial numbers (Jost 28/32), TrackPicker "Brief pause" |
| Glanceable labels ≤ 3 words (`Floor`) | Plus Jakarta Sans | 24 (12) | 500–800 | Key caps, time bar, `•••`, chips, grid cell titles (held at 700), episode codes (600) |
| Brand lettering (outlined) | Ranchers (outlined SVG/VD) | as drawn | — | Wordmarks, Stan Zs and "?" |

- **Static font files required (minSdk 25).** Compose variable font variations require API 26+, so do **not** bundle variable `.ttf` files. Bundle static **400, 500, 600, 700, 800** weights of Jost and Plus Jakarta Sans in `core/ui/src/main/res/font/` with their OFL licences, `core/ui/FONTS.md`, and `fonts.sha256`.
- **Tabular figures (`tnum`).** Verified that both Jost and Plus Jakarta Sans expose OpenType `tnum`; apply `fontFeatureSettings = "tnum"` on clocks, dial numbers, times, scores and countdowns. If a static weight export ever omits `tnum`, keep Space Mono for clocks and numbers.
- **Weight floor:** Body/UI text below 14 sp must weigh **at least 500**.
- **TypeScale & docs:** Replace `TypeScale.Min` (16 sp) with `TypeScale.Floor = 12.sp` (labels ≤ 3 words) and `TypeScale.Min = 14.sp` (sentences). Update `TypeScaleTest` and `DESIGN.md` (reconciling its 10 sp / 13/11 sp notes) in the same PR.
- **Font scaling:** Cap guide grid cell text at font scale `1.0`, or test at `1.3` so two-line cells do not clip.

### 2.3 Shape

| Token | px (dp) | Used for |
|---|---|---|
| `panelRadius` | 26 (13) | Info panel, guide deck, ProgramInfoOverlay |
| `cellRadius` | 14 (7) | Guide cells, settings rows, TrackPicker rows |
| `logoBayRadius` | 12 (6) | Channel logo bay |
| `timeBarRadius` | 12 (6) | Jade time bar |
| `keyCapRadius` | 9 (4.5) | Key caps |
| `buttonRadius` | pill (half the height) | Setup buttons: 72 (36) tall, radius 36 (18); TransportStrip pill: 72 (36) tall |
| `fieldRadius` | 16 (8) | Text fields |
| `bannerRadius` | 22 (11) | Live banners, TrackPicker popover |
| Tube opening | picture-tube "pillow" path, see §3.1 | Both tubes |

### 2.4 Spacing & Safe Area

| Token | px (dp) |
|---|---|
| Visual bleed margin (panels & tubes) | 80 (40) sides, 46 (23) top & bottom |
| `ScreenFit.Safe` (5% safe area) | **96 (48) sides, 54 (27) top & bottom** |
| `ScreenFit.Edge` (1.5% safe area) | 28.8 (14.4) sides, 16.2 (8.1) top & bottom |
| Gap between info panel and Now Playing tube | 44 (22) |
| Gap between upper row and guide deck | 22 (11) |
| Panel inner padding | 18 × 28 (9 × 14) for info panel; 16 × 24 (8 × 12) for deck |

**Safe-area rule:** Panels and tube surrounds may bleed to `80 / 46 px`. **Every text element, focus outline, key cap, and dial highlight must stay inside `ScreenLayout.safeArea(LocalScreenFit)`.**
- Under `ScreenFit.Safe`, settings panel text inset is `safe.left` (48 dp / 96 px), and the slate sign-off wordmark and clock inset to `x = 96 px` and `x = 1824 px`.
- Define `Sheet.Width` from the safe edge as **`446.dp`** on every settings page (hub and sub-pages alike; see §3.8), so `Edge` matches 460 dp and `Safe` grows cleanly without clipping or jumping between pages.
- The large slate tube starts at **`y = 46 px (23 dp)`**, height **`910 px (455 dp)`**, staying cleanly inside the visual margin while keeping the sign-off row at `y = 970 px`.

### 2.5 Focus (`SetFocus`)

| Property | Value |
|---|---|
| Outline | **4 px (2 dp)** `focusAmber` (`#FFB838` night / `#B86A00` day), drawn inside element bounds |
| Fill | `focusFill` |
| Lamp bar | 6 × 40 px (3 × 20 dp), radius 3 (1.5), `focusAmber`, at the left inside the focused guide cell; 6 × 46 (3 × 23) on settings rows; 6 × 44 (3 × 22) on TrackPicker rows |
| Glow | 0 0 0 1 px `focusAmber` at 28% (24% day), plus a soft drop shadow |
| Text weight | **Held at 700 in guide cells** (no 600→800 jump, preventing reflow/ellipsis flips). Settings row labels step 600 → 800. |
| Scale | None (no focus scaling) |
| Count | At most one amber focus per screen (dial highlight + pointer share the focused cell's single focus) |

Buttons on setup screens: focused = fill `#FFB838` at 20%, 4 px (2 dp) amber border, 7 px (3.5 dp) amber lamp bar inside left edge; resting = `2 px` `#2E6A58` border. Text fields: focused = 4 px amber border + amber caret at start; resting = `2 px` `#2E6A58` border.

## 3. Components

### 3.1 TubeFrame

The 3D moulded jadeite picture-tube surround from C4/C7, lit from the top left.

**Ship as `drawable-xhdpi` lossless WebP only.** A 2x slate bitmap is 3920×2232 (~35 MB decoded), which risks OOM on low-end Fire TV sticks alongside the backdrop and wash. Ship `drawable-xhdpi/*.webp` (~1.7 MB total on disk; PNG sources are kept in `assets/sources/tube/`). Add `drawable-xxxhdpi` only if a 4K UI density is proven on a device.

| Asset (`assets/tube/drawable-xhdpi/`) | Outer box px (dp) | WebP size (incl. shadow padding) | Picture opening in outer box | Pillow path (`corner, bulge_x, bulge_y`) |
|---|---|---|---|---|
| `tube_guide_{night,day}.webp` | 686 × 416 (343 × 208) | 798 × 528 (pad 56) | x 29.0, y 24.0, 628.0 × 363.0 (314 × 181.5 dp) | 51.0, 9.5, 7.5 |
| `tube_slate_{night,day}.webp` | **1760 × 910 (880 × 455)** | **1960 × 1110 (pad 100)** | **x 52.2, y 43.2, 1655.6 × 814.6 (827.8 × 407.3 dp)** | **91.8, 17.1, 13.5** |

- `tube-manifest.json` records every offset and pillow-path parameter.
- `*_bezel.webp` and `*_glass.webp` split the overlay for video: draw `_bezel`, then video, then `_glass`.
- **Video behind a pillow clip (SurfaceView):** Android `SurfaceView` ignores Compose `Modifier.clip`. Size the video view to the opening's bounding box and let `_bezel`'s opaque moulded corners do the masking (draw order: `_bezel`, video, `_glass`). For Compose content (slates, backdrops), clip to the pillow path.
- **Do not use a nine-patch.** Re-render from `tools/build_tube_assets.py` if another size is ever needed.

Current code: `GuideTopPanel.kt`, `VideoFrame.kt` / `PictureFrame.kt`, `StanScreen.kt`, `StationId.kt`.

### 3.2 SignOffRow

Under the large slate tube: horizontal brand wordmark left, clock right.

- Row: `left = safe.left` (96 px under Safe), `right = 1920 - safe.right` (1824 px under Safe), `top = 970 px (485 dp)`, height `62 px (31 dp)`.
- Wordmark: `wordmark-horizontal-on-ink-s4b` (night) / `wordmark-horizontal-on-cream-s4b` (day), `60 px (30 dp)` tall, bold S4b bezel, no tagline.
- Clock: Plus Jakarta Sans `28 px (14 sp) 700`, `textPrimary`, `tnum`.
- Omitted on splash, launch check, and live banners.
- On the **guide footer**, use the same horizontal brand wordmark at `40 px (20 dp)` tall inside a **`67 px (33.5 dp)`** reserved-height box (brand-lettering exception to the 24 px text floor).

### 3.3 KeyCap hint

- Cap: padding 3 × 13 px, radius 9 (4.5 dp), jade fill gradient `#105A47 → #08372B`, 2 px jadeite rim border, cream text Plus Jakarta Sans `24 px (12 sp) 800`.
- Label: **`28 px (14 sp) 500`** `textSecondary`, 10 px (5 dp) after the cap (guide, settings, slates, info overlay). Gap between hints 34–38 px on the guide, 26 px in settings.

### 3.4 JadeTimeBar

- Height 40 (20 dp), radius 12 (6), jade gradient `#136B55 → #0C4A3B → #083429`, 2.5 px jadeite rim border, margin below 10 (5).
- "Channel" in a 194 px (97 dp) column, then 4 half-hour labels at 0%, 25%, 50%, 75% across the 2-hour track. Text `24 px (12 sp) 700` cream, `tnum`.

### 3.5 ChannelDial

- Size **`116 × 412 px (58 × 206 dp)`** starting at `y = 550 px`, jadeite rim gradient body with dark lip and butterscotch-amber drum.
- Five slots aligned to exact guide row centres: **`y = 588 + 84n`** (inside the 412 px dial: `38 + 84n`, so the top highlight box sits at `y = 12` with no clipping).
- Numbers: Jost **`28 px (14 sp) 700`** (`tnum`), **never zero-padded** (`"8"`, not `"008"`). Focused row number: `32 px (16 sp) 800` inside a cream highlight box `82 × 52` with a `3 px` `focusAmber` stroke and right-edge `focusAmber` pointer triangle.
- The dial's amber stroke and pointer are part of the focused cell's single focus.
- **Motion:** Ease `150 ms` on single Up/Down steps only; held keys snap with no tween.

### 3.6 GuideCell and focus

- **Row pitch `84 px (42 dp)`**: cell height `66 px (33 dp)` + `18 px (9 dp)` vertical gap. Five rows = `402 px`. Line-height `28 px (14 dp)`, **no vertical cell padding**.
- Radius 14 (7), resting fill `cell_bg`, 1.5 px `seam` border, horizontal padding 16 (8).
- Title: Plus Jakarta Sans `24 px (12 sp)` **weight held at `700`** (focused and unfocused), up to 2 lines.
- Episode code: `24 px (12 sp) 600` `textMuted72` (dial cream at 72% — **never amber**).
- Focused cell: **`4 px (2 dp)`** `focusAmber` outline, `focusFill`, lamp bar, `focusAmber` chevrons.
- **Short cells:** Cells under `56 dp` (`112 px`) inner width show `•••` **even when focused**; the info panel names the programme.
- Elapsed part of the current slot: jade tint (`#2BB592` at 9% night, `#17876B` at 10% day).
- Now-line: 3 px (1.5 dp) `coralPilot` vertical line with soft glow, from 4 px above to 4 px below the rows.
- Channel column: 194 px (97 dp) wide; logo bay 176 × 62 (88 × 31), radius 12 (6), `logoBay` fill, 1.5 px `seam` border; logo max 154 × 50.

### 3.7 ValueRow with dots

- Min height 92 (46 dp), radius 14 (7), resting fill white at 2.5%, 1.5 px `seam` border, padding 14 × 22 (7 × 11), gap 12 (6).
- Label: Plus Jakarta Sans `28 px (14 sp) 600` (`800` when focused).
- Value: `‹` value `›` in **`28 px (14 sp) 700`**. Unfocused arrows use `textSecondary`; **focused row only** uses `focusAmber`.
- Dots: 10 px (5 dp) circles, 8 px (4 dp) apart; inactive `seam`, active **`jadeHighlight`** on unfocused rows and **`focusAmber`** on the focused row only.

### 3.8 SettingsPanel

- Left edge, full height, consistent **`460 dp`** width on **every settings page** (hub and sub-pages alike) so the panel never jumps. Define `Sheet.Width = 446.dp` from the safe edge (so `Edge` = 460 dp; under `Safe`, text/focus inset starts at `safe.left = 48 dp / 96 px`, top/bottom `safe.top / safe.bottom = 27 dp / 54 px`).
- Fill vertical gradient `#122621 → #0D1D19`, 2 px `seam` right border, shadow right. Guide behind dimmed (opacity 0.24, brightness 0.42).
- Header: jade plate (`#0E5443 → #0A3D30 → #072C22`, 2.5 px jadeite rim, radius 16), breadcrumb `24 px (12 sp) 700`, title `44 px (22 sp)` Jost 700.
- Footer: help text **`28 px (14 sp) 500`** `textSecondary` above a 1.5 px `seam` rule; hints **`28 px (14 sp)`**: `◀▶` Change · `OK` Next · `Back` Settings (hub: `OK` Open · `Back` Close).
- **`OK` behaviour:** On a value row, `OK` cycles to the next value and **wraps**; `◀/▶` change the value and **stop at the ends**. On the hub, `OK` opens the sub-page.

### 3.9 Slate template

Full-screen slate = chassis background + large `TubeFrame(Slate)` at **`x 80, y 46 (40, 23 dp)`, `1760 × 910 (880 × 455 dp)`** + `SignOffRow` (inset to `safe.left` / `safe.right`, `y 970`).

Inside the opening (**`1655.6 × 814.6`**):
- **Stan moment** (stand-by, off air, difficulties, no signal, empty states): backdrop, Stan S4a on left, copy on right (gap 70, padding 0 110 26). Headline live Ranchers 128 (64), line height 0.98, cream with shadow. Coral squiggle 150 × 22. Status Jost 44 (22) 700 `statusAmber`. Detail Plus Jakarta Sans 34 (17) 600 cream.
- **Splash / loading**: backdrop, Stan S4a and outlined stacked wordmark.
- **Setup, sign-in, support, Pro**: chosen backdrop under dark wash (radial `#060E0C` 30% → 42% → 55%), content left, small Stan S4b with live Ranchers speech bubble bottom right.
- **Station IDs and Coming up**: backdrop, channel mark and slate copy, `STATIONBREAK` bug bottom right.

### 3.10 StanBadge and the size rule

- Assets: `assets/stan/stan-{mood}[-light]-{s4a|s4b}.svg` and VectorDrawables in `assets/vectordrawable/`. ViewBox `-290 -320 600 520`. Text (Zs, "?") is outlined.
- **Rule:** rendered height `≥ 360 px (180 dp)` → S4a thin bezel; `< 360 px (180 dp)` → S4b bold bezel.
- **Implementation:** Draw the jade bezel in `core/ui/.../stan/StanPainter.kt` **between the cream cabinet and the face** so animations keep working; use the SVG/VectorDrawable assets as reference and for static placements.

### 3.11 Backdrop B1 / B2

- `backdrop_b1_jade_glow_{night,day}` (default) and `backdrop_b2_starburst_{night,day}`, shipped as **1x `.png` (1655 × 820) + `.svg` only** (`@2x.png` dropped due to ~2.5 MB/file disk & ~21 MB decoded memory). Scale to fill/crop the `1655.6 × 814.6` opening.
- Day slates keep a dark tube so cream text and Stan stay readable. Live chrome sits on video and has no backdrop.

## 4. Screens

### 4.1 Guide (C8)

Reference: `refs/round-8/guide-c8-night-first.png`, `guide-c8-night-later.png`, `guide-c8-day.png`.

Vertical layout (1080 px): 46 top + 416 upper row + 22 gap + 550 deck + 46 bottom. All text, focus outlines, key caps and dial highlight sit inside the 5% safe area (`x: 96..1824, y: 54..1026`).

- **Upper row** (1760 × 416, gap 44): Info panel 3/5 (`1030 × 416`), Now Playing tube 2/5 (`686 × 416`, `TubeFrame(Guide)`).
- **Info panel content** (all secondary rows **`28 px / 14 sp`**):
  1. Meta row: `Ch 240 · Adults · ● NOW` (or later start time in `textMuted72`, never amber), `HD · 5.1 · CC` right.
  2. Title: Jost `48 (24) 700`. Optional episode line `28 (14) 600` `textSecondary`.
  3. Facts & scores: `28 (14)`, `tnum`.
  4. Time row: start · progress track `300 × 10` with **`jadeProgress`** fill (`#2BB592` night, `#17876B` day) · remaining · end (or start-to-end + starts-in for later shows).
  5. Synopsis: `28 (14)`, line height 1.30, **max 4 lines (5 with no episode line)**.
- **Now Playing tube**: always shows the actually playing channel/programme, with 94 px bottom scrim and 24 px cream text + coral bead.
- **Deck** (1760 × 550): `ChannelDial` (116 × 412 aligned to 84 px pitch) + `JadeTimeBar` (2-hour window, 4 half-hour labels) + 5 channel rows (84 px pitch = 402 px) + coral Now-line + footer.
- **Footer**: left, `OK` Watch · (conditional `◀` About this channel) · `Back` Open the menu (all labels 14 sp); right, brand horizontal wordmark (40 px tall in 67 px reserved box) + clock `28 (14) 700` (`tnum`).
- **Guide D-pad rules:**
  - Show `◀ About this channel` hint **only while the focused cell is first in its row**.
  - `◀` on the first cell opens "About this channel"; `◀` stops at window start (now).
  - `▶` at the right window edge pans 30 minutes forward (stops at `+6 h` per `PRODUCT.md`).
  - `▲/▼` wrap at the channel list ends. Single steps ease the dial 150 ms; held keys snap the dial with no tween.
  - Cells under `56 dp` inner width show `•••` even when focused; the info panel names them.
  - Focus never enters the info panel or the Now Playing tube.

### 4.2 Full-screen slates

Common frame: §3.9 (tube at `y 46`, `1760 × 910`, inset sign-off). All 33 screens as mocked in `refs/final-b1/` and `refs/final-b2/`, with Stan S4a (`≥ 360 px`) on Splash (440), Launch check (400), First sync (450), and Stan station screens (470). Splash and Launch check omit `SignOffRow`.

### 4.3 Setup, sign-in and errors

Reference: `refs/round-8/signin-night-r8.png` and `refs/final-b1/welcome-night.png`, `setup-*`, `quick-connect-night.png`, `launch-cant-connect-night.png`.

- Content inside the large tube (`y 46, 1760 × 910`) on washed backdrop, small Stan S4b bottom right, inset sign-off row.
- **Resting borders:** `2 px` `#2E6A58` on fields and buttons.
- **Caret:** Place the amber caret at the **start** of an empty/focused field (no wrapped placeholder with trailing caret).
- **IME:** Open the soft keyboard on `OK`, **not on focus**, so it does not cover `Test` or action buttons.
- **Sign-in focus matrix:** Entry on `Username`. `▼` → `Password`; `Password` + `▶` → `Show`; `Password`/`Show` + `▼` → `Sign in`; `Sign in` + `▶` → `Quick Connect` (`Quick Connect` last).
- **Libraries (Step 3):** Pin `Continue` and the `"Use my collections"` switch **outside** the scrollable libraries list.
- **Unmocked setup dialogs** (certificate trust prompt, Plex server picker, cleartext dialog): reuse the setup panel, tube, washed backdrop, and button/focus spec.

### 4.4 Station IDs and Coming up

Inside the large tube (`y 46, 1760 × 910`) on the chosen backdrop, inset sign-off row, `STATIONBREAK` bug bottom right, no Stan. Classic, Split Card, Teaser, and Coming up next as in `refs/final-b1/` and `refs/final-b2/`.

### 4.5 Live TV chrome (always night tokens)

All live TV chrome sits over video, has no tube or backdrop, and **always uses night tokens** (never switches to day tokens). Common styling: `bannerRadius 11 dp (22 px)`, `2.5 px` jadeite rim, `panel` / `panelRaised` fill, `SetFocus` amber outline (2 dp) + lamp bar, **`16 sp (32 px)` primary text**.

- **Tune banner** (`refs/final-b1/live-tune-banner-night.png`): bottom `56 px`, height `136 px (68 dp)`, `6 px` `jadeProgress` bar on top, channel mark, title Jost 44, meta 14 sp, Next programme right. Text/controls inside safe area.
- **Select banner** (`refs/final-b1/live-select-banner-night.png`): height `236 px (118 dp)`, action row `Info` (entry focus), `Last`, chips `Audio` / `Subtitles` / `Version`.
  - **D-pad rules:** `◀/▶` move across `Info`, `Last`, and chips; `▲/▼` keep existing behaviour; auto-hide timer **pauses while a picker is open**; `Back` closes the picker first, then the banner.
- **Channel flip bar** (`refs/final-b1/live-channel-flip-night.png`): bottom-left inside `safe.left`, `760 × 104 px (380 × 52 dp)`.
- **Audio / Subtitles / Version picker (`TrackPicker`)** — Reference: `refs/round-8/live-track-picker-night.png`:
  - Popover above the opening chip, left edge aligned to the chip's left edge, clamped to the safe area (existing `pickerLeft`).
  - Width **`340 dp (680 px)`**, `panelRaised` fill, `bannerRadius 11 dp`, `2.5 px` jadeite rim.
  - Header: chip name in Jost `16 sp (32 px) 700`.
  - Rows: min height `40 dp (80 px)`, `2 dp (4 px)` gap, **max 7 visible rows**, then scroll with fade.
  - Row text: Plus Jakarta Sans `16 sp (32 px)`, weight `600` (`700` on playing row), max 2 lines with ellipsis. Playing row gets a `10 px` `jadeHighlight` dot (not amber). `"Brief pause"` note in `14 sp (28 px)` `textSecondary` (or one 14 sp heading when every row pauses).
  - Focus starts on the playing row. `▲/▼` stop at ends, `◀/▶` do nothing, `OK` selects and returns focus to the chip, `Back` closes to the chip. While open, the opening chip shows a **`2 px jadeHighlight` outline** so only the picker holds amber focus.
- **Info overlay (`ProgramInfoOverlay`)** — Reference: `refs/round-8/live-info-overlay-night.png`:
  - Reuses the guide info panel composable. Fixed **`515 dp (1030 px)`** wide, anchored bottom-left at `(safe.left, bottom 56 px)`, `panel` at 96% opacity, `panelRadius 13 dp`, `2.5 px` jadeite rim.
  - Rows per §4.1 (meta 14 sp, Jost 24 sp title max 2 lines, episode, facts 14 sp, jade progress for current programme).
  - Synopsis `14 sp`, scrolls with `▲/▼` (existing `stepOverview`) with a `24 dp (48 px)` bottom fade, **no focus**.
  - Footer line: `Back` Close key cap, plus `▲▼` Scroll **only when synopsis overflows**. Select banner hides while open.
- **Transport strip (`TransportStrip`)** — Reference: `refs/round-8/live-transport-strip-night.png`:
  - Top-left at `(safe.left, safe.top)`. Pill **`36 dp (72 px)`** tall, `panel` at 92%, `2 px` jadeite rim, `16 dp (32 px)` side padding.
  - Pause glyph (two `4 × 16 dp` bars, `textPrimary`) + label in Plus Jakarta Sans `16 sp (32 px) 700`, `tnum`. Hollow `jadeHighlight` bead when behind live (coral stays ON AIR only).
  - Seek spinner: `20 dp (40 px)` `jadeHighlight` arc (not amber). No focus. Timing and live-region semantics unchanged.
- **Picture label bar (`PictureLabelBar`)** — Reference: `refs/round-8/live-transport-strip-night.png` (bottom):
  - Follows the `TransportStrip` pill with identical tokens.

### 4.6 Support and Pro

- **Support StationBreak:** Left panel over guide (Q4) using the mock's styling, inside safe area.
- **StationBreak Pro:** Left column inside large tube + small Stan S4b bottom right (approved by Phil, Q5).

### 4.7 Settings

Reference: `refs/round-8/settings-picture-night-r8.png`, `refs/round-8/settings-hub-night-r8.png`.

- Consistent `460 dp` left panel (`Sheet.Width = 446.dp` from safe edge), safe-area inset (`safe.left`), amber focus on focused row only, `textSecondary` arrows + `jadeHighlight` active dots on unfocused rows, `14 sp` help text / values / hints.
- **Settings › Picture** row order: Appearance, Screen fit, **Backdrop** (Jade glow / Starburst), 4:3 picture frame, CRT look.

## 5. States and focus summary

| Screen | Focus at entry | Focus moves |
|---|---|---|
| Guide | Last focused cell, or playing programme | Grid only; `◀` first cell = About, stops at now; `▶` edge pans 30 min (max +6 h); `▲/▼` wrap; `•••` under 56 dp |
| Settings | First row, or row last used | `▲/▼` rows; `◀/▶` change (stop at ends); `OK` cycles & wraps on value rows / opens on hub; `Back` goes up |
| Welcome | Get started | none |
| Setup step 1 | Address field (caret at start; IME on OK) | `▼` → Test / Sign in with Plex |
| Setup error | Retry | Edit address |
| Sign in | Username (caret at start; IME on OK) | `▼` → Password; Password `▶` → Show; `▼` → Sign in `▶` → Quick Connect |
| Quick Connect | Cancel | none |
| Libraries | First library row | Rows scroll; collections switch & Continue pinned outside scroll |
| Can't connect | Retry | Change server |
| Select banner | Info | `◀/▶` Info, Last, chips; `▲/▼` existing; auto-hide pauses when picker open; `Back` closes picker then banner |
| TrackPicker | Playing row | `▲/▼` stop at ends; `◀/▶` no-op; `OK` selects & returns to chip; `Back` closes to chip |
| ProgramInfoOverlay | none | `▲/▼` scrolls synopsis; `Back` closes |
| TransportStrip / Slates | none | none |

## 6. Asset index

See `assets/README.md`.

## 7. Decisions on open questions

| # | Decision |
|---|---|
| Q1 | Use the brand horizontal wordmark with S4b Stan (`wordmark-horizontal-*-s4b`, 40 px tall in a 67 px reserved box) in the guide footer. |
| Q2 | Large slate tube moved to `y = 46`, `1760 × 910` (opening `1655.6 × 814.6`); `tube_slate_*` re-rendered and shipped as xhdpi lossless WebP. |
| Q3 | Draw the jade bezel in `StanPainter.kt` (between cabinet and face) in PR 7 so animation works; SVG/VectorDrawable assets serve as reference and static fallbacks. |
| Q4 | Keep Support as the app's left panel with the mock's styling. |
| Q5 | **Approved by Phil (Dec 30):** Stan (S4b, small) appears on the Pro screen. |
| Q6 | **Resolved by review:** Two-tier floor — `TypeScale.Floor = 12.sp` for labels ≤ 3 words (grid titles, key caps, time bar, `•••`, chips); `TypeScale.Min = 14.sp` for sentences (hints, info panel, settings help/values, dial numbers); `16.sp` for live chrome. |
| Q7 | **Resolved by review:** Consistent `460 dp` width on every settings page (`Sheet.Width = 446.dp` from safe edge). |
| Q8 | **Resolved by review & applied:** Amber is focus only everywhere. Progress bars are jade (`#2BB592` night, `#17876B` day); episode codes & later start times are `textPrimary` at 72%; unfocused settings rows use `textSecondary` arrows and `jadeHighlight` active dot. |
| Q9 | **Approved by Phil (Dec 30):** `wordmark-stacked-on-cream.svg` is the day stacked mark. |
| Q10 | **Approved by Phil (Dec 31): channel logos, option A + B.** Each channel logo stays its own broadcast identity, built on its channel's theme. No recolouring, no jade rim or shared plate, no new symbols (option C declined), Odds & Ends family and similar pairs left alone. A: redraw the small secondary lettering on the ten logos whose smallest text is under 6.5 px in the guide bay. B: the guide bay stays the plain dark holder; the one-colour corner bug gets a soft dark scrim (section 9). 033 is Tots' Odds & Ends (the "Kids'" name was an early-development remnant). |

## 8. CHANGELOG (Dec 30, 2026 design review)

All 22 findings from `/workspace/impeccable-review-2026-12-30/FINDINGS.md`, the Q6 type-floor resolution, and all four unmocked live-chrome specs were verified against the mocks, fonts, and contrast maths, and **all were accepted** (0 rejected):

- **Q6 (Accepted):** Adopted two-tier floor (`Floor = 12.sp` for ≤ 3 words, `Min = 14.sp` for sentences, `16.sp` for live chrome).
- **#1 Safe area (Accepted):** Text, focus outlines, key caps, and dial highlight stay inside `ScreenLayout.safeArea(LocalScreenFit)` (5% Safe = 96/54 px); panels/tubes may bleed to 80/46 px. Settings text inset = `safe.left`; sign-off inset to 96..1824 px.
- **#2 Guide row pitch & dial (Accepted):** Verified 84 px pitch in C7 PNG; updated spec to 84 px (66 + 18), 28 px line height, no vertical cell padding; dial `116 × 412` at `y 550`, centres `588 + 84n`; dropped zero-padding on day channels.
- **#3 Q2 tube position (Accepted):** Updated body, manifest, and re-rendered `tube_slate_*` for `y 46`, `1760 × 910`, opening `1655.6 × 814.6`.
- **#4 Q8 amber-only focus (Accepted):** Removed all non-focus amber from spec and Round 8 mocks (guide progress, episode codes, later times, unfocused settings arrows & dots); clarified dial highlight + pointer = single focus with cell.
- **#5 Static fonts for minSdk 25 (Accepted):** Required static 400–800 files. Verified both Jost and Plus Jakarta Sans expose OpenType `tnum` (Space Mono fallback noted if a static export omits it).
- **#6 Bitmap memory (Accepted):** Ship `drawable-xhdpi` lossless WebP only (~1.7 MB total); dropped `drawable-xxxhdpi`; PNG sources kept in `assets/sources/tube/`. Flagged 4K Max density check for Phil.
- **#7 Guide D-pad rules (Accepted):** Added conditional `◀ About` on first cell only, 30 min edge pan to +6 h, Up/Down wrap, held-key dial snap, `•••` under 56 dp even when focused.
- **#8 Day contrast (Accepted):** Verified `#D9820B` (2.62:1) and `#2BB592` (2.30:1) fail 3:1 on `#EBF4F0`; updated day focus to `#B86A00` (3.67:1), outline `2 dp` in both appearances, day progress to `#17876B` (3.97:1).
- **#9 Screen-by-screen focus migration (Accepted):** Added `SetColors` / `SetFocus` in PR 1; migrate screen by screen; delete legacy `FocusStyle` / `LocalGuideColors` in final clean-up PR.
- **#10 Type sizes & font scale (Accepted):** Raised hints, info panel, settings help/values, dial numbers to 14 sp; live chrome 16 sp; weight ≥ 500 below 14 sp; synopsis max 4 lines (5 without episode); updated `TypeScaleTest` / `DESIGN.md` requirement; cap grid at 1.0 or test 1.3.
- **#11 Focus weight in cells (Accepted):** Held grid cell weight at 700 on focus to prevent reflow/ellipsis flips; kept 600→800 on settings labels only.
- **#12 Settings OK & width (Accepted):** Defined `OK` as cycle + wrap on value rows (`◀/▶` stop at ends), open on hub; unified `460 dp` width across hub and sub-pages.
- **#13 Live chrome appearance & Select banner moves (Accepted):** Locked live chrome to night tokens; added Select banner D-pad rules and auto-hide pause while picker is open.
- **#14 SurfaceView clip (Accepted):** Documented that `SurfaceView` ignores Compose `clip`; size video to opening bounding box and mask with `_bezel`.
- **#15 Stan bezel in StanPainter (Accepted):** Added `StanPainter.kt` bezel work to the Stan PR in `ISSUES.md`.
- **#16 PR order gaps (Accepted):** Merged top-bar removal + footer clock into PR 4; kept channel numbers visible in PR 5 until ChannelDial PR 6; replaced old PR 23 design check with full live-chrome specs.
- **#17 Ranchers rule clarification (Accepted):** Scoped outlined-vector rule to wordmark, Stan Zs, and "?"; slate headlines and dynamic speech bubbles use bundled live Ranchers with locale glyph check.
- **#18 Setup screens (Accepted):** Added sign-in focus matrix, pinned Libraries `Continue` + collections switch, IME on OK only, caret at start, 2 px resting borders, and unmocked dialog reuse.
- **#19 Guide footer wordmark height (Accepted):** Reserved 67 px height for 40 px brand wordmark; noted brand-lettering exception.
- **#20 Drop `@2x` backdrops (Accepted):** Removed 4 `@2x.png` backdrops (2.3–2.7 MB each, ~21 MB decoded).
- **#21 Reconcile DESIGN.md (Accepted):** Added to PR 1 alongside `TypeScale` and `TypeScaleTest`.
- **#22 Dial easing (Accepted):** 150 ms ease on single steps only; snap on held keys.
- **Unmocked live-chrome specs (Accepted):** Added full specs and Round 8 mocks for `TrackPicker`, `ProgramInfoOverlay`, `TransportStrip`, and `PictureLabelBar`.

## 9. Channel logos and the corner-bug scrim (Dec 31, 2026)

Source files and before/after sheet: `../channelmarks-fixes-2026-12-31/` (`svg/` colour masters, `svg-mono/` one-colour masters, `generator/` patched generator, `originals/` the files as they were, `before-after.png`).

### 9.1 Rules

- Each channel logo is its own broadcast identity (like the Cartoon Network blocks or the NBC peacock), designed around that channel's theme, not StationBreak's. Do not recolour a logo, add a plate or rim, change its name, colours or theme, or add symbols.
- The guide logo bay is unchanged: plain dark holder, `logoBay` `#07100E` night / `#0E1D19` day, 176 x 62 px, radius 12, logo max 154 x 50.

### 9.2 Option A: small-lettering redraws

Ten logos had secondary lettering under 6.5 px tall in the guide bay (bay scale 50/112 of the 200 x 112 master). Each was redrawn in its existing typeface and colours; icons are untouched. Sizes are the ink height of the smallest text at guide-bay size.

| Ch | Logo | Smallest text before | Change | Smallest text after |
|---|---|---|---|---|
| 002 | Little Farm | LITTLE 5.2 px | LITTLE moved down onto the wide barn face and enlarged; `farm` moved down slightly and a little smaller (13.9 px) | LITTLE 7.4 px |
| 099 | Teens' Odds & Ends | ODDS & ENDS 6.1 px | ODDS & ENDS enlarged inside the crate (31..169) | 6.8 px |
| 212 | Order in the Court | ORDER IN THE 4.9 px | Frieze taller (17 -> 22.5) and wider (14..186); ORDER IN THE enlarged, tracking 0.1 -> 0; COURT slightly smaller (14.3 -> 12.9 px) | ORDER IN THE 7.0 px |
| 236 | Docs & Dusters | & DUSTERS 5.0 px | `&` moved up beside DOCS (sage, as before); DUSTERS takes the full second line | DUSTERS 7.0 px (DOCS 8.2, & 8.0) |
| 264 | Disaster Zone | DISASTER 6.0 px | DISASTER starts closer to the warning sign (x 74) and runs to x 190 | 7.0 px |
| 272 | Smoke-Filled Room | SMOKE-FILLED 5.3 px | SMOKE-FILLED set as two lines, `SMOKE-` over `FILLED`, inside the cloud; ROOM moved down slightly | 7.4 px (ROOM 7.8) |
| 276 | Banners & Battlements | BANNERS & 6.4 px | BANNERS & enlarged (32..168) | 7.3 px |
| 308 | Dragons & Doorways | DOORWAYS 6.2 px | DOORWAYS widened (66..190) | 6.6 px |
| 424 | Continental Drift | CONTINENTAL 5.4 px | CONTINENTAL enlarged and widened, tracking 0.2 -> 0.04; DRIFT unchanged; no symbol added | 7.2 px |
| 520 | Family Business | BUSINESS 5.8 px | BUSINESS moved below the fedora brim, right-aligned with FAMILY, enlarged | 7.2 px |

099 and 308 reach the 6.5 px floor but not 7 px: the crate interior and the space beside the doorway cap their width, and going further would mean changing the crate, the doorway or the typeface.

The masters are generated by `scripts/channelmarks/v2/`. The fixes are made in the generator (`round1.py`, `round2.py`, `round4.py`, `round6.py`, `round7.py`, `round8.py`), so a rebuild keeps them. Shipping means rebuilding the PNGs (`build.py --png core/ui/src/main/assets/channelmarks`) and regenerating `core/ui/channelmarks.sha256`.

### 9.3 Naming: Odds & Ends family

Family bands: **Tots 33, Kids 66, Teens 99**, and **199** for everything else. 033 was called "Kids' Odds & Ends" early in development; that is a remnant.

- 033: `Tots' Odds & Ends` (key stays `kids-odds-and-ends`; renamed channels keep their old keys).
- 066: `Kids' Odds & Ends` (key `family-odds-and-ends`).
- 099: `Teens' Odds & Ends` (key `teen-odds-and-ends`).
- 199: `Odds & Ends`, the catch-all for everything else.

None of the four logos letters the audience; all four read only "odds & ends", so 033's lettering already matches 066 and 099 and no lettering changes. Only the SVG `<title>` and generator name metadata for 033, 066 and 099 change. Logo art for 033, 066 and 199 is identical.

### 9.4 Option B: corner-bug scrim

Applies only to the one-colour (mono, white) channel logo shown as the corner bug over video. Not used in the guide bay, on station ID slates, or behind colour logos.

Values are the ones used in the approved option B panel (`channelmarks-review/options/v2/bug-scrim.png`, drawn by `channelmarks-review/v2work/options_v2b.py`), for a bug box of **120 x 68 px** at 1080p:

- **Shape:** soft ellipse (radial feather) centred on the bug box. Not a hard-edged plate.
- **Size:** the ellipse extends **26 px** beyond the bug box left and right and **22 px** above and below before blurring (172 x 112 px), then a **Gaussian blur of 16 px**. The visible feather runs about 40 px past the bug box on each side.
- **Colour:** black `#000000`, **150/255 alpha (59%)** before the blur. After the blur the scrim is about 59% at the centre and about 53% at the edges of the bug box, fading smoothly to 0 at the outer edge of the feather. This is darker than a 35-45% scrim; it is what Phil approved in the B panel. If it reads too heavy on the TV, 45% (115/255) is the lightest I would go.
- **Padding:** about 22-26 px of solid-ish scrim around the bug, plus the feather.
- **Fade:** the scrim fades in and out together with the bug, using the bug's own show/hide alpha. No separate animation.
- **Bug:** unchanged: white mono logo, drawn at 90% opacity as in the review renders (keep the app's current bug opacity if different), centred in the bug box.
- **Scaling:** scale all scrim values with the bug box (for a bug box of width `w`, padding 0.217 w horizontal, 0.324 h vertical, blur 0.133 w).
- **Implementation hint:** draw a blurred ellipse behind the bug in Compose (for example `Modifier.blur` on a black ellipse, or a radial gradient from 59% black at the centre to transparent at the edge). Do not bake the scrim into the logo PNGs.

### Dec 31, 2026: channel logos (approved A + B)

- **Channel logos, option A + B (Approved by Phil, Dec 31):** Recorded as Q10. Each logo stays its own broadcast identity; no recolouring, plates, rims or new symbols (option C declined); Odds & Ends family and similar pairs left alone.
- **Option A redraws:** Small secondary lettering redrawn on 002, 099, 212, 236, 264, 272, 276, 308, 424 and 520, in each logo's own typeface and colours. Sizes in §9.2.
- **Option B scrim:** Guide bay unchanged; soft dark scrim behind the one-colour corner bug, §9.4. Added PR 25.
- **033 naming:** 033 is Tots' Odds & Ends; the "Kids' Odds & Ends" name was an early-development remnant. Family: Tots 33, Kids 66, Teens 99, 199 everything else. Added PR 24 for the redrawn SVGs and the rename.
