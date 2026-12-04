# ADR-0002: Determinism scope — same account, same lineup

- **Status:** Accepted (hash-keyed ordering approved by Granny (Architecture) with conditions, now incorporated)
- **Date:** 2026-10-04
- **Decided by:** Phil Critchfield

## Context

The spec says a schedule derived from (rules + library snapshot + seed + time) is the same on every device.
Jellyfin enforces per-user library access, parental rating limits, and blocked tags **on the server**, so
different accounts see different libraries. A kids account can't see *M\*A\*S\*H*, so it can't schedule it.
"The same everywhere, regardless of user" isn't achievable without an admin-level view, which ADR-0001 rules out.
It also isn't desirable: the kids' Boomerang shouldn't air MASH.

## Decision

1. **Scope: the same account on the same server gets the same lineup on any device, anywhere.**
   Two accounts with identical visibility within a channel's scope also get identical lineups.
   Accounts with different visibility get different lineups. That's by design.
   *Amended 2026-11-08 by [ADR-0025](0025-repairing-today.md): the scope is the same account, the same selection and the
   same recorded inputs. Each TV keeps its own library selection, and a repair of the rest of today (after a change of
   the selection, a Sync now or a background pass that changed the library) is a recorded input of that day, kept in
   that TV's own lineup file like the selection it follows. Two TVs on one account can differ for the rest of that day
   and agree again at the next boundary, when their selection and library state match. One TV still gives the same
   answer to every lookup of a day.*
2. **Channel rules set the content limits.** Rules may declare a rating ceiling (e.g. `maxRating: "PG-13"`)
   and library/tag scopes. Account limits (Jellyfin parental controls) can only narrow this further.
   They are never bypassed.
   *Amended 2026-10-28 by [ADR-0019](0019-kid-hold.md): app-version limits may also narrow what the rules allow,
   and never widen it. A starter channel's lineup, kid or grown-up, is a function of rules, snapshot, seed, time and
   app version (see also [ADR-0020](0020-grown-up-hold.md)).*
3. **Hash-keyed ordering** (replaces plain Fisher–Yates for `SHUFFLE` and series selection in
   `RANDOM_IN_ORDER`, keyed on series ID): sort items by `key = splitmix64(seed_n + fnv1a64(canonicalId))`,
   compared **unsigned**, with ties broken by canonical ID bytes. Canonical ID = 32 lowercase hex chars, no
   hyphens. Arithmetic wraps mod 2^64. Removing an item (hidden from a kids account, deleted, filtered) just
   drops it from the order, and every other item keeps its relative position. Later start times shift by
   that item's runtime, so the result is a recognisably similar *order*, not similar times. Adding items
   disturbs the order minimally. Exact primitives are in BACKLOG S1.1.3 and `docs/rules-format.md`.
4. **Watch-state filtering** (`skip watched`, F3.5) is allowed. The lineup stays the same across one
   account's devices but changes as the user watches.
5. **There's no blackout/substitution model.** Content a user can't see is never scheduled for them.

## Consequences

- The "two devices agree" check is **removed from the Phase 1 gate**. It becomes a non-blocking observation
  during the Phase 2 dogfood, with two devices on the **same account**. Golden vectors in CI still prove
  same-input → same-output.
- The rules format (F0.7) gains a `maxRating` field and a documented rating-order table (US TV + MPAA in v1). Unrated or unsupported ratings fail closed under a ceiling (Q-RULES-1, 2026-10-06).
- Custom channels must travel with the account for "same lineup at Grandma's" to hold → Q-SYNC-1.

## Addendum (2026-10-06): future time-based layers

The SPEC Icebox describes house-wide station breaks and an eligibility layer (holiday windows, late-night
dayparts, parental lockouts). **Decision (owner): don't design for them now**, but keep the v1 design from
ruling them out. An architecture review (Granny) found nothing that precludes them, and three acceptance
criteria now keep the door open:
- every schedule input is a versioned, account-scoped document covered by golden vectors (S1.1.1);
- a `ScheduleBlock` maps wall-clock time to a media position, and one item may span several blocks (S1.1.4);
- a client refuses to schedule a `formatVersion` newer than it supports (S0.7.1).

Notes for whoever picks these up:
- House-wide breaks are a **house-level input** above every channel, not a channel-rules change.
- Holiday windows fit as an epoch-level filter applied before the engine. Intra-epoch dayparts need
  time-windowed pools, and "midnight" drifts by an hour across DST because epochs use a fixed offset.
- Parental lockouts should defer to Jellyfin's per-user `accessSchedules`, `maxParentalRating`,
  `allowedTags`, and `blockUnratedItems` (enforced server-side) rather than being rebuilt in the app.

## Note (2026-11-13): rules format 5 stays stateless

Rules format 5 (the spread day end) adds no stored state. A day is still a function of rules, snapshot, seed, time and
app version. See `docs/superpowers/specs/2026-11-13-spread-day-end-design.md` and
[ADR-0027](0027-v5-release-rule.md).

## Note (2026-12-04): a format move is a recorded per-TV input

Rules format 6 (ADR-0034) moves a custom channel at a marker, the instant of that TV's first start of the release that
writes 6, kept outside the lineup file. Two TVs on one account can therefore lay out a custom channel under different
formats for more than a day. Starters move through the catalog, which every TV on the account reads alike.

## Addendum (2026-11-23): product names ([#1101](https://github.com/StationBreak/stationbreaktv/issues/1101))

This record keeps the names of its date. Since [#1100](https://github.com/StationBreak/stationbreaktv/issues/1100) the
channels once called kids channels are the **Tots** channels (1 to 33), the 1 to 99 setting is **Family Mode** (it was
Kids Mode), and the 34 to 66 band is **Kids**. The kid hold keeps its name (`kid-hold-*`), as do `kidsOnly` and stored
values. See the [glossary](../guide/glossary.md).
