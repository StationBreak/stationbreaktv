# ADR-0036: A small dex reader for the no-Emby release check

- **Status:** Superseded 2026-12-20: Emby ships in release builds (#43), so the scan and `VerifyNoEmbyInDex` are removed. Kept for the record.
- **Date:** 2026-12-15
- **Decided by:** the team lead (a technical call inside the issue's scope)
- **Issue:** [#1344](https://github.com/StationBreak/stationbreaktv/issues/1344)

## Context

Emby must not ship until the owner enables it for a release (#43). The flag alone did not keep it out: the Hilt graph named the adapter's factory, so R8 kept
the whole adapter in the release dex (the scan's first run on the pull request into main found it). `:data:emby` is now a
`debugImplementation` and `benchmarkImplementation` of `:app` (the two builds that are never published), and the factory and its
binding live in `src/embyAdapters`, compiled by those two build types only; the graph in `src/main` asks for an
optional `EmbyAdapters`. The debug and benchmark dex still hold the adapter with the flag off (the Hilt binding keeps it); the
flag only decides whether the graph uses it. Nothing checked the result before the scan. #1344 asks for a build step that fails when an Emby class is defined in a shipping
variant's dex.

## Decision

`EmbyDexScan` (build-logic) reads the class_defs table of each `classes*.dex` in the release APK, about 70 lines.
AGP exposes no public dex reader, and the dex tools (`d8`, `dexdump`, dexlib2) are not on build-logic's classpath; adding
one to the build classpath for one name check costs more than the reader. The reader fails on a truncated or malformed
file, and the task also requires `MainActivity` among the classes read, so a scan that read nothing cannot pass.
It matches names, so it relies on the release build keeping them (`-dontobfuscate`, guarded by `R8ConfigRules`).

The APK task runs after `assemble` and `package` of each release variant, and a second task reads the `base/dex/classes*.dex`
entries of the `.aab` after `bundle` (#1642), so a bundle is checked as a bundle and needs no APK build. Neither is in `check`:
`check` would build both release variants (R8) in every pull request, about ten minutes more. Every pipeline that produces a
shipping artifact runs one of those tasks.

## Consequences

- Look at a library again if AGP ever exposes a dex reader (then delete `EmbyDexScan`).
- A new tool or package task that skips `assemble`, `bundle` and `package` would skip the scan.
