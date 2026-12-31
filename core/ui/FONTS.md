# Bundled fonts

Provenance for the fonts in `core:ui`. The checked-in hashes are in `fonts.sha256` (sha256sum format, paths
relative to `core/ui`); `FontManifestTest` fails if a bundled file stops matching, and also if a font or licence
file anywhere in the repo is missing from the manifest. Fonts are found by extension (`.ttf`, `.otf`, `.ttc`, `.woff`,
`.woff2`) anywhere under a module's `src/`; licence files are only checked under `assets/**/licenses/`. Dot-folders,
`build/` and nested checkouts are skipped.

## Space Mono

- Upstream repository: `github.com/google/fonts`, pinned commit `e7db6ca603fd4862010383ff17ffd6cc4ffac1c0`.
- Licence (all bundled fonts): SIL Open Font License 1.1. The texts ship in `src/main/assets/licenses/`.

| Bundled file | Upstream path |
|---|---|
| `src/main/res/font/space_mono_regular.ttf` | `ofl/spacemono/SpaceMono-Regular.ttf` |
| `src/main/res/font/space_mono_bold.ttf` | `ofl/spacemono/SpaceMono-Bold.ttf` |
| `src/main/assets/licenses/OFL-SpaceMono.txt` | `ofl/spacemono/OFL.txt` |

## Roboto

Roboto is the body face. Upstream repository: `github.com/googlefonts/roboto-2`, tag `v2.138`, static hinted TTFs,
unmodified, fetched from `raw.githubusercontent.com` at that tag only. Apache License 2.0.

Each file's name table reads "Copyright 2015 Google Inc. All Rights Reserved." and "Roboto is a trademark of Google."
The licence text beside them is upstream's stock `LICENSE`. No SemiBold cut ships, so a SemiBold request draws Bold.

| Bundled file | Upstream path (googlefonts/roboto-2 at v2.138) |
|---|---|
| `src/main/res/font/roboto_regular.ttf` | `src/hinted/Roboto-Regular.ttf` |
| `src/main/res/font/roboto_medium.ttf` | `src/hinted/Roboto-Medium.ttf` |
| `src/main/res/font/roboto_bold.ttf` | `src/hinted/Roboto-Bold.ttf` |
| `src/main/assets/licenses/Apache-Roboto.txt` | `LICENSE` |

## Archivo Black

Archivo Black is the headline face, from google/fonts at commit
`e7db6ca603fd4862010383ff17ffd6cc4ffac1c0`, unmodified. SIL OFL 1.1.

| Bundled file | Upstream path |
|---|---|
| `src/main/res/font/archivo_black_regular.ttf` | `ofl/archivoblack/ArchivoBlack-Regular.ttf` |
| `src/main/assets/licenses/OFL-ArchivoBlack.txt` | `ofl/archivoblack/OFL.txt` (stored with LF line endings) |

## Ranchers

Ranchers is the brand face (DESIGN.md, Marks), used for the "Station Break" bug in the guide's details panel. Upstream
repository: `github.com/google/fonts`, pinned commit `90abd17b4f97671435798b6147b698aa9087612f` (not the commit pinned
above for the other fonts). Unmodified. Copyright 2012 Pablo Impallari and Brenda Gallo, Reserved Font Name "Ranchers",
SIL Open Font License 1.1.

| Bundled file | Upstream path (google/fonts at the commit above) |
|---|---|
| `src/main/res/font/ranchers_regular.ttf` | `ofl/ranchers/Ranchers-Regular.ttf` |
| `src/main/assets/licenses/OFL-Ranchers.txt` | `ofl/ranchers/OFL.txt` |

The font file is byte-identical to upstream (sha256 `19568aba8965664d1bc6f5a48c24d269c97501eed87af26b912f42b6e6f22adc`).
`OFL-Ranchers.txt` is CRLF upstream (sha256 `0fc8e6675568c02aac6b41dd3cccaf2264fc5969601effe68e09b26635879b2c`) and is
stored with LF line endings by `.gitattributes` (sha256 `53612c24b8b4652a2a71191e89a0e32e85b8c062ad9acb80cc46a6fd4f55a9c9`,
the value in `fonts.sha256`). The text is otherwise byte-identical to upstream.

## Rule

Fonts load only from the APK. Never from the server, the network or user content.

## Updating

1. Pick a new `google/fonts` commit and fetch the Space Mono files above from
   `raw.githubusercontent.com` at that commit only.
2. Fetch the Archivo Black files from the same commit and check the licence text there. Roboto is pinned by its own tag (see its section).
3. Compare the hashes with the old ones and review what changed; replace the OFL texts too.
4. Update `fonts.sha256` and the commits above in this file, and record the commits and hashes in the commit message.
5. Ranchers is pinned to its own `google/fonts` commit (see its section above) and does not move with the pin used
   for Space Mono: bump it on its own, only when the brand face itself changes. Fetch
   `ofl/ranchers/Ranchers-Regular.ttf` and `ofl/ranchers/OFL.txt` from `raw.githubusercontent.com` at that commit only.
   The OFL text is CRLF upstream and stored as LF, so re-hash the stored file (as for the other OFL texts) and record both
   hashes in its section.

## Jost and Plus Jakarta Sans ("The set", PR 1 of the redesign)

Both ship as **static** 400, 500, 600, 700 and 800 files, because Compose font variations need API 26 and minSdk is 25.
Upstream publishes them only as variable fonts, so each file is an instance cut from upstream's variable font with
fontTools (`fonttools varLib.instancer <variable.ttf> wght=<weight> --update-name-table`), nothing else changed.
Upstream: `github.com/google/fonts` at commit `e7db6ca603fd4862010383ff17ffd6cc4ffac1c0`, SIL OFL 1.1 (Jost: copyright
2020 The Jost Project Authors; Plus Jakarta Sans: copyright 2020 The Plus Jakarta Sans Project Authors).

| Bundled files | Cut from |
|---|---|
| `src/main/res/font/jost_{400,500,600,700,800}.ttf` | `ofl/jost/Jost[wght].ttf` |
| `src/main/res/font/plus_jakarta_sans_{400,500,600,700,800}.ttf` | `ofl/plusjakartasans/PlusJakartaSans[wght].ttf` |
| `src/main/assets/licenses/OFL-Jost.txt` | `ofl/jost/OFL.txt` |
| `src/main/assets/licenses/OFL-PlusJakartaSans.txt` | `ofl/plusjakartasans/OFL.txt` |

All ten files carry the OpenType `tnum` feature (checked in the GSUB table of each static file), so no Space Mono
fallback is needed for clocks and numbers: set `fontFeatureSettings = SetType.TABULAR`.

Ranchers coverage: every character in the shipped strings (the only locale is English) is in `ranchers_regular.ttf`
except the arrows `→`, `▸` and `◂`, which Ranchers headlines must not use.
