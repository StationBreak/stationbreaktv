# ADR-0038: A studio exclusion fails closed, rules format 9

- **Status:** Accepted, 2026-12-26
- **Date:** 2026-12-26
- **Decided by:** the owner (Phil, 2026-12-25, "yes" on whether to extend the fail-closed rule to studios), built as
  [PR 1832](https://github.com/StationBreak/stationbreaktv/pull/1832)
- **Issue:** [#781](https://github.com/StationBreak/stationbreaktv/issues/781)
- **Builds on:** [ADR-0022](0022-rules-format-v2.md) (formats grow by version), [ADR-0026](0026-studio-fold-2.md) (studio
  matching), [ADR-0027](0027-v5-release-rule.md) (a behaviour version)
- **Informs:** [docs/rules-format.md](../rules-format.md) (Items and the pool, rule 3; Version 9)

## Context

An exclusion is a promise of what will not air. Rule 3 already makes a `genre` or `tag` exclusion remove an episode whose
series ID is set but whose series is not in the library snapshot, whatever the episode's own names are: the series'
names cannot be seen, so the exclusion cannot be shown to hold. A `studio` exclusion did not: it matched such an episode
by the episode's own studios only. A series the snapshot lacks could therefore air under an exclusion of its studio.
#781 asked for the same rule for studios.

## Decision

**Format 9 is a behaviour version, like 5, 6, 7 and 8.** It adds no field. In a file that says 9, a `studio` exclusion also
matches an episode whose series ID is set and whose series is not in the snapshot, whatever the episode's own studios
are. A file that says 1 to 8 is read as before, so no existing lineup changes.

**Writing.** `ChannelRules.requiredVersion` never reports 9. `writeVersion` writes 9 for new rules that have a `studio`
exclusion and never lowers a file that already says 9; a file that says 1 to 8 keeps its version when it is written
back, so it keeps its behaviour. The engine reads the version through `ChannelRules.studioExclusionFailsClosed`
(`StudioExclusionFailsClosed.FORMAT_VERSION`), which `PoolEvaluator` hands to `SourceMatcher` as
`missingSeriesMatchesStudios`.

**Starters.** A starter with a studio exclusion (`sunday-funnies`) now resolves at 9, so its resolved rules, the
synthetic fixture and the nine catalog goldens in `SelectionRepairEqualityTest` moved. The catalog version is not
bumped: an existing lineup is unchanged until a starter is resolved again.

## Consequences

- A build that reads up to 8 rejects a file that says 9 as "update required" (Verify your client, item 9). The vector
  `studio-exclusion-v9.json` and `channel-rules.v9.schema.json` belong to this version.
- The Vega and Roku ports need the vector and the reader change in their own repositories.
- The naive reference of the pool property test matches `studio` sources and exclusions, with the version 9 rule, for
  plain ASCII names (where studio folds 1 and 2 agree); the property test also checks that version 9 changes the pool in
  some cases. The folds' other rules are pinned by their own vectors, and the rule itself by `StudioExclusionTest`.
