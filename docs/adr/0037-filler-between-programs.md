# ADR-0037: Filler between programs (#91)

- **Status:** Accepted, 2026-12-24
- **Date:** 2026-12-24
- **Decided by:** the owner (Phil, 2026-12-24: Pro at 7:39 AM ET; format 8, alignment, time accounting, the station-ID
  bumper and custom directories at 6:11 PM ET; the bumper's look at 6:57 PM ET), as logged on #91 in
  [comment 8049168774](https://github.com/StationBreak/stationbreaktv/issues/91#issuecomment-8049168774) and
  [comment 8050127936](https://github.com/StationBreak/stationbreaktv/issues/91#issuecomment-8050127936)
- **Issue:** [#91](https://github.com/StationBreak/stationbreaktv/issues/91) (S3.1.1, F3.1)
- **Builds on:** [ADR-0002](0002-determinism-scope.md), [ADR-0022](0022-rules-format-v2.md) (formats grow by version),
  [ADR-0025](0025-repairing-today.md) (the recorded tail and the gap fill), [ADR-0028](0028-rating-tiers.md) (tiers)

## Context

`docs/rules-format.md` already has a `filler` object (Filler section): `mode` (`none`, `padToGrid`, `betweenEveryN`),
`every` (1 to 1000) and `source` (a `library`, `collection` or `tag` source). It is **reserved**: a reader keeps it and
schedules nothing, and a reader that does not schedule a mode treats the file as unsupported ("update required"). The
slate is "a station-ID card until filler exists". This ADR says how the three modes are scheduled. It adds no field.

Nothing is built yet. The packing logic (a pure function, PR 2 of #91) comes first and is wired to nothing, so every
lineup stays byte-identical until a later, separate change turns it on.

## Decision

Filler is a **Pro** feature (the owner's call).

### 1. Source and pool

The filler source is the one `filler.source` names, resolved like any source (same item kinds, same dedupe). Filler items
are **not** members of the channel's program pool: they never count toward ordering, caps, epochs or "what is on" lists,
and a title may be both a program and filler. An item with no runtime is not filler.

### 2. Rating band: filler never widens a channel

A filler item has a `RatingTier` (ADR-0028, computed as for any title). The channel's number band decides what it may air:

| Channel number | Tiers allowed |
| --- | --- |
| 1 to 33 | Kids |
| 34 to 66 | Kids, Family |
| 67 to 99 | Kids, Family, Teen |
| 100 and up | Kids, Family, Teen, Adult |

So no Adult below 100, no Teen below 67, no Family below 34. An `Explicit` item is never filler (a default the owner has not
confirmed; Explicit airs on After Hours alone and a bumper there is not worth a second rule). Household hides and age gates (#991) apply to filler
too. The caller supplies the tier; the packer only applies the table.

### 3. Modes

- **`none`**: nothing changes.
- **`padToGrid`**: a gap before the next grid mark (today a slate) is filled with filler. It writes `alignToGrid=true`
  and supports the 15-minute and the 30-minute grid. A movie that ends at 9:08 with the next program at 9:15 has no dead
  air: the seven minutes are filled with custom clips, the station-ID bumper, or (long gaps) the "COMING UP" slate, and
  the programs after it do not move.
- **`betweenEveryN`**: after every Nth program of a channel's day, one short bumper or clip is aired, if one fits the
  room the planner gives it. It keeps `alignToGrid=false`. N counts programs aired on the channel's day in order, filler
  and slates not counted. The planner counts a filler slot as part of its run, so the planned end of the day absorbs it;
  this changes where programs land and needs golden vectors in the format. When no filler item fits (or there is no
  source), the slot is a short slate, the station-ID card's gap (15 seconds), if the day has room (#1854).

### 4. Deterministic packing

All choices come from the channel's rules `seed`, never `Random`. For a slot starting at `S` (ms):

- The implementation calls the existing `splitmix64` and `fnv1a64` (ADR-0004); it adds no second copy.
- `base = splitmix64(seed + S)`; `key(item) = splitmix64(base xor fnv1a64(id))`.
- The eligible items are ordered by `key` ascending (unsigned), ties by id. Call it the walk order.
- `padToGrid` packs a gap `[S, E)`: pass over the walk order, taking each item whose runtime fits what is left; repeat
  passes while a pass takes at least one item. An item may repeat across passes, never twice in one pass. The same
  items in another pool order give the same result.
- `betweenEveryN` takes the first item in the walk order that fits the room.
- **The remainder is the station-ID slate** (`ScheduleContent.Slate`, section 7), never a drift off the grid. The packer does not
  search for an exact fit (a subset-sum); greedy and stable beats exact and surprising.

### 5. Fit with the lineup and tail repair (ADR-0025)

A filler block is a program block whose item is a filler item, so the guide and player need no new block kind. Packing
is a pure function of seed, slot, room and pool, so a repaired tail re-runs it and stores no extra filler state beyond
the blocks the record already holds. A gone filler item is replaced by re-packing its slot (not by `GapFill`, which
draws on the program pool). When the filler source is empty or all gone, the slot is a slate.

### 6. Version

A file with a filler mode other than `none` is written as **`formatVersion: 8`**, which defines scheduling, so an older
reader says "update required" (the Filler section already says so). The app's lineup-file version moves only if the
record gains a filler marker. Until then no writer writes a mode but `none`.

### 7. The station-ID bumper and custom filler

The built-in filler is an animated **station-ID bumper**, built natively in Jetpack Compose from the channel's own
logo or channelmark, its band colours, its live channel number and its schedule, for example "YOU'RE WATCHING" + the
mark + "Front Lines" + "CHANNEL 240" + "UP NEXT" or "UP NEXT AT 9:00 PM" over "The General" (worded by the schedule alone, never "later"
for the next show). Every third break on a channel also promotes a show later the same broadcast day, by time of day
("TONIGHT AT 8:00 PM"), chosen deterministically from the schedule with no network. It works alone, with no
`filler.source` configured. A viewer may also point `filler.source` at their own commercials or videos, and the walk
order of section 4 picks from them; the bumper fills what they leave.

Look (signed off by the owner, 2026-12-24 6:57 PM ET):

- A flat, centred broadcast layout: a 20 sp eyebrow, kicker and channel chip, and 36 to 44 sp titles. The typed channel
  name stays under the channelmark on every channel, for reading at ten feet.
- A subtle `STATIONBREAK` corner bug, bottom right inside the 4:3 safe core: Space Mono Bold 14 sp, `BrandColors.Muted`
  (`#B3AB9D`) at 0.55 alpha, no border.
- Silent in v1: no chime or bundled audio (a sound may be added later).
- A longer `padToGrid` gap switches to a "COMING UP" slate of three schedule slots with a live countdown bar
  ("UP NEXT IN M:SS").
- It renders inside the Pro 4:3 safe core, with black sidebars when 4:3 is on, and reuses `CrtOverlay` when the CRT look
  is on.

## Decided by the owner

1. **Free or Pro:** Pro.
2. **Format change:** the next `formatVersion` (8) defines scheduling; older readers say "update required".
3. **App channels and the grid:** `padToGrid` channels write `alignToGrid=true`, with a 15 or 30 minute grid;
   `betweenEveryN` channels keep `alignToGrid=false`.
4. **Time for `betweenEveryN`:** the planner counts a filler slot in its run, with golden vectors.
5. **Station-ID asset:** the animated bumper of section 7, and optional custom directories through `filler.source`.

## Decided when it was built

- A viewer's own directory reaches `filler.source` through the existing `library`, `collection` and `tag` sources. There is
  no new source kind. This is a default and is reversible: a new kind can be added later, as one more format change. From
  version 8 `filler.source` may be left out, and the bumper fills.

## Consequences

Existing lineups are untouched. Filler brings one more recorded input (the pool and its tiers) that a repair must read.
