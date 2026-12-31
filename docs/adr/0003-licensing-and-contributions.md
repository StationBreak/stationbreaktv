# ADR-0003: Licensing and contributions

- **Status:** Accepted
- **Date:** 2026-10-04
- **Decided by:** Phil Critchfield

## Context

The spec fixes GPL-3.0 for the whole project, with a free app and a one-time Pro unlock in the stores.
Planned platforms include Apple TV, possibly sharing the Kotlin scheduler via Kotlin Multiplatform
(Q-ARCH-1). The FSF's position is that Apple App Store terms conflict with the GPL; VLC was pulled from
the App Store in 2011 for this reason. Without a CLA, each contributor keeps their copyright, so any
permission needed later would require every contributor's consent. A permission that's in the
license *before* they contribute avoids that.

## Decision

1. **License: `GPL-3.0-or-later`.**
2. **Contributions: DCO** (`Signed-off-by` on every commit). There is no CLA.
3. **An app-store additional permission** (GPLv3 §7) is included **from the first commit**:
   [`docs/legal/app-store-exception.md`](../legal/app-store-exception.md). It applies to all recipients,
   including forks.
4. **File header:** `SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore`.
5. **Amazon Appstore:** submit with **no DRM**.

## Consequences

- Anyone, including forks, may ship StationBreak through app stores under the same terms. This is accepted.
- Downstream may remove the permission from their copy (§7). Such code can't be merged back without it.
- **Before the first outside contribution is accepted**, the exception text must be reviewed by a
  qualified party. This is a tracked task (S0.1.2).
- The owner can't relicense contributed code later without contributors' consent. This is accepted
  in favour of contributor trust.

## Update 2026-10-23: bundled third-party assets keep their own licence

The app now bundles three font families, unmodified: Archivo Black and Space Mono Bold from github.com/google/fonts, and
the four static Manrope weights from github.com/googlefonts/manrope at a pinned commit
(`6f81ebecdf65e4463b798cc07b16a4f8d5216917`; see `core/ui/FONTS.md`). All are under the SIL Open Font License 1.1
(OFL-1.1). They are aggregated with the app, not part of the GPL-3.0 work.

- **Decision (decided by the owner, 2026-10-23): third-party assets bundled in the app keep their own licence.** This
  covers these fonts and any later fonts, images or similar files. They are not covered by the project's GPL-3.0 licence
  or by the app-store additional permission. The OFL requires this: the fonts must stay under the OFL only, and each
  copy ships with its copyright notice and licence text.
- **Where things are.** The licence texts ship in the APK under `core/ui/src/main/assets/licenses/`
  (`OFL-ArchivoBlack.txt`, `OFL-SpaceMono.txt`, `OFL-Manrope.txt`, `OFL-Jost.txt`, `OFL-PlusJakartaSans.txt`). `core/ui/FONTS.md` records the source, the file hashes, the
  update steps, and the rule that fonts load only from the APK.
- **Consequence: a new bundled asset needs a hand check.** Licensee checks Maven dependencies only and does not see
  vendored assets. So a new bundled asset has its licence checked by hand at review (security review), and is recorded
  the same way: a provenance file next to it, and its licence text shipped in the APK.
- **Later.** If an in-app open-source licences screen is added, these assets appear on it.

## Update 2026-11-17: Ranchers, the brand face

The app bundles one more font, Ranchers (`core/ui/src/main/res/font/ranchers_regular.ttf`), the brand face for the name
"Station Break" in the guide's station bug. Its licence text is `core/ui/src/main/assets/licenses/OFL-Ranchers.txt`
(SIL OFL 1.1, Reserved Font Name "Ranchers").

- **The font is unmodified** and pinned to its own `github.com/google/fonts` commit
  (`90abd17b4f97671435798b6147b698aa9087612f`), not the commit of the other fonts.
- **The 2026-10-23 rule applies to it.** It keeps its own licence, outside the GPL-3.0 and the app-store additional
  permission, and ships with its copyright notice and licence text. `core/ui/FONTS.md` records the source and hashes.

## Update 2026-11-07: the channel logo pack is project art

The app bundles 97 fictional station logos (`core/ui/src/main/assets/channelmarks/`) made for this project by its
AI-assisted design partner under the owner's direction. They are not third-party art.

- **Decision (decided by the owner, 2026-11-07): the channel logo pack is the project's own art, under the project
  licence** (GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore). The 2026-10-23 rule for third-party assets does
  not apply to it.
- **Where things are.** Provenance (source commit, files taken, how to refresh) is in `core/ui/CHANNELMARKS.md`;
  the file hashes are in `core/ui/channelmarks.sha256`.

## Update 2026-11-08: the marks are generated and replace the pack

The 97 logos of the 2026-11-07 pack are replaced by 97 marks generated from `scripts/channelmarks/brands.json` by
`scripts/channelmarks/brands.py` (the identity system is `docs/design/channel-identity.md`). They are project art under
the same owner decision and licence as the pack was.

- **Typefaces.** The text in a mark is drawn from SIL OFL 1.1 and Apache 2.0 typefaces and converted to outlines, so
  no font software ships in the APK or in the repository's app modules. The fonts and their licence texts are only in
  `scripts/channelmarks/fonts/`.
- **Where things are.** The pipeline and how to refresh it are in `core/ui/CHANNELMARKS.md`; the file hashes are in
  `core/ui/channelmarks.sha256`.

## Update 2026-11-10: Media3 UI ships for the captions (Apache-2.0)

The live screen now draws the player's caption cues with `androidx.media3:media3-ui` (`SubtitleView`), added to
`feature:live` at the Media3 version the player already uses (`gradle/libs.versions.toml`, `media3`).

- **Licence.** Media3, `media3-ui` included, is Apache-2.0, which is on Licensee's allowlist (`LicenseePlugin`). It is a
  Maven dependency, so Licensee checks it with the rest of `app`'s runtime classpath; no asset is vendored and nothing
  is added to `core/ui/src/main/assets/licenses/`. Apache-2.0 asks for its licence text and any NOTICE with a
  redistributed copy: the README's "Third-party software" section names Media3 and its licence.
- **Verification.** The new artifacts (`media3-ui` and what it brings in) are in `gradle/verification-metadata.xml`,
  each checksum compared with the one its publisher lists (CONTRIBUTING, "Dependency verification").
- **Later.** If an in-app open-source licences screen is added, Media3 appears on it with the other dependencies.

## Update 2026-11-19: Archivo Black is dropped

The station screens' sign-off now uses Ranchers, so Archivo Black had no use left in the app. The font file, its
`OFL-ArchivoBlack.txt` and its hash in `core/ui/fonts.sha256` are removed. The 2026-10-23 rule above still holds for the
fonts that remain; `core/ui/FONTS.md` lists them.

## Update 2026-11-20: the channel marks are redrawn

The 97 generated typographic marks of the 2026-11-08 update are replaced by 97 new marks, each a flat picture plus the
channel's name. They were designed in the StationBreak brand session under the owner's direction, with AI assistance,
and are drawn as code in `scripts/channelmarks/v2/`. `brands.py`, `brands.json` and their output are removed. The marks
are project art under the same owner decision and licence as before (GPL-3.0-or-later WITH
AdditionRef-StationBreak-AppStore).

- **Typefaces.** The lettering is still outlined type, so no font software ships in the APK. Six faces were added for
  the generator, each cleared by the owner and kept with its licence text in `scripts/channelmarks/v2/fonts/`: Corben,
  Limelight, Rye, Shrikhand and Stardos Stencil (SIL OFL 1.1) and Yellowtail (Apache 2.0). The shared faces stay in
  `scripts/channelmarks/fonts/` (SIL OFL 1.1 or Apache 2.0, licences beside them); the two Barlow Condensed weights no
  mark uses are removed.
- **Where things are.** The pipeline, provenance and how to refresh it are in `core/ui/CHANNELMARKS.md`; the rules the
  marks follow are in `docs/design/channel-identity.md`; the file hashes are in `core/ui/channelmarks.sha256`.

## Update 2026-11-21: the channel overhaul adds one typeface

The channel overhaul (retitled and new channels, #1002 and #1004) adds marks to `scripts/channelmarks/v2/` and one more
typeface for them: Rammetto One (SIL OFL 1.1), used by the Wild Hours mark and kept with its licence text in
`scripts/channelmarks/v2/fonts/`. As before the lettering is outlined, so no font software ships in the APK. The
generator now draws 113 marks, and the 452 files in the app cover every catalog key.

## Update 2026-12-25: the body font is now Roboto

Manrope is replaced by static Roboto cuts from github.com/googlefonts/roboto-2, under the Apache License 2.0
(`Apache-Roboto.txt`). Archivo Black (OFL-1.1) is the headline face. The 2026-10-23 decision covers them: they keep
their own licences and are aggregated with the app. `core/ui/FONTS.md` records each source and hash.
