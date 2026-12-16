# Playback matrix

What the StationBreak player did with a spread of files on real devices: which route the server chose (direct play,
direct stream or transcode), whether playback started where it was asked to, and whether the sound and subtitles came
through. Each section is one set of files on one device; each row is one file. The synthetic section plays generated
test clips made for this purpose; the real section plays a few files from the owner's own library, named here only by
their format.

How to read it: Expected is the route the player's own device model predicts and the server's first answer should
match; Route is the route that finally played. They differ when Fallback is not "no". Fallback "seek-miss" means a
direct play or direct stream landed away from the requested start and was replaced once by a transcode, which is by
design (ADR-0016) and passes; in the synthetic section it passes only for the one clip expected to do so, an MKV
without a Cues index. Fallback "load-failed" means the first attempt did not load or play (the Error column says why)
and always fails the row. A difference between Expected and Route with Fallback "no" is a finding.

Start (synthetic section only) is where playback was asked to begin. Position error is how far the first frame was
from that point (a dash when a direct play landed within tolerance). On an HLS route (direct stream or transcode) the
check reads the player's own playlist clock, so the cell says "n/a (playlist clock)" instead; whether the segment
there holds the picture for that time is checked by the contract suite with ffprobe (ADR-0016). Audio heard means the
media clock advanced during a 15 s watch; it cannot tell sound from silence, so a route that runs the clock and plays
nothing still reads yes. Delivered audio is what reached the audio sink: the codec and channels the player was given
after the server's route, and the channels the sink opened with. Subtitle is how the player received the subtitle it
chose, which can differ by route for the same file. Subtitle shown means text cues arrived or the server burned the
subtitle in; real items start at a random point, so a text subtitle with no line in the 15 s window is reported ("no cue seen") but not
graded. Transcode reasons is a dash while the server reports its reasons only inside a transcoding URL the player does
not use. A dash elsewhere means the column does not apply or nothing was reported.

Rows for audio the device cannot play (Expected: direct stream) assume an account with default audio-track playback
turned on: the server offers a direct stream for such audio only then. The device runs use such an account.

Timings (first frame, playing) are measured on a non-debuggable build, on the device as it is, and are not graded: a
slow device is slow, and the number is there to be read, not to pass or fail. Only the Result column grades a row.

HDR is not covered. The device probe reads the display's HDR types, but the player does not send them to the server
yet ([#323](https://github.com/StationBreak/stationbreaktv/issues/323)), so the server's choice of route for an HDR
file is untested and the matrix has no HDR column.

## This run

Both devices were measured on 2026-12-14 with one build, at commit d1532a4 (version 1.0.1-dev.2230, APK sha256
`456b6e63bf82c3538f1304b5145316f16f3e42ca49c089df540cdfd03948e083`), plan seed 1. The synthetic sections ran against
a throwaway Jellyfin 12.2.0 and the real sections against the owner's Jellyfin 12.4.0, so a route difference from an
earlier run can come from the server as well as the app. The real items were picked again from the owner's library, so
their sizes differ from the earlier run's and rows do not compare one to one.

- The two AFTJMST12 synthetic sections were measured on 2026-12-16 instead, with a local build of main at f98b7bcb
  (version 0.0.1, APK sha256 `fe032181c371d448e0e27a1d6306f389aec3f4208e76190ec50607f877e1edd5`), against a throwaway
  Jellyfin 12.2.0, plan seed 1.
- AFTJMST12 is the Insignia Fire TV Edition (API 25), the gate device.
- AFTKRT is a Fire TV 4K Max (API 30); earlier runs called it a Fire TV Stick.
- The synthetic set is 18 clips, made by [`synthetic-media.sh`](../../scripts/playback-matrix/synthetic-media.sh). Rows
  that look alike are different clips, differing in ways the columns do not show:
  - the three MP4 rows with no subtitle: index at the front, index at the end, and fragmented MP4;
  - the MKV rows with no subtitle: with a Cues index, without one (the seek-miss row), with a picture-subtitle track
    that is not chosen (so Subtitle reads "none"), and with two audio tracks where the preferred one is second;
  - the subtitle rows: text in the stream (H.264 and HEVC), a sidecar SRT next to an MP4, and two audio and two
    subtitle tracks;
  - the DTS rows: H.264 with DTS, HEVC with DTS, and H.264 with DTS plus an embedded SRT, which the server delivers
    as a separate text track, so its Subtitle column reads "text-separate".
- Known failures and findings:
  - AFTJMST12 synthetic: the two sections are the same device on 2026-12-16 with the signed-in account's "play default
    audio track" setting on and off. With it **on**, 17 of 18 pass and the DTS clips direct stream; with it **off**, 14
    of 18 pass, because the server transcodes the three DTS clips (sound heard, no load error). The AVI clip transcodes
    either way ([#340](https://github.com/StationBreak/stationbreaktv/issues/340)). So the 12-14 failures on this device
    came from the server account's setting and not from the player
    ([#1470](https://github.com/StationBreak/stationbreaktv/issues/1470)). The 10-22 run's setting was not recorded.
  - AFTKRT synthetic: the AVI clip also transcodes where direct stream was expected, and the real H.264/FLAC and AVI
    rows now transcode where the earlier run direct played them (that run passed 8 of 9 real rows, this one 6).
  - AFTJMST12 and AFTKRT real: the AVI (MPEG-4 Part 2) row is transcoded where direct stream was expected
    ([#340](https://github.com/StationBreak/stationbreaktv/issues/340)).
  - AFTKRT: the three DTS synthetic clips fail the passthrough start (ERROR_CODE_AUDIO_TRACK_INIT_FAILED) and play
    through the transcode fallback ([#344](https://github.com/StationBreak/stationbreaktv/issues/344)).
  - Both devices: the real HEVC/TrueHD and H.264/FLAC rows (audio-track override) are transcoded by the server, with
    no fallback, where the player expected direct stream (AFTJMST12) or direct play (AFTKRT), so they fail
    ([#357](https://github.com/StationBreak/stationbreaktv/issues/357)).
  - The Delivered audio column shows what reached the audio sink. On the HEVC/TrueHD row it is 6-channel AAC on both
    devices, and a person listening at each TV heard sound, so the earlier silent TrueHD transcode on AFTKRT did not
    repeat in this run ([#355](https://github.com/StationBreak/stationbreaktv/issues/355)).
  - The earlier finding of HEVC with DTS taking 3.7 s to a first frame behind a direct-stream label
    ([#351](https://github.com/StationBreak/stationbreaktv/issues/351)) is not shown here: that clip now transcodes, so
    the row no longer measures it.

## synthetic: AFTJMST12 (default audio track off)

- Device: AFTJMST12 (API 25)
- App: 0.0.1, a non-debuggable build
- Jellyfin: 12.2.0
- Audio sink: passthrough=ac3+eac3;channels=10
- Account: play default audio track off
- Passed 14 of 18 (1 via fallback)

| Container | Video | Audio | Delivered audio | Subtitle | Route | Expected | Transcode reasons | Burn-in | Fallback | Start (ms) | Position error (ms) | First frame (ms) | Playing (ms) | Stalls | Audio heard | Subtitle shown | Result | Error |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| mp4 | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | direct-play | direct-play | — | no | no | 30000 | — | 1332 | 1339 | 0 | yes | — | pass | — |
| mkv | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | text-in-stream | direct-play | direct-play | — | no | no | 30000 | — | 1128 | 1132 | 0 | yes | yes | pass | — |
| mkv | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | direct-play | direct-play | — | no | no | 30000 | — | 1077 | 1084 | 0 | yes | — | pass | — |
| mkv | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | direct-play | direct-play | — | no | no | 30000 | — | 1061 | 1067 | 0 | yes | — | pass | — |
| mp4 | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | direct-play | direct-play | — | no | no | 30000 | — | 1069 | 1079 | 0 | yes | — | pass | — |
| mkv | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | transcode | direct-play | — | no | seek-miss | 30000 | n/a (playlist clock) | 609 | 646 | 0 | yes | — | pass | — |
| mkv | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | direct-play | direct-play | — | no | no | 30000 | — | 2050 | 2053 | 0 | yes | — | pass | — |
| mkv | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | text-in-stream | direct-play | direct-play | — | no | no | 30000 | — | 1125 | 1132 | 0 | yes | yes | pass | — |
| mp4 | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | text-separate | direct-play | direct-play | — | no | no | 30000 | — | 1030 | 1040 | 0 | yes | yes | pass | — |
| mp4 | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | direct-play | direct-play | — | no | no | 30000 | — | 1065 | 1070 | 0 | yes | — | pass | — |
| mkv | h264 320x240 8bit | ac3 1ch | ac3 1ch (sink 1ch) | none | direct-play | direct-play | — | no | no | 30000 | — | 1081 | 1088 | 0 | yes | — | pass | — |
| mkv | h264 320x240 8bit | dts 1ch | mp4a-latm 1ch (sink 1ch) | none | transcode | direct-stream | — | no | no | 30000 | n/a (playlist clock) | 342 | 382 | 0 | yes | — | FAIL | — |
| mkv | h264 320x240 8bit | dts 1ch | mp4a-latm 1ch (sink 1ch) | text-separate | transcode | direct-stream | — | no | no | 30000 | n/a (playlist clock) | 311 | 338 | 0 | yes | yes | FAIL | — |
| mkv | h264 3840x2160 10bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | transcode | transcode | — | no | no | 30000 | n/a (playlist clock) | 953 | 976 | 0 | yes | — | pass | — |
| mkv | hevc 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | direct-play | direct-play | — | no | no | 30000 | — | 1085 | 1091 | 0 | yes | — | pass | — |
| mkv | hevc 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | text-in-stream | direct-play | direct-play | — | no | no | 30000 | — | 1030 | 1033 | 0 | yes | yes | pass | — |
| mkv | hevc 320x240 8bit | dts 1ch | mp4a-latm 1ch (sink 1ch) | none | transcode | direct-stream | — | no | no | 30000 | n/a (playlist clock) | 313 | 336 | 0 | yes | — | FAIL | — |
| avi | mpeg4 320x240 8bit | mp3 1ch | mp4a-latm 1ch (sink 1ch) | none | transcode | direct-stream | — | no | no | 30000 | n/a (playlist clock) | 315 | 335 | 0 | yes | — | FAIL | — |

## synthetic: AFTJMST12 (default audio track on)

- Device: AFTJMST12 (API 25)
- App: 0.0.1, a non-debuggable build
- Jellyfin: 12.2.0
- Audio sink: passthrough=ac3+eac3;channels=10
- Account: play default audio track on
- Passed 17 of 18 (1 via fallback)

| Container | Video | Audio | Delivered audio | Subtitle | Route | Expected | Transcode reasons | Burn-in | Fallback | Start (ms) | Position error (ms) | First frame (ms) | Playing (ms) | Stalls | Audio heard | Subtitle shown | Result | Error |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| mp4 | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | direct-play | direct-play | — | no | no | 30000 | — | 1371 | 1379 | 0 | yes | — | pass | — |
| mkv | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | text-in-stream | direct-play | direct-play | — | no | no | 30000 | — | 1102 | 1106 | 0 | yes | yes | pass | — |
| mkv | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | direct-play | direct-play | — | no | no | 30000 | — | 1073 | 1082 | 0 | yes | — | pass | — |
| mkv | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | direct-play | direct-play | — | no | no | 30000 | — | 1109 | 1113 | 0 | yes | — | pass | — |
| mp4 | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | direct-play | direct-play | — | no | no | 30000 | — | 1098 | 1102 | 0 | yes | — | pass | — |
| mkv | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | transcode | direct-play | — | no | seek-miss | 30000 | n/a (playlist clock) | 622 | 655 | 0 | yes | — | pass | — |
| mkv | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | direct-play | direct-play | — | no | no | 30000 | — | 2100 | 2104 | 0 | yes | — | pass | — |
| mkv | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | text-in-stream | direct-play | direct-play | — | no | no | 30000 | — | 1065 | 1070 | 0 | yes | yes | pass | — |
| mp4 | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | text-separate | direct-play | direct-play | — | no | no | 30000 | — | 1041 | 1043 | 0 | yes | yes | pass | — |
| mp4 | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | direct-play | direct-play | — | no | no | 30000 | — | 1057 | 1064 | 0 | yes | — | pass | — |
| mkv | h264 320x240 8bit | ac3 1ch | ac3 1ch (sink 1ch) | none | direct-play | direct-play | — | no | no | 30000 | — | 1052 | 1067 | 0 | yes | — | pass | — |
| mkv | h264 320x240 8bit | dts 1ch | mp4a-latm 1ch (sink 1ch) | none | direct-stream | direct-stream | — | no | no | 30000 | n/a (playlist clock) | 377 | 397 | 0 | yes | — | pass | — |
| mkv | h264 320x240 8bit | dts 1ch | mp4a-latm 1ch (sink 1ch) | text-separate | direct-stream | direct-stream | — | no | no | 30000 | n/a (playlist clock) | 307 | 325 | 0 | yes | yes | pass | — |
| mkv | h264 3840x2160 10bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | transcode | transcode | — | no | no | 30000 | n/a (playlist clock) | 1246 | 1269 | 0 | yes | — | pass | — |
| mkv | hevc 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | direct-play | direct-play | — | no | no | 30000 | — | 1070 | 1073 | 0 | yes | — | pass | — |
| mkv | hevc 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | text-in-stream | direct-play | direct-play | — | no | no | 30000 | — | 1063 | 1071 | 0 | yes | yes | pass | — |
| mkv | hevc 320x240 8bit | dts 1ch | mp4a-latm 1ch (sink 1ch) | none | direct-stream | direct-stream | — | no | no | 30000 | n/a (playlist clock) | 306 | 336 | 0 | yes | — | pass | — |
| avi | mpeg4 320x240 8bit | mp3 1ch | mp4a-latm 1ch (sink 1ch) | none | transcode | direct-stream | — | no | no | 30000 | n/a (playlist clock) | 302 | 322 | 0 | yes | — | FAIL | — |

## synthetic: AFTKRT

- Device: AFTKRT (API 30)
- App: 1.0.1-dev.2230+d1532a4, a non-debuggable build
- Jellyfin: 12.2.0
- Audio sink: passthrough=ac3+dts+eac3+truehd;channels=10
- Passed 14 of 18 (1 via fallback)

| Container | Video | Audio | Delivered audio | Subtitle | Route | Expected | Transcode reasons | Burn-in | Fallback | Start (ms) | Position error (ms) | First frame (ms) | Playing (ms) | Stalls | Audio heard | Subtitle shown | Result | Error |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| mp4 | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | direct-play | direct-play | — | no | no | 30000 | — | 1119 | 1129 | 0 | yes | — | pass | — |
| mkv | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | text-in-stream | direct-play | direct-play | — | no | no | 30000 | — | 743 | 756 | 0 | yes | yes | pass | — |
| mkv | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | direct-play | direct-play | — | no | no | 30000 | — | 760 | 768 | 0 | yes | — | pass | — |
| mkv | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | direct-play | direct-play | — | no | no | 30000 | — | 710 | 717 | 0 | yes | — | pass | — |
| mp4 | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | direct-play | direct-play | — | no | no | 30000 | — | 735 | 749 | 0 | yes | — | pass | — |
| mkv | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | transcode | direct-play | — | no | seek-miss | 30000 | n/a (playlist clock) | 781 | 812 | 0 | yes | — | pass | — |
| mkv | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | direct-play | direct-play | — | no | no | 30000 | — | 668 | 673 | 0 | yes | — | pass | — |
| mkv | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | text-in-stream | direct-play | direct-play | — | no | no | 30000 | — | 633 | 644 | 0 | yes | yes | pass | — |
| mp4 | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | text-separate | direct-play | direct-play | — | no | no | 30000 | — | 713 | 718 | 0 | yes | yes | pass | — |
| mp4 | h264 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | direct-play | direct-play | — | no | no | 30000 | — | 711 | 717 | 0 | yes | — | pass | — |
| mkv | h264 320x240 8bit | ac3 1ch | ac3 1ch (sink 1ch) | none | direct-play | direct-play | — | no | no | 30000 | — | 702 | 841 | 0 | yes | — | pass | — |
| mkv | h264 320x240 8bit | dts 1ch | mp4a-latm 1ch (sink 1ch) | none | transcode | direct-play | — | no | load-failed | 30000 | n/a (playlist clock) | 1938 | 1967 | 0 | yes | — | FAIL | fallback:load:ERROR_CODE_AUDIO_TRACK_INIT_FAILED |
| mkv | h264 320x240 8bit | dts 1ch | mp4a-latm 1ch (sink 1ch) | text-separate | transcode | direct-play | — | no | load-failed | 30000 | n/a (playlist clock) | 1894 | 1923 | 0 | yes | yes | FAIL | fallback:load:ERROR_CODE_AUDIO_TRACK_INIT_FAILED |
| mkv | h264 3840x2160 10bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | transcode | transcode | — | no | no | 30000 | n/a (playlist clock) | 995 | 1033 | 0 | yes | — | pass | — |
| mkv | hevc 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | none | direct-play | direct-play | — | no | no | 30000 | — | 639 | 645 | 0 | yes | — | pass | — |
| mkv | hevc 320x240 8bit | aac 1ch | mp4a-latm 1ch (sink 1ch) | text-in-stream | direct-play | direct-play | — | no | no | 30000 | — | 714 | 724 | 0 | yes | yes | pass | — |
| mkv | hevc 320x240 8bit | dts 1ch | mp4a-latm 1ch (sink 1ch) | none | transcode | direct-play | — | no | load-failed | 30000 | n/a (playlist clock) | 1923 | 1943 | 0 | yes | — | FAIL | fallback:load:ERROR_CODE_AUDIO_TRACK_INIT_FAILED |
| avi | mpeg4 320x240 8bit | mp3 1ch | mp4a-latm 1ch (sink 1ch) | none | transcode | direct-stream | — | no | no | 30000 | n/a (playlist clock) | 384 | 407 | 0 | yes | — | FAIL | — |

## real: AFTJMST12

- Device: AFTJMST12 (API 25)
- App: 1.0.1-dev.2230+d1532a4, a non-debuggable build
- Jellyfin: 12.4.0
- Audio sink: passthrough=ac3+eac3;channels=10
- Passed 6 of 9 (0 via fallback)

| Container | Video | Audio | Delivered audio | Subtitle | Route | Expected | Transcode reasons | Burn-in | Fallback | Position error (ms) | First frame (ms) | Playing (ms) | Stalls | Audio heard | Subtitle shown | Result | Error |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| mkv | hevc 1920x1080 10bit | truehd 8ch | mp4a-latm 6ch (sink 6ch) | none | transcode | direct-stream | — | no | no | n/a (playlist clock) | 6099 | 6166 | 0 | yes | — | FAIL | — |
| mkv | h264 1920x1080 8bit | flac 2ch | mp4a-latm 2ch (sink 2ch) | none | transcode | direct-stream | — | no | no | n/a (playlist clock) | 3789 | 3900 | 0 | yes | — | FAIL | — |
| mp4 | h264 1920x1040 8bit | aac 2ch | mp4a-latm 2ch (sink 2ch) | text-separate | direct-play | direct-play | — | no | no | — | 2924 | 2941 | 0 | yes | yes | pass | — |
| avi | mpeg4 720x304 8bit | mp3 2ch | mp4a-latm 2ch (sink 2ch) | text-separate | transcode | direct-stream | — | no | no | n/a (playlist clock) | 5208 | 5241 | 0 | yes | yes | FAIL | — |
| mkv | mpeg2video 720x480 8bit | ac3 2ch | ac3 2ch (sink 2ch) | image | transcode | transcode | — | yes | no | n/a (playlist clock) | 5170 | 5183 | 0 | yes | yes | pass | — |
| mkv | vc1 1920x1080 8bit | dts 6ch | mp4a-latm 6ch (sink 6ch) | none | transcode | transcode | — | no | no | n/a (playlist clock) | 5826 | 5892 | 0 | yes | — | pass | — |
| mkv | av1 1920x1080 8bit | opus 2ch | mp4a-latm 2ch (sink 2ch) | none | transcode | transcode | — | no | no | n/a (playlist clock) | 2012 | 2027 | 0 | yes | — | pass | — |
| mkv | hevc 3840x2160 10bit | eac3 6ch | eac3 6ch (sink 6ch) | text-in-stream | direct-play | direct-play | — | no | no | — | 1687 | 1701 | 0 | yes | yes | pass | — |
| mp4 | h264 720x480 8bit | aac 2ch | mp4a-latm 2ch (sink 2ch) | none | direct-play | direct-play | — | no | no | — | 2102 | 2109 | 0 | yes | — | pass | — |

## real: AFTKRT

- Device: AFTKRT (API 30)
- App: 1.0.1-dev.2230+d1532a4, a non-debuggable build
- Jellyfin: 12.4.0
- Audio sink: passthrough=ac3+dts+eac3+truehd;channels=10
- Passed 6 of 9 (0 via fallback)

| Container | Video | Audio | Delivered audio | Subtitle | Route | Expected | Transcode reasons | Burn-in | Fallback | Position error (ms) | First frame (ms) | Playing (ms) | Stalls | Audio heard | Subtitle shown | Result | Error |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| mkv | hevc 1920x1080 10bit | truehd 8ch | mp4a-latm 6ch (sink 6ch) | none | transcode | direct-play | — | no | no | n/a (playlist clock) | 6686 | 6692 | 0 | yes | — | FAIL | — |
| mkv | h264 1920x1080 8bit | flac 2ch | mp4a-latm 2ch (sink 2ch) | none | transcode | direct-play | — | no | no | n/a (playlist clock) | 6696 | 6773 | 0 | yes | — | FAIL | — |
| mp4 | h264 1920x1040 8bit | aac 2ch | mp4a-latm 2ch (sink 2ch) | text-separate | direct-play | direct-play | — | no | no | — | 1522 | 1528 | 0 | yes | yes | pass | — |
| avi | mpeg4 720x304 8bit | mp3 2ch | mp4a-latm 2ch (sink 2ch) | text-separate | transcode | direct-stream | — | no | no | n/a (playlist clock) | 4964 | 4973 | 0 | yes | yes | FAIL | — |
| mkv | mpeg2video 720x480 8bit | ac3 2ch | ac3 2ch (sink 2ch) | image | transcode | transcode | — | yes | no | n/a (playlist clock) | 5099 | 5237 | 0 | yes | yes | pass | — |
| mkv | vc1 1920x1080 8bit | dts 6ch | mp4a-latm 6ch (sink 6ch) | none | transcode | transcode | — | no | no | n/a (playlist clock) | 5543 | 5577 | 0 | yes | — | pass | — |
| mkv | av1 1920x1080 8bit | opus 2ch | opus 2ch (sink 2ch) | none | direct-play | direct-play | — | no | no | — | 594 | 619 | 0 | yes | — | pass | — |
| mkv | hevc 3840x2160 10bit | eac3 6ch | eac3 6ch (sink 6ch) | text-separate | transcode | transcode | — | no | no | n/a (playlist clock) | 9658 | 9872 | 0 | yes | yes | pass | — |
| mp4 | h264 720x480 8bit | aac 2ch | mp4a-latm 2ch (sink 2ch) | none | direct-play | direct-play | — | no | no | — | 1471 | 1484 | 0 | yes | — | pass | — |
