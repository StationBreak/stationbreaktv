# Cold first tune: code-side findings and measurement plan

Issue [#1324](https://github.com/StationBreak/stationbreaktv/issues/1324) asks why the first picture after a cold
launch can take 8 to 12 s on older hardware, and what would cut it. Sections 1 to 6 are the reading half of that spike:
what the code does between a tune request and the first frame, what the baseline profile does and does not cover,
which hypotheses the code supports, and how to test them. Section 7 holds the one device run made so far (2026-12-12,
from [#1215](https://github.com/StationBreak/stationbreaktv/issues/1215#issuecomment-7653622894)), and section 8 the
follow-ups it points to. No production code was changed.

Media3 is at 1.11.1 (the version `PlaybackBuffering` documents). Statements about what Media3 does internally come from
its documented design, not from reading its source in this repository, and are flagged "expected" where they matter.

## 1. The first-tune path

Tune request to first frame, in order:

1. **Process start and saved channel.** On a cold start `LiveChannel` reads the saved channel and the item that was on
   (`LastChannelStore`, #1215) and calls `primeSavedItem` (`feature/live/.../LiveChannel.kt`) while the listings are
   still being read. That calls `TuneController.prime` (`core/playback/.../TuneController.kt`).
2. **Resolve.** `PlaybackResolver.resolve` asks the server for `PlaybackInfo` once (a second call only when carried
   language preferences differ from the server's defaults, `carriedMs`). It then picks a route per source in
   `PlaybackResolver.route`: direct play, direct stream, or transcode (section 3).
3. **Prime, direct play only.** `TuneController.keepOpening` calls `VideoPlayer.prime` only when
   `route == Route.DIRECT_PLAY`. `Media3VideoPlayer.prime` does `setMediaItem`, `prepare()` and
   `playWhenReady = false`, so the load overlaps the listings read. HLS routes are never primed.
4. **Tune.** `TuneController.tune` takes the held prime if it is the same item (`takeOpening`, `Prepared.serves`),
   otherwise it drops the prime and resolves again (`tuneWith`). `Media3VideoPlayer.play` keeps a prime when
   `sameOpening` agrees, and then only seeks (`startPrimed`); the sample table is not parsed twice. Otherwise it does
   `setMediaItem`, `prepare()`, `playWhenReady = true`.
5. **Wait.** `TuneController.playAndWait` waits for `Playing` or `Failed`. The first play of a controller (a cold
   process, `coldPlay`) waits `COLD_PLAYING_TIMEOUT` (45 s); later plays wait `PLAYING_TIMEOUT` (20 s). After
   `Playing` it waits up to `FIRST_FRAME_WAIT` (2 s) more for the first frame. The code comment on `playAndWait` is the
   source of the "8 to 12 s and more under load" figure; the comment in `GuideBaselineProfile` says a large library
   "has been seen around 25 s". Neither is a measurement made for this spike.

### What is configured

| Part | Setting | Where |
| --- | --- | --- |
| Player | One `ExoPlayer` per slot, built with `ExoPlayer.Builder(context, renderersFactory)`; two slots (front and a hidden warm standby) | `Media3VideoPlayer.buildSlot` |
| Renderers | `DefaultRenderersFactory`, plus a `DefaultAudioSink` with one `LevellingAudioProcessor` when volume levelling is on | `Media3VideoPlayer.renderersFactory` |
| Media source | `CountingMediaSourceFactory`, which builds a stock `DefaultMediaSourceFactory` per item over a counting data source | `LoadCounter.kt` |
| Extractors | Media3 defaults (`DefaultExtractorsFactory` inside `DefaultMediaSourceFactory`). No custom `ExtractorsFactory`, no `ProgressiveMediaSource` built by hand | none set in `core/playback` |
| MIME type | Set to HLS (`application/x-mpegURL`) only for HLS items; a direct-play item has no MIME type and its URL has no file extension | `mediaItem` in `Media3VideoPlayer.kt` |
| Load control | `DefaultLoadControl` through `PlaybackBuffering.toLoadControl`: start buffer 500 ms, min and max 50 s, byte target a quarter of the heap clamped between Media3's floor and muxed default; wrapped in `HoldingLoadControl` for the standby | `PlaybackBuffering.kt`, `HoldingLoadControl.kt` |
| Data source | `OkHttpDataSource.Factory` over the credentialed media client, never wrapped in `DefaultDataSource` | `app/.../di/PlayerModule.kt` |
| HTTP client | Derived from the pinned base client: modern TLS or cleartext, no redirects, no call timeout, 30 s read timeout, auth header added by an interceptor | `data/jellyfin/.../ClientFactory.kt` |
| Header guard | Direct play of an MP4 is refused when the estimated header heap cost exceeds a third of the heap | `Mp4HeaderCost`, `PlaybackResolver.headerFits` |

### What is ready in advance and what waits for the tune

Ready before the tune, on a cold start: the saved item is known, resolved and (if it direct-plays) already preparing.
The player and its first `ExoPlayer` are built when the live screen creates its player (`Media3VideoPlayerFactory.create`,
which builds the first slot in the constructor). The standby slot is built only on the first `warm` that is not
skipped, and the older gate hardware does not warm, so a cold first tune never has a warm neighbour.

Left for the tune on a cold process, all in the process's first use:

- **Class loading and JIT.** Media3 extractor, ExoPlayer and OkHttp classes and methods run for the first time, in the
  interpreter unless a profile compiled them.
- **TLS and connection setup.** The first request to the server opens a socket, resolves DNS, completes a TLS
  handshake and runs the SPKI pin check in the pinned trust manager (`data/jellyfin/.../trust`). Later requests reuse
  the connection while it is open.
- **Device ID read.** The call factory behind the data source reads the device ID with `runBlocking` on its first
  call, on Media3's loader thread (`PlayerModule.mediaDataSource` KDoc).
- **Decoder and audio sink initialisation.** `MediaCodec` creation for video and audio and the `AudioTrack`, after the
  tracks are known (`AvTimings.videoDecInitMs`, `audioDecInitMs`, `audioTrackInitMs`).
- **Container parse.** For an MP4 on direct play, Media3's `Mp4Extractor` reads the whole `moov` box and builds a
  sample table for every track, selected or not, in one step that cannot be interrupted (`Mp4HeaderCost` KDoc,
  ADR-0016 update 2026-11-19).

## 2. What the baseline profile covers on this path

Two files feed the profile, merged by AGP (`baselineProfile { mergeIntoMain = true }` in `app/build.gradle.kts`):

- The recorded one, `app/src/main/generated/baselineProfiles/baseline-prof.txt` (about 41,000 lines in the committed
  file, recorded on an API 34 emulator on 2026-11-19 per `docs/MODULES.md`). It contains Media3 rules, for example
  `ProgressiveMediaPeriod.prepare`, `DefaultExtractorsFactory.createExtractors` and `BoxParser.parseTraks`.
- The hand-written one, `app/src/main/baseline-prof.txt`: a broad `androidx/media3/**` rule (both `HSPL` method rules
  and a class rule), so every Media3 class and method that R8 kept is requested, plus five named startup rules for the
  sample-table loop: `BoxParser.parseStbl`, `StszSampleSizeBox.readNextSampleSize`, `Stz2SampleSizeBox.readNextSampleSize`,
  `ChunkIterator.moveNext` and `Mp4Extractor.calculateAccumulatedSampleSizes`. `BaselineProfileRulesTest` fails the
  build if any of those five loses its startup flag.

The generator is `benchmark/.../GuideBaselineProfile.kt`. It does exercise a tune: it cold-starts the app, waits up to
45 s for the banner to read "NOW" (the first picture), and only then opens the guide, so the first-tune parse is inside
the recording. `GuideOpenBenchmark` times `firstPictureMs` from a cold launch with `CompilationMode.None()` and with the
build's profile, so the profile's effect on the first picture is already measurable. Its numbers are not in this
repository (the docs point to #416 for the guide numbers).

What this does not establish, to be checked on a device:

- **Whether the five named rules take effect.** `HSPL` rules match only what R8 kept and only for the exact signature.
  The signatures were written by hand; a rename or an R8 change would turn a rule into a silent no-op. The test checks
  the text, not the compiled result. Check with `dumpsys package dexopt` / `cmd package dump-profiles` and
  `profman` on the installed build.
- **Whether the sample-table loop was in the recording.** The 2026-11-19 recording ran against demo media on an
  emulator. The `docs/MODULES.md` note says the recording did not list the loop, which is why the hand-written rules
  exist. The loop's real cost depends on the sample count of the file, which is small for demo clips.
- **Whether older hardware benefits at all.** Recording needs API 33 or later; replaying a profile on an API 25 device
  goes through `profileinstaller` and ART's own scheduling, and the code does not show what ART does there. Whether a
  compiled state is reached before the first launch of a fresh install, and after an app update, is unknown.
- **Whether AOT compilation is the bottleneck.** A profile helps only if the cost is interpreter time (hypothesis 1).
  It does nothing for I/O, heap pressure or a server-side wait.

## 3. Direct play, direct stream and transcode

The route is chosen in `PlaybackResolver.route`, in this order:

1. `forceTranscode` or a burned-in subtitle: `Route.TRANSCODE`.
2. `media.supportsDirectPlay && audioPlays(...) && headerFits(media)`: `Route.DIRECT_PLAY`. The server's own
   `SupportsDirectPlay` is overruled when the chosen audio cannot be decoded or passed through (`audioPlays`) or when
   the MP4 header estimate is over budget.
3. `media.supportsDirectStream`: `Route.DIRECT_STREAM`.
4. Otherwise `Route.TRANSCODE`.

`choose` prefers a version this device can direct-play, then the biggest picture that fits the decoder, then the
server's order.

**Direct play** uses `HlsUrls.original`: `/Videos/{item}/stream?static=true&mediaSourceId=...`. The server sends the
original file, byte for byte. Media3 then parses the file's own container. For an MP4 the position of the `moov` box
matters:

- **`moov` at the start (faststart).** Expected: one open at byte 0, the extractor reads `ftyp`, then `moov`, then the
  samples follow in the same read. One request before the tracks are known, and a long sequential read.
- **`moov` at the end.** Expected: one open at byte 0 reads `ftyp` and the `mdat` header; the extractor cannot skip a
  multi-gigabyte `mdat` inside the stream, so it asks for a seek and the player reopens at the `moov` offset (a second
  range request), reads and parses `moov`, then seeks back to the first sample (a third). Each reopen is a new
  request and, on a loaded server, a new disk seek on a large file.

Both cases are only "expected" from Media3's design. The app already records the actual number and positions of opens
for every play: `LoadStats.loads` and `LoadStats.opensKb` (`LoadCounter.kt`), printed in the `tune` line
(`TuneReport.Tune.loadFields`). The first measurement in section 6 reads them. The contract suite has an MP4 with the
`moov` at the end (`h264-aac-moov-end`, used only for transcodes there), so such a file already exists in the test media
set, but no test in the repository counts range requests on direct play.

**Direct stream and transcode** both take the `HlsUrls.hls` URL, `/Videos/{item}/master.m3u8`, with
`AllowVideoStreamCopy = !forceTranscode`, `AllowAudioStreamCopy = true`, `SegmentContainer=ts`. The route label comes
from the client's own decision; whether the server copies or re-encodes the video is the server's. Neither route has a
whole-file `moov`, so neither has the sample-table parse. Before the first frame the player requests the master
playlist, a variant playlist and the first segment (three requests at minimum, plus a WebVTT request if an embedded
text subtitle is chosen), and the server must start an ffmpeg job. The existing comment in ADR-0024 puts transcode flips
at 4.5 to 8 s "mostly the server's first segment" (a documented figure from earlier runs, not repeated here). HLS routes
are not primed (`keepOpening`), so on a cold launch they get no overlap with the listings read.

## 4. Ranked hypotheses

Ranked by how well the code supports them, most likely first. "Cold" means a fresh process with the app's compiled state
as installed; "warm" means a second tune of the same file in the same process.

| # | Hypothesis | Why the code suggests it | Confirms | Refutes |
| --- | --- | --- | --- | --- |
| 1 | The sample-table loop runs interpreted on a slow CPU in a cold process. | `COLD_PLAYING_TIMEOUT` and its comment call the parse "JIT-cold"; the profile needed hand-added rules for the loop; the loop runs per sample over every track. | Cold `afterIoMs`/`betweenMs` is large and a warm tune of the same file is much smaller; a forced full AOT compile (`cmd package compile -m speed -f`) of the same build cuts the cold figure by most of the gap; a method trace shows time in `parseStbl`/`readNextSampleSize`. | Cold and warm `betweenMs` are within noise; full AOT does not move it. |
| 2 | The parse is inherently large for long files with several audio tracks: heap churn and GC pauses on a small heap, independent of the JIT. | `Mp4HeaderCost` puts about 64 bytes on the heap per sample and says a four-track film took 83 MiB on a 192 MiB heap; the guard exists because it ran out of memory. The 64 B, 83 MiB and 192 MiB figures are quoted from the `Mp4HeaderCost` KDoc, not measured here. | Warm `betweenMs` is also large (hypothesis 1 would predict it falls); `art` GC lines in logcat during the parse; time scales with the file's sample count across the test files. | Short files and files over the guard take the same time; no GC lines. |
| 3 | A `moov` at the end of the file costs extra opens and server disk reads. | Section 3: expected two or three opens instead of one. | `opensKb` lists more than one position with a large `maxLoadMs`, and `ioMs` dominates `tracksMs`; the same file remuxed to faststart is much faster. | One open, small `ioMs`. |
| 4 | First-connection setup (DNS, TCP, TLS handshake, pin check) is slow on the stick. | The first media request is the first request on a fresh process only if nothing earlier used the connection; the device ID read adds one `runBlocking` on the first call. | `toOpenMs` (play call to first open) or the first open's duration is large cold and small warm, and does not shrink with AOT. | `toOpenMs` is small cold. |
| 5 | Cold decoder, audio sink and surface setup add seconds after the tracks are known. | `AvTimings` records `videoDecInitDurMs`, `audioDecInitDurMs`, `audioTrackInitMs`, `readyMs` separately, and the warm standby exists to take this out of flips. | Cold decoder init durations are large and `firstFrameMs` minus `tracksMs` is a large share of the total. | Those durations are small; the time is all before `tracksMs`. |
| 6 | Startup work competes for the CPU during the prime: listings read, Room, sync, Hilt graph, first composition. | The prime is deliberately concurrent with the listings read (#1215), on a device with few cores. | Cold `betweenMs` falls when the tune is delayed until the app is idle, or when the listings read is stubbed. | No change when the app is idle. |
| 7 | Extractor selection costs time because the URL has no extension and no MIME type is set. | `mediaItem` sets a MIME type only for HLS; the direct URL ends in `/stream`. Expected to be cheap if the server's `Content-Type` is `video/mp4` (Media3 tries that extractor first), but not verified. | A trace shows several extractors sniffing before `Mp4Extractor` is used. | `Mp4Extractor` is tried first. |

Hypotheses 1 and 2 are told apart by the warm run. Hypotheses 3 and 4 by `opensKb`, `ioMs` and `toOpenMs`. Hypothesis 5 by
`AvTimings`. Only hypotheses 1, 4, 5 and 6 are affected by the profile or by start-up ordering; 2 and 3 are not.

## 5. What the existing diagnostics already give

The `tune` line (`SBLIVE`, `TuneReport.Tune.line`) already carries, per play: `resolveMs`, `firstFrameMs`, `playingMs`,
`route`, `tracksMs`, `loads`, `loadMs`, `maxLoadMs`, `loadKb`, `container`, `opensKb`, `ioMs`, `parseMs`, `toOpenMs`,
`betweenMs`, `afterIoMs`, and the `AvTimings` fields. `betweenMs` is the tracks time that is neither before the first
open, nor inside the opens and reads, nor after the last byte, which is where a sample-table loop shows up. The line
is written on a debuggable build, or on a device switched on with `setprop log.tag.SBLIVE DEBUG` (`PlaybackLog`).
The benchmark build is non-debuggable, so it needs the property. No new logging is needed for the first run.

## 6. Measurement plan

Section 7 covers the compiled-state rows on the transcode route only. The direct-play rows (`moov` at the start and at
the end), the warm rows and the prime rows are still **NOT YET MEASURED**.

**Setup**

- Device: an older stick or TV of the kind that shows the slow tune, with its screen off or the TV off (no other app
  in front), no other load on it, and its network on a wired or otherwise steady link. A second, newer device as a
  reference only.
- Server: a synthetic, throwaway Jellyfin instance made for this run, holding only generated test files. Never a
  server that holds anyone's real library or account. Use a fresh account with a password nobody else uses, delete it
  afterwards, and keep the instance off any shared network.
- Build: the benchmark APK from a fully green CI run on `main` (`benchmark` build type: release code, non-debuggable,
  minified, debug key, application ID suffix `.benchmark`). Record the commit and the APK's SHA-256 in the results.
  Set `log.tag.SBLIVE` to `DEBUG` before each run. Do not use a debug build: the profile and R8 are part of what is
  being tested.
- Media: generate with `ffmpeg`, one clip per cell, same content for all: H.264 video plus one AAC track, about 2 h at 24
  fps (so the sample count is realistic), in three forms: MP4 with `moov` at the start (`-movflags +faststart`), MP4
  with `moov` at the end (default muxer output), and the same content as MKV as a control (Matroska keeps no
  per-sample table). Add a fourth, four-track MP4 near the header budget (`Mp4HeaderCost`), and a short 10 s clip as a
  floor.

**Matrix.** For each file and each row below, run at least 10 cold tunes (force-stop the app, clear nothing else, launch,
let the saved channel tune) and 10 warm tunes (a second tune of the same file in the same process). Report median,
maximum and the spread.

| Factor | Values | How to set it |
| --- | --- | --- |
| Process state | cold; warm (second tune, same process) | force-stop before each cold run |
| Compiled state | as installed from the APK (profile applied if the device honours it); no profile (`cmd package compile -m verify -f`, or reset with `cmd package compile --reset`); full AOT (`cmd package compile -m speed -f`) | record the state with `dumpsys package <id>` before each batch |
| Route | direct play; direct stream; transcode | direct play by default; set `forceTranscode` through the app's own path, or use a file whose audio the device cannot play to get direct stream |
| `moov` | start; end | the two MP4 files |
| Prime | with (default saved-channel start); without (choose another channel first, then tune the file) | see `TuneController.prime` |

**Per run, log:** the whole `tune` line (all fields in section 5), the `route headerGuard` line if present, the
`dumpsys package` compiler filter for the app, and `logcat` GC lines (`art` tag) during the tune. For hypotheses 1 and 7
also capture one `simpleperf` or method trace of a cold tune.

**Reading the results**

- Cold minus warm `betweenMs` on the faststart file: hypothesis 1 (and 6 if it moves with idle).
- Warm `betweenMs` on the long and four-track files against the short file: hypothesis 2.
- `opensKb` and `ioMs` for start against end: hypothesis 3.
- `toOpenMs` cold against warm: hypothesis 4.
- `firstFrameMs` minus `tracksMs` and the decoder init durations: hypothesis 5.
- No-profile against as-installed against full AOT: how much of hypothesis 1 the profile can ever recover.

Results go in a new section of this file or a sibling file, with the commit, the APK hash and every cell's sample
count. Without those the numbers are not usable.

## 7. Measured on 2026-12-12

Insignia Fire TV (AFTJMST12, API 25), benchmark build of `main` at `a00d4d86` (versionCode 2210), the owner's own
server, run by the owner's device session. 8 cold starts, each a force-stop then a launcher start of the saved channel.
Times count from a log mark written just before launch; "first frame" is the decoder's `Got First Frame Render` line.
Every tune was `kind=fresh route=transcode loads=2`.

| Compiled state | Runs | First frame | `DaySnapshot hit` (1057 kb) | `parseMs` | `firstFrameMs` |
| --- | --- | --- | --- | --- | --- |
| interpret-only (as sideloaded) | 2 | 15.4 to 16.1 s | 4.8 to 5.2 s | 1288 to 1329 | 3465 to 4437 |
| speed-profile (this build's profile) | 3 | 5.8 to 7.3 s | 0.92 to 1.0 s | 450 to 553 | 1676 to 2996 |
| speed (full AOT) | 2 | 5.8 to 6.2 s | 0.88 s | 406 to 450 | 1997 to 2529 |

One more run, the first launch after install, missed the snapshot by design (`reason=App`) and rebuilt the day
(`ms=19280`, 53 GCs); it is left out of the table. Uncompiled, the snapshot DayBuild used about 15.5 s of process CPU
(`snapshotsProcCpuMs=15499`, 12 GCs); compiled, 2.7 to 3.0 s (4 to 6 GCs).

What this shows:

- **On the transcode route the parse is small.** `parseMs` is about 0.5 s compiled and about 1.3 s interpreted, which
  fits hypothesis 1 (interpreter time). These tunes were HLS transcodes with no `moov` sample table, so they do not
  measure the MP4 direct-play parse behind the 8 to 12 s November figure.
- **The profile on `main` is enough once applied.** speed-profile is within run-to-run spread of full AOT. That partly
  answers section 2 for this device: the profile helps. When ART applies it after an install or update is still open
  (follow-up 1).
- **What is left is the window before ART applies the profile.** A sideload installs `interpret-only`; the profile is
  compiled only by background dexopt. Until then the whole cold start runs interpreted, about 16 s to first frame,
  and the snapshot read (about 5 s) costs more than the whole tune (about 3.5 to 4.4 s).

Limits: one device, few runs per cell (2 or 3), and a real library, not the synthetic one section 6 asks for. Only the
transcode route ran, so hypothesis 3 (`moov` placement on direct play) and the prime and warm rows are not tested.

## 8. Recommended follow-up stories

Both are proposals; neither is decided.

1. **Find how long a real install stays uncompiled.** The slow start is now the uncompiled window, so its length is
   what matters. Record the app's compiler filter (`dumpsys package`) right after an Appstore install and an Appstore
   update, and after each of those again at 1 h and 24 h idle with the screen off, on the Insignia. Acceptance: those
   six readings in this file. If the window is hours, not days, the story closes with that finding and no code change.
2. **Make the day snapshot read cheaper when interpreted.** It is the largest single cost of an uncompiled cold start
   (about 5 s and 15.5 s of CPU for 1057 kb). First step: a method trace of an interpreted snapshot read to find where
   the time goes. Acceptance: an interpreted cold start on the Insignia (`cmd package compile -m interpret-only -f`, the
   API 25 filter a sideload gets) shows a `DaySnapshot hit` time of at most half the 4.8 to 5.2 s above, with the read's output
   unchanged (the codec tests still pass).

The direct-play rows of section 6 are worth running only if a direct-play cold tune is reported slow; nothing above
needs them.

Not recommended without measurement: custom `ExtractorsFactory`, a hand-built `ProgressiveMediaSource`, or a second
HTTP stack. ADR-0005 and the rules in `CLAUDE.md` rule out the last; the first two add code to maintain for a gain the
data has not shown.
