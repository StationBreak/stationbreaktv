# SPEC addendum: live corner bug (channel logo over video)

Proposed by StationBreak Look, Dec 31, 2026; approved by Phil the same day. All values are px at 1920 × 1080 unless noted.

Builds on SPEC §9.4 (unchanged): white mono channel logo, 120 × 68 box, 90% opacity, soft black ellipse scrim (extends 26 px left/right and 22 px above/below, 16 px Gaussian blur, 150/255 alpha), scrim fades with the bug.

## 1. Corner: top right

- **Top right**, inside the safe area.
- Why: bottom right is the US broadcast norm, but in StationBreak the bottom band is already busy.
  - The tune banner (bottom 56 px, 136 px tall) and the select banner (236 px tall) span the full width and cover the bottom-right corner.
  - Subtitles sit at the bottom. Media3's default places them 8% of the picture height up from the bottom, so a long line runs straight under a bottom-right bug, as would large system caption sizes or right-placed cues.
  - Nothing in the live chrome uses the top right. The transport strip is top left, and the info overlay, flip bar and picture label pills are on the left or bottom.
- Top right and bottom right read equally well on bright and dark frames, so collisions decide it.

## 2. Inset from the safe-area edges

- Bug box right edge at **x = 1824** (safe right), top edge at **y = 54** (safe top). Inset **0 px** from the safe-area edges; the box is 120 × 68, so it spans x 1704–1824, y 54–122.
- The scrim feather reaches about 40 px past the box, to about x 1864 and y 14, still on screen and inside the area where panels may bleed (80 / 46 px).
- With Screen fit = Edge (1.5% safe area), keep the same offsets from the screen edges as Safe (96 / 54), so the bug does not jump when the setting changes.

## 3. Size

- **120 × 68** bug box (spec), logo fitted inside and centred, scrim per §9.4.
- The smaller 96 × 54 box is readable up close but its lettering gets hard to read in a simulated 10 ft view from a 55-inch TV.

## 4. Show rules

1. Hidden while tuning, and while a station ID or Coming up slate shows (those already carry the channel logo).
2. Hidden until the picture has been stable for **3 s** after tuning or after a slate ends, then fades in over **about 0.5 s**. The scrim uses the same alpha.
3. Hidden whenever the channel banner (tune, select or flip), the guide, the info overlay, a track picker, the transport strip or any menu is open. Fade out over about 0.3 s.
4. Fades back in over about 0.5 s when the overlay closes. No new 3 s wait, since the picture is already stable.
5. Hidden on slates and error screens (no signal, technical difficulties, stand-by, off air).
6. Hidden when Settings › Picture › "Channel logo on screen" is Off.

## 5. Settings toggle

- New row **"Channel logo on screen"**, values **‹ On › / ‹ Off ›**, default **On**.
- Location: **Settings › Picture**, last row, after CRT look. Order: Appearance, Screen fit, Backdrop, 4:3 picture frame, CRT look, Channel logo on screen.
- Help text when focused: "Shows the channel logo in the top-right corner while you watch. Turn it off to keep the picture clear."
- Why: a static bug can cause image retention or burn-in on OLED panels, and some viewers dislike on-screen logos.

## 6. Pro 4:3 picture frame

- The bug stays **inside the 4:3 picture**, top right. Bug box right edge **24 px in from the right edge of the 4:3 picture**: picture right edge x = 1680, so the box spans x 1536–1656, y 54–122.
- Do not anchor it to the screen safe area in 4:3: x 1704–1824 would land entirely in the 240 px black pillar bar, where the bug floats off the picture and reads as a stray mark.
- Same size, opacity and scrim. If the CRT look is on, the bug is drawn above the scanlines and vignette so it stays crisp.
- Captions are laid out inside the picture rectangle, so the top-right position stays clear of them in 4:3 too.
