# Volume levelling coverage (spike #1318)

Diagnostic only. This file records what "Even out volume" (the `LevellingAudioProcessor`, #498) covers and what it
misses. No device run has been made yet, so every cell below is unmeasured.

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
`scripts/playback-matrix/levelling-media.sh`; no device has played them yet.

## Firestick (AFTKRT, API 30)

Every cell is unmeasured: device runs need owner approval and run in a separate device-test session. The by-ear column is also unmeasured (needs a listening pass by the owner).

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

## Insignia (AFTJMST12, API 25)

Every cell is unmeasured: device runs need owner approval and run in a separate device-test session. The by-ear column is also unmeasured (needs a listening pass by the owner).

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

## Recommendation (PROVISIONAL, unmeasured)

This comes from reading the code, not from any measurement. The observed share of items that bypass levelling is
**not yet measured**. By the code: passthrough audio (AC-3, E-AC-3, DTS, TrueHD) is never levelled, and both devices
advertise passthrough for AC-3 and E-AC-3 in `docs/compatibility/playback-matrix.md`, so any item whose track is sent as a bitstream is
unlevelled; and because both report `channels=10`, the server does not downmix 5.1, so decoded 5.1 is measured and
limited before the platform's downmix to stereo, which nothing measures. Until the device matrix shows how common these
are, leave behaviour as is; the likely next step if they matter is to document the limits in the volume-levelling guide
page, and only then to propose a Dolby/DTS decode option or a downmix stage as a separate issue.
