# Volume levelling coverage (spike #1318)

Diagnostic only. This file records what "Even out volume" (the `LevellingAudioProcessor`, #498) covers and what it
misses. The Firestick was measured on 2026-12-12; the Insignia is still unmeasured.

## What the logging now says

Per item, under the existing `SBLIVE` gate (names and numbers only):

- `levelling configure ... reason=<r>`: from the processor, for PCM that reached it. `r` is `active`, `off` or
  `encoding:<n>`.
- `levelling coverage encoding=<n> channels=<c> reason=passthrough:<codec>`: from the player, when the audio track is
  opened with encoded audio (the processor chain is skipped, so it logs nothing itself).
- `levelling path=bypass|levelling ... gainDb=...`: existing lines, unchanged.

## How to run it

See [scripts/playback-matrix/README.md](../../scripts/playback-matrix/README.md) (throwaway server, benchmark APK,
`PlaybackTestActivity`). The fixtures for stereo and 5.1 clips at one source loudness are made by
`scripts/playback-matrix/levelling-media.sh`.

## Firestick (AFTKRT, API 30)

Measured 2026-12-12 against the throwaway server (`temp-server.sh`), benchmark build of `b9a2182d` (APK sha256
`136c34d4e69ba38e4bd9eca5536be66bb69e2881d95dca9a7a294332741dae47`). 42 plays, all passed. Six clips
measure -20.7 LUFS at the source; `downmix-loud-5.1` (AC-3) measures -4.4 LUFS.

| Audio | Path | Active or bypassed (reason) | gainDb | Output | By ear |
|---|---|---|---|---|---|
| AAC stereo | direct play | active | -3.31 | PCM 2ch | not measured |
| AAC stereo | transcode | active | -3.31 | PCM 2ch | not measured |
| AAC 5.1 | direct play | active (6ch in) | -3.29 | PCM 2ch (platform downmix) | not measured |
| AAC 5.1 | transcode | active (6ch in) | -3.29 | PCM 2ch (platform downmix) | not measured |
| AC-3 5.1 | direct play | bypassed: `passthrough:ac3` | none | HDMI bitstream, AC-3 | not measured |
| AC-3 5.1 | transcode | active (6ch in) | -3.30 | PCM 2ch (platform downmix) | not measured |
| E-AC-3 5.1 | direct play | bypassed: `passthrough:eac3` | none | HDMI bitstream, E-AC-3 | not measured |
| E-AC-3 5.1 | transcode | active (6ch in) | -3.30 | PCM 2ch (platform downmix) | not measured |
| DTS 5.1 | direct play | bypassed: `passthrough:vnd.dts` | none | HDMI bitstream, DTS | not measured |
| DTS 5.1 | transcode | active (6ch in) | -3.30 | PCM 2ch (platform downmix) | not measured |
| FLAC stereo | direct play | active | -3.32 | PCM 2ch | not measured |
| FLAC stereo | transcode | active | -3.31 | PCM 2ch | not measured |
| Loud 5.1 (L, C, Ls) | direct play | bypassed: `passthrough:ac3` | none | HDMI bitstream, AC-3 | not measured |
| Loud 5.1 (L, C, Ls) | transcode | active (6ch in) | -12.0 (the `MAX_CUT_DB` limit) | PCM 2ch (platform downmix) | not measured |

How it was read:

- `PlaybackTestActivity` plays each item for 15 s, and the gain is logged at a start or flush. Each clip was played
  three times in a row, which gave readings at about 15, 30 and 45 s. All three were equal, so the gain had settled by
  15 s. There is no reading at exactly 20 s.
- The app cannot force a transcode, so the throwaway server treated the LAN as remote with a 100 kbps cap. Every
  transcode delivered PCM.
- The 5.1 vs stereo level after the downmix was not captured: the downmix happens after the processor, in the
  platform mixer, and nothing on the device measures it. The by-ear column needs the owner's listening pass.

## Insignia (AFTJMST12, API 25)

Every cell is unmeasured: the device was off limits during this run. The by-ear column is also unmeasured (needs a listening pass by the owner).

| Audio | Path | Active or bypassed (reason) | gainDb after 20 s | 5.1 vs stereo level | By ear |
|---|---|---|---|---|---|
| AAC stereo | direct play | | | | |
| AAC stereo | transcode | | | | |
| AAC 5.1 | direct play | | | | |
| AAC 5.1 | transcode | | | | |
| AC-3 5.1 | direct play | | | | |
| AC-3 5.1 | transcode | | | | |
| E-AC-3 5.1 | direct play | | | | |
| E-AC-3 5.1 | transcode | | | | |
| DTS 5.1 | direct play | | | | |
| DTS 5.1 | transcode | | | | |
| FLAC stereo | direct play | | | | |
| FLAC stereo | transcode | | | | |

## Recommendation

On the Firestick, every direct-play AC-3, E-AC-3 and DTS track went out as an HDMI bitstream and was not levelled:
4 of the 7 direct-play clips (57 %). Every clip at -20.7 LUFS that reached the processor (the 6 transcodes and the 3
direct-play AAC and FLAC clips) settled within 0.03 dB of the others. The loud clip hit the 12 dB cut limit, so by arithmetic
it sits about 7.6 dB above target when levelled (not measured at the output). Every decoded 5.1 track was levelled before the platform's downmix to stereo, which
nothing measures. These are clip shares, not library shares: in a real library the share bypassed is the share of
items whose chosen audio is Dolby or DTS and that direct-play, and this run does not measure it. Proposal: document
both limits on the volume-levelling guide page now. File one follow-up only if the owner's listening pass shows that
passthrough items or the loud 5.1 downmix are noticeably out of line: an option to decode Dolby and DTS to PCM while
levelling is on. A downmix stage is not proposed on this evidence.
