# ADR-0041: What the On Demand list offers

Status: accepted (default chosen by the build thread, open to change; the rule lives in `OnDemandTitles` only)

## Context

#1920's browse lists titles by channel, with Continue watching and Recently added. ADR-0040 leaves "which titles" to
that list.

## Decision

1. **A channel's On Demand titles are the titles of its current broadcast day's pool**, home shows and guests alike: a
   show (all its episodes) or a film, as `HoldingsTally` counts them. Read from the built day, so nothing is scheduled
   twice.
2. **Recently added** is every title of every listed channel, newest `createdAtMs` first (a show by its newest episode).
3. **Filters.** The household hide list applies through `LibraryRepository.visibleItems`; the channel's own ceiling
   already windowed the pool; the effective audience is `AudienceGate` (ADR-0040). A channel left with no titles is not
   listed.
4. **Art, runtime, rating and watch position** are read from the server per visible card, not stored (#1920 parts B/C).

## Consequences

`OnDemandCatalog` is the port the screens use; `BuiltInOnDemandCatalog` reads the lineup's days. A new rule for the
list changes `OnDemandTitles` and this note.
