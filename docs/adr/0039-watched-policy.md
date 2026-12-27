# ADR-0039: A per-channel watched policy, kept as an account setting

- **Status:** Accepted, 2026-12-27. Where it lives is Phil's call (2026-12-26, "1. Account setting", [#1614](https://github.com/StationBreak/stationbreaktv/issues/1614)); the policies, timing and refresh below are reversible defaults
- **Date:** 2026-12-27
- **Issue:** [#95](https://github.com/StationBreak/stationbreaktv/issues/95)
- **Builds on:** [ADR-0002](0002-determinism-scope.md) (item 4: watch-state filtering is allowed), [ADR-0023](0023-lineup-curation.md) (a day on air is not built again)

## Context

A viewer may want a channel to skip what they have played, or to prefer what they have not. The rules format has no
field for it and holds nothing anyone watched (rules-format line 72). The server knows what a user played; the library
cache holds no played flag.

## Decision

- **Where it lives.** An account setting beside the lineup file, not in the rules: `<name>.watched` (the policy per
  channel) and `<name>.played` (the ids the server last listed as played). No rules `formatVersion` moves, and the Vega
  and Roku ports are not touched. Both files are deleted with the account. This replaces the rules-level `watchedPolicy` in BACKLOG S3.5.1.
- **Policies.** `Include` (the default; today's behaviour), `Skip` (a played title does not air) and `PreferUnwatched`
  (a played title airs only when the unplayed titles cannot fill the day).
- **When it applies.** From the next broadcast-day start after the viewer chose, as the filler choices do. A day already
  built stays as built (ADR-0023).
- **Where the list comes from.** `MediaServer.playedItemIds` (Jellyfin and Emby `IsPlayed` filter; Plex `viewCount>=1`),
  refreshed after a library sync and at app start, never in the day build. Plex is left out until its filter is checked
  on a real server (tracked on #95).
- **What the day build reads.** Only a channel whose policy is not `Include` reads the played list, and only such a
  channel's day inputs hold a digest of it, so a viewer who sets nothing sees no change and no rebuild.

## Consequences

- The lineup is the same across one account's devices once they have the same played list, and it changes as the user
  watches (ADR-0002). Two devices that refresh at different times may differ for a day.
- A played list that cannot be read leaves the last one: the policy never fails to a wrong skip.
- The settings screen says so: "The lineup stays the same across this account's devices, but changes as you watch."
