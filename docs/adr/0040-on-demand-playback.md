# ADR-0040: On Demand playback engine

Status: Accepted, 2026-12-30, with #1918 (Phil approved the work on #1918 and the epic #301)

## Context

Play now and On Demand (#301) start a library item outside the live schedule. The schedule never changes: other TVs
must still agree on what is on, and ADR-0017 makes the clock the one source of what airs. Live reports a safe
position (ADR-0018); On Demand is a normal player.

## Decisions

1. **One engine, `OnDemand` in `feature:live`.** It plays through the same `TunePort` as the channel, always from the
   beginning (start 0, never the live offset). It reads the schedule only to say at the end what the channel airs.
2. **Reporting is a normal player's:** start, check-ins every `ReportingConfig.progressEvery`, and a stop at the real
   position. The server stores the resume point and the played flag from the stop; the app does not count or call
   `markPlayed`. Live keeps ADR-0018.
3. **No flipping.** A flip, Previous or banner key does nothing; a `Tune` ends On Demand, saves the resume point and
   leaves the picture to the live tune that follows.
4. **The end is a state, not a tune.** `Ended(item, next)` carries what the channel airs now and next
   (`NextOnChannel`), for the end card (#1921). The viewer is not put into the channel.
5. **Gates.** Pro first (`ProEntitlement`), then an `OnDemandGate`. `AudienceGate` refuses while the effective audience
   (ADR-0033) is not Adult. A title's own rating and the household's hide list belong to the list that offers titles
   (#1920).
6. **Tracks** use the live `planSwitch`: in place when the player can, else one retune from where it is.

## Consequences

The host (the live view model) builds the engine beside the channel and keeps the two from playing at once; that
wiring comes with the entry points (#1919).
