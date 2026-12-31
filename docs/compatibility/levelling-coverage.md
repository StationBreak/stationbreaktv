# Volume levelling coverage (spike #1318)

Diagnostic only. This file records what "Even out volume" (the `LevellingAudioProcessor`, #498) covers and what it
misses. The Firestick was measured on 2026-12-12 and the Insignia on 2026-12-31.

## What the logging now says

Per item, under the existing `SBLIVE` gate (names and numbers only):

- `levelling configure ... reason=<r>`: from the processor, for PCM that reached it. `r` is `active`, `off`,
  `encoding:<n>` or `unconfigured` (no channel count or sample rate).
- `levelling coverage encoding=<n> channels=<c> reason=passthrough:<codec>` (`offload:<codec>` when the track is offloaded to the audio DSP): from the player, when the audio track is
  opened with encoded audio (the processor chain is skipped, so it logs nothing itself).
- `levelling path=bypass|levelling ... gainDb=...`: existing lines, unchanged.

## How to run it

See [scripts/playback-matrix/README.md](../../scripts/playback-matrix/README.md) (throwaway server, benchmark APK,
`PlaybackTestActivity`). The fixtures for stereo and 5.1 clips at one source loudness are made by
`scripts/playback-matrix/levelling-media.sh`.

## Firestick (AFTKRT, API 30)

By ear: not measured on any row (needs the owner's listening pass).

Measured 2026-12-12 against the throwaway server (`temp-server.sh`), benchmark build of `b9a2182d` (APK sha256
`136c34d4e69ba38e4bd9eca5536be66bb69e2881d95dca9a7a294332741dae47`). 42 plays, all passed. Six clips
measure -20.7 LUFS at the source; `downmix-loud-5.1` (AC-3) measures -4.4 LUFS.

| Audio | Path | Active or bypassed (reason) | gainDb | Output |
|---|---|---|---|---|
| AAC stereo | direct play | active | -3.31 | PCM 2ch |
| AAC stereo | transcode | active | -3.31 | PCM 2ch |
| AAC 5.1 | direct play | active (6ch in) | -3.29 | PCM 2ch (platform downmix) |
| AAC 5.1 | transcode | active (6ch in) | -3.29 | PCM 2ch (platform downmix) |
| AC-3 5.1 | direct play | bypassed: `passthrough:ac3` | none | HDMI bitstream, AC-3 |
| AC-3 5.1 | transcode | active (6ch in) | -3.30 | PCM 2ch (platform downmix) |
| E-AC-3 5.1 | direct play | bypassed: `passthrough:eac3` | none | HDMI bitstream, E-AC-3 |
| E-AC-3 5.1 | transcode | active (6ch in) | -3.30 | PCM 2ch (platform downmix) |
| DTS 5.1 | direct play | bypassed: `passthrough:vnd.dts` | none | HDMI bitstream, DTS |
| DTS 5.1 | transcode | active (6ch in) | -3.30 | PCM 2ch (platform downmix) |
| FLAC stereo | direct play | active | -3.32 | PCM 2ch |
| FLAC stereo | transcode | active | -3.31 | PCM 2ch |
| Loud 5.1 (L, C, Ls) | direct play | bypassed: `passthrough:ac3` | none | HDMI bitstream, AC-3 |
| Loud 5.1 (L, C, Ls) | transcode | active (6ch in) | -12.0 (the `MAX_CUT_DB` limit) | PCM 2ch (platform downmix) |

How it was read:

- `PlaybackTestActivity` plays each item for 15 s, and the gain is logged at a start or flush. Each clip was played
  three times in a row, which gave readings at about 15, 30 and 45 s. All three were equal, so the gain had settled by
  15 s. There is no reading at exactly 20 s.
- The app cannot force a transcode, so the throwaway server treated the LAN as remote with a 100 kbps cap. Every
  transcode delivered PCM.
- The 5.1 vs stereo level after the downmix was not captured: the downmix happens after the processor, in the
  platform mixer, and nothing on the device measures it. The by-ear column needs the owner's listening pass.

## Insignia (AFTJMST12, API 25)

By ear: not measured on any row (needs the owner's listening pass).

Measured 2026-12-31 against the throwaway server (`temp-server.sh`) with the `levelling-media.sh` clips, matrix build
(`tv.stationbreak.app.matrix`) of `a856cdbb` (APK sha256
`d492f1582979bae2e8540990f2866b66c0ebda33b333ea4987849476efe08b23`). The sink reported `passthrough=ac3+eac3`,
`channels=10`. 42 plays, no errors, no stalls, audio OK on all. The forced-transcode pass reports `pass=false` only
because the clips expect direct play.

| Audio | Path | Active or bypassed (reason) | gainDb | Output |
|---|---|---|---|---|
| AAC stereo | direct play | active | -3.31 | PCM 2ch |
| AAC stereo | transcode | active | -3.31 | not captured |
| AAC 5.1 | direct play | active (6ch in) | -3.29 | not captured |
| AAC 5.1 | transcode | active (6ch in) | -3.29 | not captured |
| AC-3 5.1 | direct play | bypassed: `passthrough:ac3` | none | HDMI bitstream, AC-3 |
| AC-3 5.1 | transcode | active (6ch in) | -3.30 | not captured |
| E-AC-3 5.1 | direct play | bypassed: `passthrough:eac3` | none | HDMI bitstream, E-AC-3 |
| E-AC-3 5.1 | transcode | active (6ch in) | -3.30 | not captured |
| DTS 5.1 | direct stream (audio converted to AAC 6ch by the server) | active (6ch in) | -3.30 | not captured |
| DTS 5.1 | transcode | active (6ch in) | -3.30 | not captured |
| FLAC stereo | direct stream (delivered as AAC 2ch) | active | -3.31 | not captured |
| FLAC stereo | transcode | active | -3.31 | not captured |
| Loud 5.1 (L, C, Ls) | direct play | bypassed: `passthrough:ac3` | none | HDMI bitstream, AC-3 |
| Loud 5.1 (L, C, Ls) | transcode | active (6ch in) | -12.0 (the `MAX_CUT_DB` limit) | not captured |

How it was read:

- Each clip was played three times in a row, 15 s each, and the gain was taken once settled. There is no reading at
  exactly 20 s.
- The transcode was forced as on the Firestick (LAN treated as remote, 100 kbps cap).
- What the Android mixer or HDMI output after decoding was not captured, nor was the 5.1 vs stereo level after a
  downmix.

## Recommendation

On both devices, every track that went out as an HDMI bitstream was not levelled. In the first pass (no cap) that was
4 of the 7 clips (57 %) on the Firestick (AC-3, E-AC-3, DTS, loud AC-3) and 3 of the 7 (43 %) on the Insignia, which
takes no DTS bitstream. Every clip at -20.7 LUFS that reached the processor settled within 0.03 dB of the others on
its device. The loud clip hit the 12 dB cut limit, so by arithmetic it sits about 7.6 dB above target when levelled
(not measured at the output). Decoded 5.1 tracks were levelled with 6 channels in; the level after any downmix to
stereo is not measured. These are clip shares, not library shares: in a real library the share bypassed is the share of
items whose chosen audio goes out as a bitstream and that direct-play, and these runs do not measure it. Proposal: document
both limits on the volume-levelling guide page now. File one follow-up only if the owner's listening pass shows that
passthrough items or the loud 5.1 downmix are noticeably out of line: an option to decode Dolby and DTS to PCM while
levelling is on. A downmix stage is not proposed on this evidence.
