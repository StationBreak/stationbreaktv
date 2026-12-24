# ADR-0037: Filler between programs (#91)

- **Status:** Proposed, 2026-12-24
- **Date:** 2026-12-24
- **Decided by:** open; the calls marked "default" are reversible and wait for the owner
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

## Decision (proposed)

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

So no Adult below 100, no Teen below 67, no Family below 34. An `Explicit` item is never filler (default; Explicit airs on
After Hours alone and a bumper there is not worth a second rule). Household hides and age gates (#991) apply to filler
too. The caller supplies the tier; the packer only applies the table.

### 3. Modes

- **`none`**: nothing changes.
- **`padToGrid`**: a gap before the next grid mark (today a slate) is filled with filler. Only meaningful when
  `alignToGrid` is true.
- **`betweenEveryN`**: after every Nth program of a channel's day, one filler item is aired, if one fits the room the
  planner gives it. N counts programs aired on the channel's day in order, filler and slates not counted.

### 4. Deterministic packing

All choices come from the channel's rules `seed`, never `Random`. For a slot starting at `S` (ms):

- The implementation calls the existing `splitmix64` and `fnv1a64` (ADR-0004); it adds no second copy.
- `base = splitmix64(seed + S)`; `key(item) = splitmix64(base xor fnv1a64(id))`.
- The eligible items are ordered by `key` ascending (unsigned), ties by id. Call it the walk order.
- `padToGrid` packs a gap `[S, E)`: pass over the walk order, taking each item whose runtime fits what is left; repeat
  passes while a pass takes at least one item. An item may repeat across passes, never twice in one pass. The same
  items in another pool order give the same result.
- `betweenEveryN` takes the first item in the walk order that fits the room.
- **The remainder is a station-ID slate** (`ScheduleContent.Slate`), never a drift off the grid. The packer does not
  search for an exact fit (a subset-sum); greedy and stable beats exact and surprising.

### 5. Fit with the lineup and tail repair (ADR-0025)

A filler block is a program block whose item is a filler item, so the guide and player need no new block kind. Packing
is a pure function of seed, slot, room and pool, so a repaired tail re-runs it and stores no extra filler state beyond
the blocks the record already holds. A gone filler item is replaced by re-packing its slot (not by `GapFill`, which
draws on the program pool). When the filler source is empty or all gone, the slot is a slate.

### 6. Version

A file with a filler mode other than `none` is written with a new `formatVersion` that defines scheduling (the Filler
section already says so), and the app's lineup-file version moves only if the record gains a filler marker. Until then no
writer writes a mode but `none`.

## Open questions for Phil

1. **Free or Pro?** Default: Pro (a per-channel option beyond the starter lineup). Not decided.
2. **Format change.** Default: the next `formatVersion` (8) defines scheduling and old readers say "update required".
   Alternative: a reader that ignores unknown filler and plays without it, which the format now forbids.
3. **App channels and the grid.** The app writes `alignToGrid=false`, so `padToGrid` has no gaps there. Default: filler
   channels write `alignToGrid=true`.
4. **Time for `betweenEveryN`.** Default: the planner counts a filler slot as part of its run, so the planned end of the
   day absorbs it. This changes where programs land and needs golden vectors in the format.
5. **Bundled station-ID asset** for the slate (backlog F3.1): still the existing card.

## Consequences

Existing lineups are untouched. Filler brings one more recorded input (the pool and its tiers) that a repair must read.
