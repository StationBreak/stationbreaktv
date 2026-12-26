# Guide: fuller info panel, a label on the picture, and a two-hour grid

> Type: since #567 the faces are Roboto, Archivo Black and Space Mono, with no SemiBold cut. Faces, weights and sizes below are as first written; [DESIGN.md](../../DESIGN.md) is current.

**Area:** `feature:guide`, `feature:live` (picture corner), `core:model`, `core:domain`, `data:jellyfin`, `core:ui`.
**Target mock:** `docs/design/guide-panel-target.png` (source `guide-panel-target.html`; 1 dp = 2 px).

Three changes from TV use, each its own issue and PR. Owner decisions are marked; flag in the PR if one proves wrong.

## 1. A label on the picture while the guide is open

**Why.** The info panel describes the *highlighted* programme, which is often not what is playing in the corner. Nothing on screen says what the picture is.

**What.** A bar across the **top** of the picture, drawn over the video:

- 32 dp tall: a scrim of `page` at 88 % for the top 24 dp, behind the mark and the lead text, then fading to 0 % over the last 8 dp (no hard edge). A scrim that faded over the whole height left the mark and the lead text hard to read over a pale picture.
- Left to right, 10 dp padding: the channel **mark** (36×20 dp), the **number** (11 sp SemiBold `textPrimary`, tabular), then `Now playing: <title>` (11 sp; "Now playing:" `textSecondary`, title SemiBold `textPrimary`), one line with ellipsis.
- During a tune, an ident or a slate, the title part follows the banner's label: `Tuning in: …`, or the channel name alone when nothing is playing.
- Always Dark tokens (it sits over video).

**Why the top and not under the picture.** A strip under the picture needs 20 dp of height the layout does not have without shrinking the picture or the rows; along the bottom edge it would cover the film's own subtitles. The top edge costs nothing and is clear of subtitles.

**The Back hint** stays in the footer (`Back · To what's playing`); it is not repeated on the picture.

**Where it lives.** The picture belongs to `feature:live` (`pictureCorner` in `LiveScreen.kt`); it already has the banner's channel, `recipeKey` and title. The label is drawn there when the guide is open, clipped to `ScreenLayout.pictureRect`. Captions (`SubtitleView`) remain hidden in the corner.

## 2. The info panel uses its space and carries the detail

**Why.** The panel stops at two lines of description with a third of its height empty, and the only way to learn more about a later programme is the info overlay on OK.

### Width: 24 dp clear of the picture

The panel's content runs to the panel's right edge, and that edge is **24 dp** short of the picture's left edge (it was 12 dp, which read as crowded: the description lines, the end time and the progress bar ran almost up to the picture). The panel is the band from the safe area's left edge to the picture, less that 24 dp, so on a 960 dp screen it is 425.28 dp wide (it was 437.28). The picture does not move or change size: `ScreenLayout.pictureRect` and `PICTURE_WIDTH_FRACTION` are as they were, and only the panel's content is narrowed. Everything in the column below takes its width from this narrower panel, the logo's 70 % included.

### Layout (top to bottom, in the panel's existing column)

| Block | Spec |
|---|---|
| Channel line | unchanged: 11 sp `textSecondary` |
| **Title** | the item's **logo** when Jellyfin has one, else the text title (24 sp SemiBold, as now). The title block is a fixed 46 dp tall whether it holds the text or a logo; its content is left-aligned and vertically centred in it, so nothing below it moves on a swap. Logo: max 46 dp tall (plate included), max 70 % of the panel width (the narrower column above), scaled to fit. **Owner decision: the logo replaces the text title.** The title text stays as the node's content description. |
| Meta line | unchanged: `ON NOW` · year · runtime · genres (episode line for an episode) |
| **Tags** | one row of outlined tags, in this order, each omitted when unknown: parental rating (`PG-13`), resolution class (`SD` / `HD` / `4K`), audio layout (`Mono` / `Stereo` / `5.1` / `7.1`), `CC` when any subtitle track exists, `Critics 68%`, `Audience 6.6`. **Owner decision: both scores.** |
| Progress and times | unchanged |
| **Description** | no fixed line limit: as many 15 dp lines as the remaining height holds (four to six), ellipsis on the last |
| Menu tabs | unchanged, at the bottom of the column |

Tag style: 10 sp SemiBold `textPrimary`, 1 dp `keyCapStroke` outline, 2 dp radius, 4 dp horizontal and 2 dp vertical padding, at least 14 dp tall (never a fixed height, so it grows with the font scale); the label part of a score (`Critics`, `Audience`) in 10 sp Regular `textSecondary`. Flat: no fills, no icons, no emoji. The existing drop-order rule for a short panel keeps working: the description gives way first, then the tags.

### Logo rules

- Shown on a dark plate in the Light theme (logos are usually light): `#0E0F11` at 92 %, 2 dp radius, 6 dp padding. In Dark, no plate.
- The title block is 46 dp tall for the text title and for a logo alike (the Light plate inside it), so the meta line, the tags and everything under them stay where they are when one replaces the other.
- The guide keeps a small in-memory cache of decoded logos (about 24, least recently used), cleared when the account changes. When a cell is highlighted, its details are cached and its logo is in that cache, the panel is published with the logo at once: no rest, and no text title first.
- Otherwise the text title is drawn first, and the logo is asked for once the highlight has rested and the details are in. There is no time window: a logo that arrives while the highlight is still on its cell is shown, with a 120 ms fade; one that arrives after the highlight has moved is only cached, for the next visit, and is never shown on another cell.
- A highlight that moves on does not cancel a logo request already running: it finishes and is cached.

### Data (facts from the code)

- `ItemDetails` has only overview, year, genres and runtime. Add: `officialRating`, `criticRating` (0–100), `communityRating` (0–10), `logoTag` (the item's `ImageTags.Logo`, or the series' for an episode), and a small `MediaSummary` (video height, audio channel count of the default track, whether any subtitle stream exists) from the item's first media source. Ask for the extra `Fields` in the existing details call; no second request.
- The app has **no image-loading library**. Add one (Coil is the usual choice) under ADR-0013's dependency verification, or a small loader of our own on the existing HTTP client; say which in the PR. Either way: logos are fetched from `Items/{id}/Images/Logo?tag=…&maxHeight=…` with the session's auth, cached on disk by tag (capped, for example 30 MB), never logged, and a failure is simply "no logo".
- Details and logos are fetched for the highlighted cell only, after the highlight has rested 200 ms, through the existing `ProgramDetailsCache`.

### OK on a later programme

**Owner decision:** with the panel carrying the detail, the info overlay is no longer opened from the guide. OK on a programme that has not started **tunes to its channel** (as OK on an on-air cell does). The hint reads `OK · Watch channel` there. A reminder is a possible later feature, not part of this.

`ProgramInfoOverlay` stays for live TV's Info button.

## 3. A two-hour grid

**Owner decision:** the grid shows **120 minutes**, up from 90 (`GUIDE_VIEWPORT_SPAN`). At 780 dp that is 6.5 dp per minute.

- Tick labels stay every 30 minutes (four of them).
- An 11-minute programme becomes about 71 dp wide and a 5-minute one about 32 dp. A cell under `CompactBelow` (48 dp) shows no title and no "…", focused or not: it is blank, which is acceptable for fillers. Back-to-back programmes of one title, each too narrow to write it and with no "S3 E4" line to lose (no second line: a short or movie of any width, or an episode under `EpisodeFrom`, 110 dp), are labelled once across the run in 13 sp Medium: the title, then the count of the run's programmes in the loaded guide ("Big Buck Bunny · 12"). The label is pinned to the part of the run in view, leaves room only for chevrons the edge cells actually draw, steps aside to the wider side of the focused cell, and is dropped where it cannot hold the whole count and some of the title. Each programme stays its own cell; episode cells with their second line are unchanged.
- Paging and the "extend when scrolled near the end" logic follow the constant; verify they do.

## Acceptance

- [ ] With the guide open, the picture shows the playing channel's mark, number and title along its top edge, and it changes when the channel or programme does; it does not cover the film's subtitles.
- [ ] The description fills the panel's free height; no empty band above the tabs for a long description.
- [ ] A logo appears for an item that has one and the text title for one that does not; scrolling quickly through cells never shows a logo belonging to another cell; a cell seen again whose logo is cached shows it at once; the lines below the title do not move when a logo replaces the text.
- [ ] The panel's content ends 24 dp before the picture's left edge, and the picture has not moved or changed size.
- [ ] Tags show only known facts; an item with no scores shows none.
- [ ] OK on a later programme tunes to its channel; the info overlay no longer opens from the guide.
- [ ] The grid spans two hours; focus, paging and the now-line are correct.
- [ ] All text ≥ 10 sp (tags are 10 sp SemiBold and must pass 4.5:1); frames before and after, dark and light, on `pr-assets-archive`.

## Work plan

Three issues, three PRs, each in its **own git worktree** so sessions do not share a checkout:

1. **Two-hour grid** — one constant and its tests. Smallest; do first.
2. **Picture label** — `feature:live`, independent of the others.
3. **Info panel** — the data, the loader, the layout and the OK change. May be split into "data and loader" then "layout" if it grows.

Out of scope: reminders, a channel filter row like "All Channels / Classics", and any change to live TV's own info overlay.
