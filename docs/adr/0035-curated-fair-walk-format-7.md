# ADR-0035: The fair curated walk, rules format 7

- **Status:** Accepted 2026-12-06
- **Date:** 2026-12-06
- **Decided by:** the team lead (the technical calls; the walk and the move follow the issue's fix spec)
- **Issue:** [#1303](https://github.com/StationBreak/stationbreaktv/issues/1303)
- **Builds on:** [ADR-0034](0034-curated-passes-format-6.md) (curated passes, the one-time move, the marker),
  [ADR-0027](0027-v5-release-rule.md) (a behaviour version), [ADR-0004](0004-kmp-shared-core.md) (`splitmix64`, `fnv1a64`)
- **Informs:** [docs/rules-format.md](../rules-format.md) (The fair walk, version 7)

## Context

Format 6 (ADR-0034) put every curated channel on a pass walk. The walk tab advanced by `runtimeMs x 6 / weight`, and the
first tab was `(key mod 5,400,000) x 6 / weight`. Every group therefore reached the end of its runs at about the same tab,
so short weight-2 films ran out first and a long series was left alone at the end of the pass. With one group left, the
repeat gap is ignored and the longest-ago group goes, so the series played back to back. On a real curated channel of 56
titles and about 383 hours of pass, one deep series played from the early afternoon to the next morning, 22 episodes in a
row, with no films, and the three days after were almost all that series.

There are two causes, both in the format 6 walk:

1. **Films exhaust first.** The tab is airtime, so a group of many short runs and a group of few long runs finish at the same
   tab, but the short groups have far fewer turns to spend.
2. **The repeat gap cannot be kept for a saturated group.** A series with 142 runs in a pass of 383 hours needs 2.7 hours
   per run; no order keeps a strict 3 hours for it.

Measured over three passes of each channel (the issue's sim, not a TV): on the owner's library, 13 of 49 channels had a
lone-series tail of 10% of the pass or more (the worst single-series stretch 156.7 hours); on a synthetic first-two-seasons
library 10 of 48 (worst 1,069 hours); on a synthetic full library 8 of 48 (worst 3,095 hours). Moving a title to another
channel by metadata only moves the problem.

## Decision

**Format 7 is a behaviour version, like 5 and 6.** It adds no field. A file that says 7 plays the passes of format 6 (the
runs, the rotation, the weight copies, `L`, the period, the pass seed and its tag, the fill, the tails) with one change, the
pass walk. A file that says 6 keeps the walk of ADR-0034, frozen. `ChannelRules.requiredVersion` never reports 7, and
`writeVersion` never lowers a file that says 7. The scheduler policy is `CuratedPolicy.PassesFair` for 7 and `Passes` for
6; the walk is chosen by the rules file's version through that policy. The format 6 walk shares the new heap code (below);
its order is unchanged, which `CuratedWalkOracleTest` checks against the walk as it was before this change (a test-only
copy, over many random pools, step by step).

**V3d: the fraction of own runs.** A group has `u = w x runCount` turns in the pass. Its `j`-th run (from 0) has the tab
`(j x JIT + jit) / u`, with `JIT = 5,400,000` and `jit = key mod JIT`. The ready group with the smallest tab goes first,
compared **exactly** by cross multiplication; ties go by `key`, then group ID, as before. The weight copies, the 3 hour gap,
the pairing and the longest-ago fallback are kept. A group is spread across the whole pass by construction: the two
airings of a weight-2 film come half a pass apart, and a deep series and a handful of films finish together.

**Saturation.** A group is saturated when `u x G > 0.75 x L` (`G` the repeat gap, 3 hours by default, `L` the pass length),
in whole numbers `4 u G > 3 L`. Its effective gap is `0.6 x L / u` (`3 L div (5 u)`); every other group keeps `G`. A group
that cannot keep `G` is spread evenly with a gap it can keep, instead of having its gap ignored when everything else is
gone.

**Overflow.** `j x JIT + jit` is below 2^49 and `u` below 2^26 (fewer than 2^24 items, weight at most 3), so the cross
products are below 2^75. The Kotlin scheduler compares them as 128 bits (`mulHigh` of ADR-0034's primitives gives the high
word), so no input can overflow. A 64-bit signed compare is exact while `u` is at most 2^20, which every real pool is below;
a port may use it only with that guard.

**Selection and heaps.** The walk keeps a group's own gap, so a waiting group is ready at `last + gap`, and the group that
aired longest ago is the smallest `last`; the two orders differ once gaps differ. The walk holds a waiting group in two
heaps (by `last + gap` to wake it, by `last` for the fallback) that can remove from the middle. With one gap for every
group the two orders are the same, which is why the format 6 walk, run through the same code, gives exactly its old order
(`key-order-v6.json`, `lineup-v6.json` and `repair-tail-v6.json` are unchanged and pass).

## Versioning and the move

- `RulesLimits.SUPPORTED_FORMAT_VERSION` is 7; the vocabulary of 7 is that of 5 and 6; `docs/rules-format/channel-rules.v7.schema.json`
  allows 7; a build that reads up to 6 shows a 7 file as "update required" and keeps it.
- **Every new channel and every resolved starter is written at 7** (`FairWalk.WRITES_FORMAT_7`, floor 7 over `writeVersion`;
  `StarterCatalog.VERSION` is 34, recipes unchanged). Unedited starters switch through the keeper path of ADR-0027 and
  ADR-0034: a starter on the air keeps today's rules in `previousRules` until the boundary, any other beyond
  `LineupDefaults.KEEPER_COPIES` switches at once. So an unedited starter that is not on air switches to the new walk
  mid-day at catalog 34, as ADR-0034 accepted for catalog 33; a custom channel never does (it moves at a boundary).
- **Existing custom channels and edited starters at 1 to 6 move to 7, once, by the mechanism ADR-0034 used for 5 to 6.**
  `FormatSevenMove.passes` is the move test of ADR-0034 with target 7 (nothing dropped, nothing made live), worked out once
  per rules instance (`ChannelRules.atFormat7`). A channel at 6 passes it, so it reads as 7 for a day that starts after the
  marker, and `rolled` stores the move once the channel's own day has started after the marker.
- **The marker is new.** ADR-0034's marker is the first start of the build that writes 6, and for a TV that installed
  the beta of 6 it is already in the past; reusing it would move every custom channel on the current day, mid-programme,
  and the walk of a channel changes the whole day. The marker of 7 is the first start of the build that writes 7, in its own
  file next to the lineup file (`<name>.move7`; `.move` of format 6 is left where it is and `forget` removes both), so the
  move is at the first day boundary after that start, as for 5 to 6. Nothing else about the marker changes (a wrong clock,
  a future marker, a failure that means no marker and no move). `MoveMarkerClock.FLOOR_MS` is the build date of 7.
- **The legacy marker.** The build before this one read a channel at 1 to 5 as 6 once its day started after the marker of 6
  (`.move`), and saved that only when its background roll ran (`rollSoon` is best effort: a failed save or an app closed
  first leaves the stored file at 1 to 5). Rolled lineups are therefore **not** always persisted. Such a channel would read
  as 1 to 5, not 6, until the marker of 7, and its day would be laid out again mid-programme on the update. So the store reads
  the old file, read only (`LineupStore.legacyMoveMarker`), and the service applies that move to 6 to the lineup as it is
  loaded (`Lineup.movedToSix`, with `ChannelRules.atFormat6`, the move test at target 6): the channel reads as 6 on the day
  of the update, as the old build read it, and as 7 from the first boundary after the marker of 7. A channel the old build
  had already saved at 6 needs nothing.
- **Downgrade safety.** The copy kept before the first save that holds rules at 7 is `v<N>-rules7` (ADR-0034's `-rules6` is
  still a valid tag). The seq 0 fixes of the coming days of a moving channel are dropped as for 6.
- **A moved channel picks up** the walk, and, from 1 to 5, what ADR-0034 listed. A channel that failed the move test keeps
  its version and still airs.
- **No rollback**, as for 6: `writeVersion` never lowers a 7 file. The Roku and Vega OS ports must read 7 before their first
  release (ADR-0027's rule).

## Vectors

`docs/rules-format/vectors/key-order-v7.json` lists, for seven cases (one is saturated, one is not, one has a relaxed step where the group that aired longest ago is not the one whose gap ends first, weight 2 and 3, a pair
that does not straddle a copy boundary, a pool of one-run groups, an aligned and an unaligned pool), the pass geometry, every
group's key, jitter, turns `u` and effective gap, the cycle and every step of the fair walk (the numerators of the tabs).
`scripts/rules-format/curated_passes_vectors.py` computes it from the text of the format with exact fractions;
`KeyOrderV7VectorsTest` checks the Kotlin walk against it. The same script writes `lineup-v7.json` (the whole days of
`lineup-v6.json` laid out under the fair walk, and the `compare` vectors: cross products above 2^63 and 2^64, so a port
that compares in 64 bits fails them) and `repair-tail-v7.json` (the tails of `repair-tail-v6.json` as a file that says 7);
`LineupV7VectorsTest` and `RepairTailV7VectorsTest` check them. The v6 vectors are unchanged and `KeyOrderV6VectorsTest`
still passes against them.

## Consequences

- **Acceptance (measured on the JVM with synthetic pools, not on a TV).** The numbers below come from the libraries this
  repository generates (`CuratedFairAcceptanceTest`), not from the issue's own sim libraries or from a real server; they
  agree with the issue's direction and are not its table. On two generated libraries of 48 channels, three
  passes each: no channel-pass has a lone-series tail of 10% or more (format 6: 3 of 144 and 39 of 144); the two airings of a
  weight-2 film are at a median of 1.01 and 1.00 of half a pass apart (minimum 0.86; format 6: 0.51 and 0.21); every title airs
  `w` times a pass; fewer than one airing in a thousand starts under the gap outside saturated groups (format 6: 18 and 140
  in a thousand). On a one-series-and-films stand-in (142 runs in a pass of 383 hours, 86 weight-2 films) the largest share
  of a day taken by the series is 29%, against 100% under format 6. The criterion "no day above about 35% of the deep
  series" was checked only on this stand-in pool; it still has to be checked on a real guide before it is called met.
- A channel that moves changes its order for every day after the boundary of the marker: the next days are different. That is
  the intended fix.
- **Known limit.** A single series that is about half of the weighted pass or more still gives a long stretch. No walk order
  can spread it. Only a metadata or cap change can; that is a lineup follow-up, not this engine change. On the owner's
  library the issue measured two such channels at 19% and 23% of the pass under the fair walk (54% and 41% before) and, on the
  synthetic full library, one at 15% (50% before).
- A saturated group is no longer a "repeat gap" group: it airs with about a third of the pass between turns, so a
  deep series does not wait out a gap it can never keep. The gap violations the issue lists for a saturated series (280 of 399
  airings under 3 hours on the stand-in) are intended.
- The Kotlin walk holds two heaps for waiting groups. The format 6 walk pays for them too (the same code), at a cost of a
  second `O(log g)` per step.

- **The "no lone-series tail of 10% or more" result holds on this repository's generator.** The issue's own sim leaves a
  saturated single-series residual that the generated libraries do not have; the 10% figure is not a guarantee for every
  library.

## If a format 8 comes

Format 7 chose its walk with a policy member (`CuratedPolicy.PassesFair`) and its move marker with a file per format
(`.move`, `.move7`). A format 8 should not add a third member and a third file. The intended shape: `moveMarker(account,
format, now)` takes the format as a parameter (one marker file per format, named from it), and the scheduler carries a
**walk version** (a number the rules file's version maps to) in place of another `CuratedPolicy` member. This records the
shape only; nothing in format 7 changes for it.

## Alternatives rejected

- **V1 / V2r: the fraction of own runs alone, with the 3 hour gap kept for every group.** It stacks a deep series at the end
  of the pass anyway: a 100% day on the stand-in, because of cause 2.
- **V2h: the fraction of hours.** Two airings of a weight-2 film can land 0.1 to 0.3 hours apart.
- **V2f: a random start phase over the whole pass.** Barely better than format 6.
- **Editing the format 6 walk in place.** Format 6 is frozen: a change to what a file that says 6 means is a new format
  version.
- **Reusing ADR-0034's marker for the move to 7.** See above: a TV that installed the beta of 6 would move on the day of the
  update.
- **A metadata move** (dropping a tag so the series leaves the channel). It moves the problem to another channel.
