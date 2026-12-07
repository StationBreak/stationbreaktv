# ADR-0034: Curated passes, and every channel at rules format 6

- **Status:** Accepted 2026-12-04, after the owner's decisions 1 to 10 below, with crew:architecture OK and crew:data review
  at the plan stage. The implementation PRs get their own reviews.
- **Date:** 2026-12-04
- **Decided by:** the owner (decisions 1 to 10 below); the team lead (the technical calls)
- **Issue:** [#1278](https://github.com/StationBreak/stationbreaktv/issues/1278)
- **Builds on:** [ADR-0002](0002-determinism-scope.md) (determinism), [ADR-0004](0004-kmp-shared-core.md)
  (`splitmix64`, `fnv1a64`), [ADR-0026](0026-studio-fold-2.md) (the release gate and the one-time rewrite),
  [ADR-0027](0027-v5-release-rule.md) (a behaviour version; the Android-only exception)
- **Informs:** [docs/rules-format.md](../rules-format.md) (Format version, `curated`)
- **Extended by:** [ADR-0035](0035-curated-fair-walk-format-7.md) (format 7 changes the walk of a pass; format 6 stays frozen)

## Context

A `curated` channel builds each day on its own, from the day's seed. Day N+1 does not know what day N aired. On a deep
pool this repeats titles long before the pool has been shown. The owner's complaint in #1278 is the same: a deep
library, and the same titles back within days.

The spike on branch `spike/curated-v6` (never pushed) ran four rounds. The first designs (`p = floorDiv(dayStart, L)`)
failed review: the pass position moves by about `p x dL` when the pool changes, and `p` is about 800 counted from 1970.
Real starter pools change by design (share-cap keeps, a sliding `TrimWindow`, one new episode, a channel toggled, weights
re-homed), and starters use unaligned runtimes (`alignToGrid = false`). In the sim that design moved the start of a day
by a median of 85 to 413 hours per day under daily change. The geometry below (G4 in the spike) replaced it.

**All numbers are from a synthetic library, on the JVM, 120 days, a 24-hour epoch, starting at epoch index 20791.
Nothing was run on a TV.** Shapes: `prod` (unaligned runtimes, two mega series of 1200 episodes with share-cap keeps so
the `TrimWindow` slides daily, 30 series, 150 films, weights 3 and 2 on 24 titles; a pass of about 55 days),
`prod-nokeeps` (the same without the keeps), `kids-aligned` (60 series of 25 episodes of 11 to 14 minutes on a 30-minute
grid), `deep-w` (900 items, 38% weighted), `pool-2d` (72 items, about 2 days), `sub-day` (12 films).

| Shape, no pool change | Format | Distinct titles at 120 days | Most repeats, one weight-1 title | Days until the whole pool had aired |
| --- | --- | --- | --- | --- |
| prod (2644 items) | 5 | 631 | 15 | not within 120 |
| prod (2644 items) | 6 | 2453 | 5 | not within 120 |
| prod-nokeeps (1150) | 5 | 607 | 15 | not within 120 |
| prod-nokeeps (1150) | 6 | 1150 | 8 | 80 |
| kids-aligned (1500) | 5 | 1497 | 13 | not within 120 |
| kids-aligned (1500) | 6 | 1500 | 9 | 28 |
| deep-w (900) | 5 | 665 | 15 | not within 120 |
| deep-w (900) | 6 | 900 | 5 | 82 |

The `prod` and `prod-nokeeps` rows are from round 4 (the final rotation). The other rows are from round 3 and were not
re-run after the rotation changed. No two consecutive days were identical in any run of these shapes (an earlier
seeded-pairing design gave 50 in 120 on `kids-aligned`; see Alternatives).

What the numbers do not show:

- Where the pool changes daily (one new episode a day, or a toggled channel), the minimum gap between two airings of a
  weight-1 title stays about 0.03 days (under an hour). That is the churn, not the fill. The fill rule below fixes the gap
  only on days without a pool change.
- Pools of a day or less repeat all day by necessity. They keep the day-by-day layout.
- The position of the day in its pass moves on a library change. How often is in Consequences.

### Small pools (round 4, unaligned films 85 to 125 minutes, no weights, 60 days)

`overlap` is the mean share of day d+1's programmes that also aired on day d. `slack` is `(P x E - L) / (P x E)`: the share
of the period that is not new content.

| Pool, days | Items | P | Slack | Overlap, format 5 | Overlap, passes | Distinct in 14 days, format 5 | Distinct in 14 days, passes |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 1.1 | 16 | 2 | 0.43 | 0.84 | 0.84 | 16/16 | 16/16 |
| 1.5 | 21 | 2 | 0.23 | 0.61 | 0.51 | 21/21 | 21/21 |
| 2.0 | 28 | 3 | 0.31 | 0.47 | 0.18 | 28/28 | 28/28 |
| 3.0 | 42 | 4 | 0.24 | 0.32 | 0.08 | 42/42 | 42/42 |
| 4.0 | 56 | 5 | 0.20 | 0.27 | 0.06 | 54/56 | 56/56 |
| 6.0 | 83 | 7 | 0.14 | 0.18 | 0.03 | 74/83 | 83/83 |
| 8.0 | 110 | 10 | 0.20 | 0.14 | 0.01 | 90/110 | 108/110 |

At 1.1 days passes are the day-by-day layout (overlap 0.84 either way) with 43% slack. At 1.5 days they help little. From 2
days they help a lot. That is the reason for the threshold below.

## Decision

### Decided by the owner, 2026-12-04

1. `formatVersion` 6 is approved for #1278.
2. The goal is full coverage: a curated channel airs its whole pool before any weight-1 title repeats.
3. Weights follow **option B**: each pass airs every title at least once, and a weight-`w` group airs `w` times per
   pass, evenly spread ("like real broadcast television").
4. A library change may reshuffle the position and repeat a few recent titles once. Titles added to the pool may wait
   until the next pass. The scheduler never crashes and never produces an empty day.
5. The schedule stays a pure function of (server, epoch, channel). Nothing is persisted on the device. Day N+1 never
   depends on a built day N.
6. Pools shorter than the threshold keep the day-by-day layout (see 10 and the Gate below).
7. **Android-first.** The ADR-0027 exception applies to format 6: the Fire OS build that reads 6 also writes 6, without
   waiting for the Vega OS and Roku ports and without a check of every TV.
8. Existing custom curated channels and edited starters move to 6, once (ADR-0026 part 3's mechanism).
9. "Bring everything into alignment": custom curated channels at format 3 or 4 move to 6 as well. What they pick up that
   they did not have: the **spread day end** (format 5) and, for a file at 3, **studio fold 2** (format 4; it matters only
   if the channel has a studio source, exclusion or filter).
10. **"Align all channels to format 6": every channel that has a rules file moves to 6 once, in any ordering mode**, if it
    passes the move test (see Versioning). Leftovers channels (no rules file) and unusable channels (raw JSON kept) are not
    moved. The writer floor is 6 for all new channels. A shuffle or chronological channel at a version below 5 picks up the spread day end and, below 4, studio
    fold 2, as in 9. Inside format 6, a curated pool of **1.5 epochs or less keeps the day-by-day (format 5) curated
    layout**; passes apply above 1.5 epochs.

### Decided by the team lead, 2026-12-04 (technical)

- The pass-boundary guard of the first draft is **out** (it removed a handful of repeats per pass for an extra walk and a
  second vector set; a later format version can add it).
- The pass seed carries a domain **tag**.
- The rotation of a group's run list is **multiply-high**: `start = mulHigh(key, runCount)` (pinned in the key-order vectors).
- The ladder rung is picked from `L` with **each capped series counted at its keeps cap**; `pos` is taken modulo the real `L`.
  `layoutTail` and the repair callers receive the keeps.
- **Over the limit:** an input of 2^24 items or more (the list as given) is an input error. No fallback.
- **DayTail:** `count(id) = max(occurrences in pastAirings, 1 if the id is in aired)`. The fill base is the filtered list.
- The v6 **fill rule** is in.
- **Starters keep the existing keeper path** (ADR-0027); the one-time move must not touch a keeper's `previousRules`.
  **Custom channels move at a stored move boundary, not on read** (no lineup schema change, no `previousRules` on custom
  sources). "Never cut a playing show" does not hold beyond `KEEPER_COPIES` for starters: past that cap a starter
  switches at once, as in ADR-0027.
- `shuffle` mode's layout is unchanged (only its version and what format 5 and 4 add move; see decision 10).

### The definition

Format 6 adds no field. It changes how a curated day is built. Where this text says "frozen", it means **frozen when the
first build that reads 6 ships (PR 3)**. A doc fix before then is cheap; after it, a change is a new format version.

**Gate.** Passes apply when the file says 6, the ordering mode is `curated`, and `L > 1.5 x epochMs`, where `L` is the pass length (weighted, weight copies included, left-out runs excluded), not the raw
airtime of the pool. In every other case
(a file that says 5 or lower, other modes, a curated pool of 1.5 epochs or less) the layout is the format 5 layout: the
per-day curated order, the spread day end and studio fold 2. A pool that crosses `1.5 x epochMs` changes layout once.
At or below the threshold none of the rules below apply (not the seed-free runs, not the fill rule).

**Limit.** The 2^24 limit applies to **every curated day in a file that says 6**, including a pool at or below the
threshold. `buildDay` rejects an input of 2^24 items or more (the list as given, counted before any item is read or
filtered) with an `IllegalArgumentException` ("At most 16777215 items may
be given to a curated day"), as the existing 2^26 rule does for the other modes. No fallback to format 5. With weights of
at most 3 and slots of at most 2^27 ms, `L <= 3 x 2^24 x 2^27 = 2^52.6 < 2^53`, the exact range of a JS Number (the Vega
port). The check counts the input, so it cannot be skipped by filtering.

**Runs, seed-free.** Runs are formed without the seed. In each group, pairs are formed in the group's in-group order, left
to right. The seed rotates only whole runs, never the pairing. This makes the real cycle length equal `L` exactly (seeded
pairing gave a cycle of about `L/2` on the aligned short-pair shape, and 50 identical days in 120). One run-forming
function is used by the walk and by the pass length.

**Rotation, multiply-high.** A group's run list is rotated to start at run `mulHigh(key, runCount)`. The `key` is the
**walk group key under the pass seed**, as `WalkGroup.key` computes it: `splitmix64(passSeed + fnv1a64(id))`, where `id` is
the group's id and `passSeed` is the tagged pass seed below. It is not a bare `fnv1a64`. `mulHigh(a, b)` is the high 64 bits
of the unsigned 64 x 64 product. It replaces `key mod runCount`, which made one added episode move 3.9% of the items by more
than a day. `mulHigh` is defined in the doc's Primitives section (with the 32-bit-limb method for BrightScript and JS);
`fnv1a64` and `splitmix64` stay the only hashes (ADR-0004). The key-order vectors (PR 3) pin keys x counts with the
expected starts, including counts 1, 2, a power of two and a large one.

**Weight copies.** A weight-`w` group's run list is repeated `w` times in the pass. `w(group)` is the largest title weight
in the group (the walk's own rule). The walk advances a group by `runtime / w`, so the `w` airings come out evenly spaced
(gap about `L/w`) by the existing walk, with its 90-minute key jitter and 180-minute repeat gap.

**Pass length.** `L = sum over groups of w x (sum of slot(run))`, over runs whose slot is at most the epoch. Runs with a
longer slot are left out. `L` depends on the pool and the weights, never on the seed. Pool means the pool after the keeps
and the `TrimWindow` have been applied, so `L` here is the real length of today's walk.

**Pinned passes with a ladder.**

- **Rung length.** `Lr` is `L` where, per group, a series that has a keeps entry counts as
  `w(g) x max(cap, the sum of the slots of the group's runs)` (only runs whose slot is at most the epoch, as in `L`): never below the group's real length, so `Lr >= L` and
  `m = ceil(Lr / epochMs)` equals `ceil(max(Lr, L) / epochMs)`. (On an aligned grid a capped series' slots can round up past
  its cap; the `max` keeps `m` at what the walk needs.) The period in days is `P = ladder(m)`, with
  `ladder(m) = ceil(m / s) x s` and `s = max(1, highestOneBit(m) / 4)`. **Frozen:** the step is a quarter of the largest
  power of two at or below `m`, at least one epoch. Counting the cap keeps the daily window slide from moving `P`.
  `layoutTail` and the repair callers receive the keeps and compute the same `P`; they must not use the trimmed pool alone.
- `k = n - ORIGIN`. **`ORIGIN = 20760`, frozen.** It is an **epoch index**, a count of broadcast days. Its calendar date
  depends on `epochHours` and `dayStart`, so it is not a date and a port must not "correct" it to one. Any fixed origin
  would work; this one is recent so the first pass is near the update. Changing it re-rolls every channel. `p = floorDiv(k, P)`
  and `d = floorMod(k, P)` is the day within pass `p`. `k` can be negative before `ORIGIN`; `floorDiv` and `floorMod`
  make it well defined.
- The day starts at `pos = (d x epochMs) mod L` of the pass walk of `p`, with the **real** `L`. The largest run `j` with
  prefix sum `Q[j] <= pos` is the start run, found by the binary search the continuous modes use. The layout wraps inside
  the pass (no concatenation of two passes).
- **The replayed head.** The period has `P` days and the pass has `L` of content, so the last days replay the head of
  the same pass in order. Bound: `P x E - L < (s + 1) x E + (Lr - L)` (it is `(s + 1) x E` when no window is capped).
  About a quarter of the period is only reached from `m >= 8`
  (where `s >= 2`); for small `m` the share is made of rounding up to whole epochs and is 14% to 43% in the table above
  (the head replays as whole extra days only from a pool of about 8 days: 6 of 60 days). Averaged over the production
  shapes it is about 10%.
- No stored state, and no loop over earlier days or passes. `p` grows by one per `P` days and only seeds the walk.
  Displacement does not depend on it, because `P` is pinned, not derived from `p`.

**Pass seed, tagged.** Pass `p` is the curated walk with seed `Epochs.seedN(Seed(seed xor TAG), p)`, where `TAG` is
`fnv1a64` of the ASCII bytes `stationbreak.curated.pass.v6`. This keeps a v6 pass seed apart from a v5 day seed
(`seedN(seed, n)`). The tag string and its value go in the vectors.

**Fill rule (frozen).** The planned end of a day, in both the gather fill (`fillEnd`) and the spread visit, starts half a list
away. The list the fill indexes is the cycle **rotated to the day's start run** (index 0 = the start run): unfiltered for
a built day (weight copies included), filtered for a tail. `firstItem` is the number of items in the runs before the first
run that did not fit; the fill starts at `(firstItem + floorDiv(items, 2)) mod items`, and a group's fill members are sorted
ascending by `(firstItem + v) mod items` in that rotated list ("cycle order" means this rotated order). A built day equals
a tail from its start with nothing aired, by construction. An item the fill
places is then at least half a pass from where the walk reaches it, which removes the replay of #546 on days without a pool
change. Breaks and the planned end are otherwise unchanged. The vectors cover the aligned case (`fillEnd`) and the
unaligned case (spread).

**DayTail contract.** For a v6 curated day above the threshold, the tail is:

1. locate the start run at the day's own `dayStart` on the **unfiltered** pass (with the keeps, so `P` equals the
   day's);
2. rotate the unfiltered pass cycle to that run;
3. remove aired runs by count: `count(id) = max(occurrences in pastAirings, 1 if the id is in aired)`, computed once per
   id (O(n)). A run is dropped only when every item of it still has a count above 0; dropping consumes one count per item. A
   later weight copy of an aired title stays in the tail while copies remain;
4. lay out the filtered list from `fromMs`; the fill base is that filtered list (a tail is a new layout from `fromMs`). If
   every run was removed as aired, the tail keeps the whole unfiltered rotated cycle (as version 5 does).

So a v6 tail is "the pass slice at the day's start, aired runs removed by count", deterministic. With nothing aired the tail
from the day's start equals the built day block for block. In the spike, tails from +6, +12 and +18 hours re-aired 0
programmes already aired in 11 of 12 cases and 1 in the other.

### Library changes

A change of about 10% of the pool, a weight edit (weights are a side input of the day) or a pool crossing a rung moves `P`,
and therefore `p`, `pos` and the seed. That is a reshuffle of the channel with a few recent titles repeated once
(decision 4). An ordinary change moves the walk little. Round 4, same seed, `prod-nokeeps`:

| Change | Items moving more than 24 h | p99 | Max | Median |
| --- | --- | --- | --- | --- |
| add one episode to a series | 0.0% | 11.2 h | 15.0 h | 0.32 h |
| add one film | 0% | 1.67 h | 1.7 h | 1.67 h (its own slot) |
| one item's runtime +30 s | 0% | 0.01 h | 0.01 h | 0.00 h |

About 27% of items move more than an hour after an inserted episode: that is the insertion shift (its slot, 0.3 to 1.1 h with
weight copies), not a reshuffle. So the walk is **stable under small changes**, not exactly insertion-stable: an added
episode moves every later item by about its slot and no item by more than 15 h. The sim asserted no crash and no empty day
in every run.

## Versioning and release gate

**Format 6 is a behaviour version, like 5.** It adds no field. `ChannelRules.requiredVersion` never reports 6.
`writeVersion` never lowers a file that says 6. A file that says 6 keeps everything format 5 does (studio fold 2, the
spread day end).

**Order of work: the definition first, then the scheduler, then the reader, then the writer.**

1. PR 1 writes the definition into `docs/rules-format.md` (docs only; the vectors and the v6 schema land with PR 3).
2. PR 2 builds the scheduler behaviour behind a policy only tests can set. No reader accepts 6.
3. PR 3 makes the reader accept 6 and moves every "1 to 5" count and message (`RulesFormats` count, the `ChannelRules`
   message, `SUPPORTED_FORMAT_VERSION`) in the **one** PR that first reads 6. Nothing writes 6.
4. PR 4 flips the writer gate and moves the channels.

The reader never accepts 6 before the definition is settled. "Frozen" starts when PR 3 ships in a build.

**The writer gate and the exception.** In the Fire app the writer is behind `WRITES_FORMAT_6`, like `StudioFold2Gate`,
`false` until PR 4, `true` from it (`CuratedAcrossDays.WRITES_FORMAT_6`). By decision 7 the ADR-0027 exception applies: the build that writes 6 ships in the same release as
the code that reads and lays out 6, or after it, never before, and after the read-4 and read-5 code. The Vega OS and Roku
ports must read 6 before their first release.

**Minimum Fire build that reads 6.** The first release that contains PR 3 (#1290, merge `1ba33f40e`, "the reader accepts
6"); a build before it shows a 6 file as "update required". PR 4 ships in that release or after it, so no build writes 6
that cannot read it. The release tag is assigned at release time (`release:fire-v1`).

**How PR 4 does it.** `ChannelRules.newRulesWriteVersion` has the floor of 6 in every mode; `StarterCatalog.VERSION` is 33
(starters resolve at 6 through the catalog-4 path: a keeper holds today's rules in `previousRules`, any other starter
switches at once). The move test is `FormatSixMove.passes` in `core:rules`, a pure function, worked out once per rules
instance (`ChannelRules.atFormat6`). The marker is **per device and per account**: this TV's first start of the release
that writes 6, a small file next to the lineup file (`<server>/<user>.json.move`, written with the staged writer), read
through `LineupStore.moveMarker`. It is **not a field of `Lineup`**: the service entry asks for it once per session and
keeps the answer, a failure included, so a session never changes its mind, and passes it as a parameter (`rulesAt`,
`Lineup.rolled`, the day build, the play key, the day input; `Revisioned.moveMarkerMs`). A custom channel, and an
**edited starter** (the catalog never re-resolves it and it holds no previous rules, so it follows the custom rule), reads
as 6 for a day that starts after the marker, and `rolled` stores the move once the channel's own day has started after the
marker. An unedited starter is never moved by the marker. A keeper's `previousRules` is never touched. The seq 0 fixes of
a starter whose rules for today changed at once are dropped in the same save (`TodayRepairs.withoutBuiltFixes`, which
clears `lostCheck`), and so are those of the coming days of a custom channel or edited starter that moves at the marker
(`withoutMovedDays`, as the lineup is read), because an older build recorded them over days now laid out as 6.

**A clock that was wrong.** A stored marker that does not read, or is earlier than the build date, was written under a
wrong clock and is replaced; nothing is recorded while the clock reads before the build date (`MoveMarkerClock`). A
marker in the future is **kept**: a clock that ran ahead at the first start only delays the move (nothing moves while the
clock is behind it), where replacing it could move a day that has aired. A marker that cannot be read or written is no marker, and nothing moves.

**Per device, not per account.** Two TVs on one account have two markers, so their custom channels can switch to 6 on
different days: the lineup file is per device. This is accepted, Android-first. After a
downgrade to a build that does not know the marker, the `.move` file stays where it is and a later upgrade reads it
again. If that marker is already in the past, a channel the downgraded build still held at 5 moves on the current day at
once, not at the first boundary after the upgrade; `withoutMovedDays` drops the repair record's fixes for the day that
changes, so the record stays right. A marker more than a day past the clock is reported (`MoveMarkerInFuture`).

**Downgrade safety.** Before the first save that holds rules at 6 the lineup file as it stands is kept as
`<name>.v<N>-rules6.bak` (N its lineup version; the first copy is never replaced; `forget` removes it; a build older than this one does not know the tag, so its `forget` leaves the `.bak` orphaned). The file a moved
channel is saved in has exactly the key set an older reader knows, so it is shown as "update required" and kept, never
set aside.

**What moves (decisions 7 to 10).** With the gate open:

- **Every new channel** (from scratch, or copied from a built-in) is written at 6. The floor of 6 over `writeVersion`
  applies to all ordering modes.
- **Every unedited starter**, through a `StarterCatalog.VERSION` bump, on the keeper path of ADR-0027.
- **Every existing channel that has a rules file**, in any ordering mode, at a version from 1 to 5, **including edited
  starters and imports**, is rewritten to 6 once, with ADR-0026 part 3's mechanism (idempotent), **if it passes the move
  test below**. "Every channel" does **not** include leftovers channels (they have no rules file) or unusable channels
  (their raw JSON is kept as it is).
- `writeVersion` never lowers a 6 file.

**The move test.** A file moves to 6 only if both hold:

- (a) `copy(formatVersion = 6)` builds with **nothing dropped**: no extra is lost to the v6 vocabulary, and
  `requireFreeExtras` passes;
- (b) its decoded rules at 6 **equal** its decoded rules at its own version, comparing **every field except
  `formatVersion`**; a decode at 6 that fails counts as "not equal". So no dormant field becomes live. Fields that are
  dormant below their version are: v1 `filters` and `ordering.caps`; v1 and v2 `filters.tags`, `studios` and `notGenres`,
  the per-kind runtime windows, `ordering.repeatGapMinutes` and `ordering.pairUpToMinutes`; and v2's unchecked v3 parts.

Otherwise the file **keeps its version**, is shown as it is, and the read, import and save invariant skips it too. The test
is **pure**: a function that returns yes or no. It is never a try/catch inside `LineupCodec.decode`. This is why a move
can change a day in exactly two ways, the spread day end and studio fold 2, and in no other.

**What a moved channel picks up.** At 6 a channel gets, besides what this ADR adds for curated channels above the
threshold:

| Moves from | Picks up |
| --- | --- |
| 1 to 4 | the spread day end (format 5): the time left at the end of the day is spread as breaks instead of gathered |
| 1 to 3 | studio fold 2 (format 4), for a studio source, exclusion or filter (ADR-0026's closing of look-alike names) |
| a curated channel above 1.5 epochs, any version | passes, weight copies, the fill rule |

Nothing else changes, because of the move test: no dormant field becomes live. Every day of every moved channel is rebuilt
once, because its input changes.

**The switch is at the boundary, per kind.**

- **Starters** keep the existing keeper path (ADR-0027): a keeper holds today's rules in `previousRules` until the boundary.
  **The one-time move must not touch a keeper's `previousRules`.** "Never cut a playing show" holds for starters only up to
  `KEEPER_COPIES`: a starter beyond that cap switches at once, as in ADR-0027.
- **Custom channels move at a stored move boundary, not on read.** There is no lineup schema change and no `previousRules`
  on a custom source. The **move marker** is one boundary per device and account, written durably on the first start of the
  release that writes 6. It equals the first broadcast-day boundary after that start (per channel's own day start). It is stored
  **outside the lineup file**, in an app-side per-account store (a small file beside the lineup file), so an old build
  ignores it. A custom channel at 1 to 5 that passes the move test is **read as 6 for days that start at or after the
  marker**: a pure function of (stored lineup, marker, day), deterministic across restarts, with no running roll needed. A
  custom channel on air at the first start keeps its file until the marker. From the marker on, the read, import and save
  invariant applies to it. **A save before the marker must not write 6 for a custom channel not yet moved**: it saves at its
  `writeVersion` (5 or lower), and moves at the marker. A restart mid-day before the marker leaves it at its old version.
  If the TV is off across the marker, the first start the next afternoon reads the channel as 6 for that day.

**What an old reader does with a v6 file.** A reader that stops at 5 sees a 6 file after a downgrade, a restore or an
import. It shows the channel as "update required", off the air, and keeps the file byte for byte. It fails closed.
**Because every channel that moves is written at 6, each of them shows "update required" on a downgraded build, not only the
curated ones.** A channel that failed the move test keeps its version and still airs. A
downgraded build that reads a catalog it does not know freezes its planner on the lineup (the ADR-0027 consequence), so
every starter shows as unusable too.

**No rollback.** `writeVersion` never lowers a 6 file. A later release cannot turn the passes off by writing a lower
version. The way out is a format 7 that behaves like 5 again, or a one-time migration recorded in its own ADR.

**Stored days: what the code does.** The input of a stored day (`LineupDays.DayInput`) includes the scheduler settings
(`SchedulerSettings`), and `PersistedDays` is keyed by the app build. The v6 policy (passes, or none) is a **data-class
property of `SchedulerSettings`**, so a channel that moves has a different day input and the day is built again at the
boundary, with **no new hold name**. This ADR does not assert that `formatVersion` is in the day input directly: the
policy carries it. PR 4 tests that a stored v5 day is not reused for the same channel after the switch, and that a policy
that is not part of `SchedulerSettings` equality fails a test.

**The repair record, a mid-day change.** `DayRecord.compose` keys on `(channel, n)`. A fixes-only `DayRecord` written under
v5 holds `LostFix` windows placed over the v5 original. If the day changes under it (a non-keeper starter that switches
at once, the rehinted path, or the one-time move of a channel that is not held), those windows sit over a different
`original()`. The rule:

- **Keep** a selection repair (`ChannelRepair`) and a channel's own fixes (`seq > 0`) for the rest of the day.
- **Drop only the `seq 0` fixes**, in the **same step** that moves that channel (the one-time move, a non-keeper starter
  switch, the rehinted path). No repairs wire change.
- **After a drop, clear `lostCheck`**, so the lost-block check runs again on the new day.
- A keeper, and a custom channel (which moves at the stored marker), switches at the boundary, so its record is not touched mid-day.

PR 4 tests each: a non-keeper starter switching mid-day, a keeper that holds to the boundary, the rehinted path, a custom
channel under the hold, a record with `seq > 0` that survives, and `lostCheck` cleared after a drop.

## Vectors and schema to add

PR 1 writes the definition in `docs/rules-format.md` only. The vector files and the v6 schema need computed values, so they
land with the reader PR (PR 3), generated by the generator in `scripts/rules-format/` and checked by the scheduler tests of
PR 2. Until then the doc says that no build reads 6 yet.

- `docs/rules-format/channel-rules.v6.schema.json`: same fields as v5; `formatVersion` allows 1 to 6.
- `docs/rules-format/vectors/lineup-v6.json`: whole days at a realistic epoch index (near 20791) with weights 1, 2 and 3; a
  pool above and below one day and **just above and just below the 1.5-epoch threshold** (below keeps the format 5 layout);
  a ladder table (`P` for several `Lr`, including `m` just below, at and above a power of two and at a rung); a rung picked
  with a capped series at its cap; **a cap below the aligned slots (`Lr >= L` always, so the rung uses the slots)**;
  a day in the replayed head; a day crossing the pass wrap; a pool change that moves
  `P`; the pass-seed vector with the tag (string and value); a pair at a run boundary; a day with the fill rule under
  aligned (`fillEnd`) and unaligned (spread); a negative `k`; a day for a moved shuffle and chronological channel at 6.
  Generator in `scripts/rules-format/`; `LineupV6VectorsTest` reads it.
- `docs/rules-format/vectors/key-order-v6.json`: seed-free runs, weight copies of 1, 2 and 3, and the **multiply-high
  rotation**: keys x run counts with the expected starts (counts 1, 2, a power of two, a large one).
- `docs/rules-format/vectors/repair-tail-v6.json`: a tail from the day start equals the day; a tail with an aired weight
  copy keeps the later copy; **a mid-day tail** (from +6, +12 hours) that starts at `fromMs`, ends at the day end and
  re-airs nothing already aired.
- `docs/rules-format.md`: a Version 6 paragraph and changelog line; a version-gated rewrite of the `curated` section
  (per-day order and reset text for 1 to 5 and for 6 at or below 1.5 epochs; passes, ladder, seed-free runs, rotation, fill
  rule above it); the Format version and Version gate sections (the sentence that rejects 6 moves to 7); the start-run
  paragraph; the 2^24 limit; the note that `ORIGIN` is an epoch index; **`mulHigh(a, b)` in the Primitives section**: the high
  64 bits of the unsigned 64 x 64 product, computed from 32-bit limbs (split `a` and `b` into high and low 32-bit halves,
  form the four partial products, add the carries from the middle terms, so no 128-bit or 64-bit-overflowing arithmetic is
  needed; a BrightScript or JS port does it on the limbs), with test pairs in the key-order vectors. `RulesFormatDocTest` and `FormatVersionGateTest` pin
  these.
- `fixtures/synthetic-lineup.json` bump (PR 4).

## Consequences

- A curated channel with a pool over 1.5 epochs airs its whole pool before a weight-1 title repeats, in the shapes above:
  900 of 900 in `deep-w`, 1500 of 1500 in `kids-aligned`, 1150 of 1150 in `prod-nokeeps` within 120 days. On `prod` (a pass
  of about 55 days and a daily sliding window) 2453 of 2644 had aired in 120 days. Weight-1 titles repeat at most 5 to 9
  times in 120 days against 13 to 15 in format 5.
- **No stateless closed form is independent of elapsed passes.** Any geometry counts time from some origin, and a change in
  `L` moves the content at "k epochs" by about `p x dL`. A fixed origin with the exact `L` was fine while young but five
  years on, with one new episode a day, moved the day's start by a median of 85 to 88 hours per day. A pass count from 1970
  moved it by 85 to 413 hours. A re-origin every 91 days bounded `p` but reshuffled every channel on a calendar. The pinned
  ladder does the one thing available: it makes flips of `P` rare and puts the unavoidable displacement into those days.
- **How rare, measured.** Day-start shift on a title that is not trimmed (so the sliding window cannot enter), `prod`,
  120 days: median 0.5 to 0.7 h, p90 below 1.9 h, and one 6.9 h day (on `daily`, the day a rung flapped once). On
  `prod-nokeeps` and `deep-w` the median is 0 to 2 hours and 0 to 5 days in 120 move more than 6 hours. Non-trimmed items
  never moved more than 0.9 h between consecutive days in the walk itself. Five years later (`@aged` rows) the shift is
  unchanged at about 2 hours. (This replaces an earlier claim that `prod`'s metric was "noise".)
- **A pool at a rung can flap, and the cap-counted rung removes the known noise.** On a `prod` variant stretched to sit 12
  minutes under the `P = 56` rung, a plain `L` flapped 72 times in 120 days (median shift 32 h, 25 jumps over 6 h); counting
  capped series at their cap gave **0 flaps and a median shift of 0.7 h**. The cost: that channel gets `P = 64` where plain `L`
  gave 56, so more of the period is replayed head (12.5% against 0%) and fewer titles aired in 120 days (**2235 against 2419**).
  `layoutTail` and the repair callers must take the keeps. **A residual remains**: a pool whose `L` sits at a rung for a
  reason other than a cap (a new episode every day crosses one legitimately; the sim saw 1 flap either way) can still flap.
  There is no stateless fix. Accepted. The earlier estimate of 0.4% of channels was for plain `L`; it is not a measured
  figure for the cap-counted rung.
- **Full coverage takes up to one pass, plus the slack.** Days until the pool had aired: 28 (`kids-aligned`), 80
  (`prod-nokeeps`), 82 (`deep-w`), 116 on one unlucky start (`deep-w`, five years later). Where a channel starts in its pass
  is a draw.
- **The head replays.** The period replays `P x E - L < (s+1) x E` of the head at the end: about 10% on average over the
  shapes, up to a quarter only for `m >= 8`, and 14% to 43% of the period for pools of 1.1 to 8 days (mostly rounding up to
  whole epochs; as extra whole days only from 8 days).
- **The threshold.** At 1.5 epochs or less a pool is a day and a half of content: passes would replay 23% to 43% of the period
  and give overlap 0.51 to 0.84 against 0.61 to 0.84 for the day-by-day layout. From 2 days the overlap drops from 0.47 to 0.18.
  A curated pool that crosses 1.5 epochs changes layout once; a small curated pool keeps what it has.
- **Weights mean something again, evenly.** Anchors air 1.2 to 3.1 times per pass (expected 2.5 for the 3 and 2 mix). The
  lower figures are the scenarios that re-home weights or add weight-3 copies and stretch `L`. Anchor gaps cluster around `L/w`.
- **Minimum gap.** Bounded only on days without a pool change (0.06 to 0.97 days for weight-1 titles in the stable rows; 0.03
  in the daily churn rows). A reshuffle can place a title near where it just aired.
- **Every channel that passes the move test moves, and each fails closed on a downgrade.** A household's lineup is rewritten
  once. Shuffle and chronological channels below 5 get the spread day end, and below 4 studio fold 2. A channel that fails the
  move test keeps its version and is not rewritten; leftovers and unusable channels are never moved. The cost of no rollback is as in
  ADR-0027, for every channel rather than for a few.
- **Cost (JVM only).** An O(n) pass length, one walk per day, a prefix-sum scan and a binary search. Nothing grows with the days
  elapsed. Warm, 900 to 2600 items: 0.7 to 2.4 ms per built day (format 5: 0.3 to 3.6), about twice format 5 on a
  pool of 1000 items. Expect 10 to 30 times that on an API 25 Fire TV, which is tens of milliseconds. This is an estimate.
  Measure on the Insignia before the gate flips.
- **Not measured:** a real device, the owner's server, the repair path under a mid-day pool change (specified above, tested in
  PR 4), and `shuffle`.
- Every port implements the passes, the ladder, the rotation, the fill rule, the DayTail contract and the vectors before any
  writer writes 6.

## Alternatives rejected

- **A. Weights as order only.** Rejected by the owner. Heavy groups drain first, so a weight-3 group is front-loaded into
  about the first third of every pass. The weighted share settles at the pool share, and "anchors air more often" is lost.
- **Pass index `floorDiv(T, L)` from 1970 (G0).** `p` is about 800 and a change `dL` moves the position by `p x dL`.
- **A fixed recent origin with the exact `L` (G1).** Fine while young, then dead: `p` grows with the origin's age.
- **A re-origin every Y days, staggered per channel (G3).** Bounds `p`, but reshuffles every channel on a calendar and is bad
  on short pools (2-day pool, 46% of weight-1 airings repeat within two days).
- **Pinned passes with `P = ceil(L / epoch)` and no ladder (G2).** `P` flips whenever `L` crosses a multiple of the epoch. A
  growing pool crosses one every ~22 days; a pool near one flips every day (6 identical days in 120, 64 jumps).
- **`key mod runCount` for the rotation.** One added episode moved 3.9% of the items by more than a day (p99 118.6 h). The
  multiply-high rotation: 0.0%, p99 11.2 h.
- **Seeded pairing with a branch for `pos >= C_p`.** On aligned short pairs `C_p` was about `L/2`, giving 50 identical days
  in 120. Seed-free runs make `C = L`.
- **A rung from the plain `L`.** 72 flaps in 120 days on a channel near a rung, when the cap of a series slides the window.
- **A pass-boundary guard** (`Z = min(epoch, L/4)`). Out: see the team lead's decision.
- **Passes for every curated pool above one epoch.** At 1.1 days the overlap is the same (0.84) and 43% of the period is
  slack; the benefit starts near 2 days.
- **A fallback to format 5 for a pool at or over 2^24 items.** It would be a silent change of behaviour with the size of
  the input. An input error is checked once and cannot be skipped by filtering.
- **Persist state on the device** (what aired, a cursor). Rejected by decision 5. It breaks "a pure function of
  (server, epoch, channel)", gives two TVs two lineups, and is lost on a reinstall.
- **Simulate the prior days.** Cost grows with the epoch index (about 20,000), and day N+1 would depend on a built day N.
