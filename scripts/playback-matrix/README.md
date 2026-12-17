# Playback matrix tooling (spec 13)

Runs a spread of files through the player on a real device and renders the result as
`docs/compatibility/playback-matrix.md`. The tooling is for a laptop attached to the device; CI only runs its unit tests
(and that is held for the owner, so for now `scripts/preflight.sh` runs them).

| File | What it does |
| --- | --- |
| `synthetic-media.sh` | Writes the synthetic clips (test patterns and sines, nothing from anywhere). Used by the contract suite and by `temp-server.sh`. |
| `levelling-media.sh` | Writes the stereo and 5.1 audio fixtures for the volume levelling spike (#1318), all at one source loudness. Separate from `synthetic-media.sh`, whose clip set the contract suite depends on. |
| `cold-parse-media.sh` | Writes the MP4 and MKV media for the cold first-tune measurements (#1324): 2 h with `moov` at the start and end, a Matroska control, a four-track file and a 10 s floor. |
| `temp-server.sh` | `up` / `down`: a throwaway Jellyfin of those clips, for the synthetic section. Set up on loopback, then published on the LAN address you give it. |
| `run.py` | `plan` chooses start points; `run` plays a section on a device through `PlaybackTestActivity` and keeps its result lines. |
| `render.py` | Turns result files into the public markdown, refusing anything that could name a home network or a library. |
| `*_test.py`, `playback-matrix.test.sh` | The tests. `bash scripts/playback-matrix/playback-matrix.test.sh` runs all of them. |

Item IDs, plans and raw results are local: `items.local.json`, `plan*.json` and `results/` are gitignored. Never commit
or paste them.

## Levelling fixtures

`bash scripts/playback-matrix/levelling-media.sh FFMPEG OUT_DIR` writes 60 s clips, one folder each, named by format:
`aac-stereo`, `aac-5.1`, `ac3-5.1`, `eac3-5.1`, `dts-5.1`, `flac-stereo` and `downmix-loud-5.1`. Every sounding channel is
a 440 Hz sine, and the 5.1 channels are set lower than the stereo ones so that every clip but the downmix one measures
the same integrated loudness (about -20.7 LUFS); the test asserts it within 0.5 LU, lossy codecs included, when it runs against a real ffmpeg. `downmix-loud-5.1` is loud, with equal energy in L, C and Ls and
silence elsewhere, to show what a downmix does to level and peaks. An encoder the ffmpeg lacks is skipped with a note.
Check a clip with `ffmpeg -i CLIP -vn -af ebur128 -f null -`. To play them, put the folders where the throwaway server
of the run below can see them, in the same way as the synthetic clips; read the levels from the `SBLIVE` lines the
device run keeps. Nothing here touches a real media server.

## Cold-parse media

`bash scripts/playback-matrix/cold-parse-media.sh FFMPEG OUT_DIR` writes the files for the cold first-tune measurements
of #1324 (`docs/compatibility/cold-first-tune.md`, section 6): `faststart-2h.mp4` and `moovend-2h.mp4` (H.264 plus one
AAC track, 2 h at 24 fps, `moov` at the start and at the end), `control-2h.mkv` (the same samples in Matroska),
`fourtrack.mp4` (one video and three AAC tracks, 95 min, about 0.9 of the `Mp4HeaderCost` budget on a 192 MiB heap) and
`floor-10s.mp4`. Each 2 h file has 172 800 video and 337 501 audio samples; `fourtrack.mp4` has 938 k in all (136 800 video, 3 x 267 189 audio). The files are
160x90 test patterns and sines, 37 to 59 MB each, and take about two minutes in all. An existing file is kept; add `short`
to write only the 10 s clips. They are generated test media only: nothing here touches a real server.

## A device run

You need the **matrix** APK, the device on adb, docker, curl and jq on the laptop, and the device on the same LAN.

Build the APK locally, from a commit whose CI run is fully green, with `./gradlew assembleGithubMatrix`. CI does not
assemble it (it is never published). Record the APK's `sha256sum`
with the run, and install it with a plain `adb install` (its application ID is `tv.stationbreak.app.matrix`). The matrix app is its own install, with its own sign-in: a run never touches the benchmark app the family uses, so there is no sign-out of theirs and no uninstall of theirs.

**The benchmark app is a test entry point.** Its `PlaybackTestActivity` is exported, so any app on the device can start
it, and it plays with whatever account the app is signed in to. It refuses to run unless USB debugging is on (it logs
`ERROR adb-disabled` and finishes), but that is no reason to leave it installed. Remove it when you are done, as below.

```
# 1. The synthetic server on the LAN interface the device can reach (prints the address and a password, once)
scripts/playback-matrix/temp-server.sh up 192.0.2.10

# 2. On the device: open the benchmark app, connect to the printed address (accept the cleartext notice), sign in
#    as admin with the printed password.

# 3. Plan, then run the synthetic section
python3 -I scripts/playback-matrix/run.py plan --seed 1 --items scripts/playback-matrix/items.local.json \
  --out scripts/playback-matrix/plan.json
python3 -I scripts/playback-matrix/run.py run -s SERIAL --plan scripts/playback-matrix/plan.json --section synthetic

# 4. Remove the app, then the server (on the throwaway server there is no session worth revoking):
adb -s SERIAL uninstall tv.stationbreak.app.matrix
scripts/playback-matrix/temp-server.sh down

# 5. Real items: put 8 to 10 of the owner's items into items.local.json under "real" (id, runtimeMs, and optionally
#    audio / subtitle track indexes), reinstall the same benchmark APK, sign it in to the owner's server, then
adb -s SERIAL install path/to/app-github-benchmark.apk
python3 -I scripts/playback-matrix/run.py plan --seed 1 --items scripts/playback-matrix/items.local.json \
  --out scripts/playback-matrix/plan.json
python3 -I scripts/playback-matrix/run.py run -s SERIAL --plan scripts/playback-matrix/plan.json --section real

#    Then uninstall it, and revoke its session on the owner's server: uninstalling deletes the token on the device,
#    but the server keeps the session until its device entry is removed (Dashboard > Devices, "StationBreak").
adb -s SERIAL uninstall tv.stationbreak.app.matrix

# 6. Render (exits 1 and prints nothing if any value could leak a path, ID, address or key)
python3 -I scripts/playback-matrix/render.py scripts/playback-matrix/results/*.jsonl > docs/compatibility/playback-matrix.md
```

The throwaway server's account has "play default audio track" **on**, which the rows for audio the device cannot play
assume: with it off the server transcodes that audio (DTS on the Insignia, #1470). To see both,
set `PLAYBACK_MATRIX_PLAY_DEFAULT_AUDIO=false` for `temp-server.sh up` and pass `--account-audio on|off` to
`run.py run` to say which one the run used; the results file name and the rendered section carry it, so the two runs
sit side by side.

`192.0.2.10` and `SERIAL` stand for the laptop's own LAN address and the device's `adb devices` serial. Nothing here
records an address. `run.py` waits for each run's `DONE` for items x 60 s + 60 s, and exits non-zero (saying how many
`RESULT` lines arrived) if it does not come. Use `--dry-run` with `temp-server.sh` to see its steps without running them.

## Fast path: set the device up without the onboarding screens

`BenchSetupActivity` is a second benchmark-only, exported activity. Like `PlaybackTestActivity` it does nothing unless
USB debugging is on, and it is in no debug or release build (`BackupRulesTest` checks). It signs the app in with Quick
Connect and accepts the library picker's defaults (every library except home videos), so a device is ready in seconds.

```
# The server address comes from the environment, never from a file in the repo. It must start with https:// or
# http:// (the scheme is never guessed). Prefer the variable to --server, which lands in shell history and in the
# process list.
export SB_MATRIX_SERVER=https://media.example.invalid     # your own server's address
python3 -I scripts/playback-matrix/run.py setup -s SERIAL
#   prints "Quick Connect code: NNNNNN": approve it in a signed-in Jellyfin client (its Quick Connect page)
#   exits 0 on "SETUP OK", non-zero on "SETUP ERROR <reason>" or after 480 s without an answer

# Optional: have the signed-in app choose the real items itself (replaces the hand-written "real" list in
# items.local.json; the synthetic list there stays). Prints the slots no item fitted.
python3 -I scripts/playback-matrix/run.py pick -s SERIAL --seed 1 [--sample 150]
python3 -I scripts/playback-matrix/run.py plan --seed 1 --items scripts/playback-matrix/items.local.json --out scripts/playback-matrix/plan.json

python3 -I scripts/playback-matrix/run.py run -s SERIAL --plan scripts/playback-matrix/plan.json --section real

python3 -I scripts/playback-matrix/run.py signout -s SERIAL [--force]
#   exits 0 on "SIGNOUT OK revoked" or "SIGNOUT OK not-revoked", non-zero on "SIGNOUT ERROR <reason>"
```

- `pick` samples windows of every library at seeded offsets, asks the server how each of `--sample` items would play,
  and fills ten slots from that: HEVC with TrueHD (its TrueHD track as the audio override), H.264 with stereo AAC,
  H.264 with AC3 or E-AC3, DTS, HEVC 1080p, HEVC 4K, a text subtitle, an image subtitle, an old container or codec,
  and a film over two hours. A slot nothing fits is printed (`no item fitted: ...`) and left out; a larger `--sample`
  or another `--seed` looks wider. The same seed over the same library repeats the picks. The IDs reach only
  `items.local.json` (mode 0600, gitignored) and the device's log; it plays nothing and changes nothing on the server.
- Both activities demand the `DUMP` permission, which the shell behind `adb shell am start` holds and ordinary apps
  cannot get, on top of the USB-debugging check.
- Only one `setup` or `signout` runs at a time; a second gets `busy`. Before it starts, `run.py` runs
  `am force-stop` on the benchmark package, so an activity still waiting from an earlier `setup` cannot answer the new
  one (it used to: `SETUP ERROR qc-expired`).
- If the device's `logcat` stream ends before the answer (adb can drop it with `read: unexpected EOF!`), `run.py` does
  not take that for the answer: it attaches again, with the same `--pid` scope, and keeps waiting until the app's
  answer arrives or the timeout passes. Lines the earlier attach already delivered are skipped on the re-read, so
  nothing is counted twice. `run` waits for its `DONE` line the same way.
- `setup` never replaces a session: with any session stored (even without a server record) it stops with
  `already-signed-in`, and with a secret store it cannot read it stops with `store-unreadable`. A stale session that
  blocks setup is removed with `signout --force`. An explicit `http://` address is accepted as typed, but an `http`
  address the app reached only by falling back from `https` is refused (`cleartext`). If the run is cancelled after
  the sign-in (`cancelled`), the token is revoked again. If a step fails after the sign-in
  (the library list, say) it signs out again, so a retry starts clean. Reasons are short codes (`bad-server`,
  `unreachable`, `tls`, `qc-disabled`, `qc-denied`, `qc-expired`, ...); the app logs no address, token, user or library
  name. A server with a self-signed certificate is not handled here (`tls`): trust it in the app's own screens first.
- `signout --force` is for a server that cannot be reached: it clears the stored session on the device and reports
  `SIGNOUT OK not-revoked`, so the token may still be live on the server. Without `--force` an unreachable server is
  `SIGNOUT ERROR unreachable` and nothing is cleared.
- `signout` clears the stored session and asks the server to revoke its token (`POST /Sessions/Logout`), so the token is
  dead on the server and not only deleted on the device. `not-revoked` means the server could not be reached or refused
  the call: the token may still be live. Whether Jellyfin also removes the device entry on that call is not shown by
  this repo's code or tests (they use a stub server), so the entry may still need removing in the dashboard
  (Dashboard > Devices, "StationBreak").

## Safety notes

- **The matrix app stays installed only for a run.** `adb uninstall tv.stationbreak.app.matrix` after each run
  (the exported activity is not worth keeping). After a run against the owner's server, run `run.py signout` first
  (it revokes the token) and check the dashboard for a leftover device entry. Its launcher label is "StationBreak
  benchmark".
- **Docker-published ports bypass the host firewall.** `ufw` and `firewalld` rules do not apply to a port docker
  publishes, so `temp-server.sh` is reachable by everything on the LAN from the moment it is published there. It
  therefore finishes the setup wizard over loopback first, sets a random admin password, and only then publishes on the
  LAN address, which must be a private one (10/8, 172.16/12, 192.168/16, or link-local 169.254/16). Run it on a LAN you
  trust and take it `down` when the run is over.
- The admin token reaches `curl` through a private temporary file, never its arguments, so it is not in the process list.
- `run.py` reads only the benchmark app's own log lines (`logcat --pid`, Android 7.0 and later), and each run's ID carries
  a random part, so another app logging under the same tag cannot add results to a run. It also re-checks a plan file
  before any `adb` call, so an edited plan cannot put anything but IDs and numbers into a shell command on the device.

Synthetic clips all start at 30 s. Real items start at a seeded random point between 10% of the runtime and 30 s before
the end (0 for anything under two minutes or of unknown runtime), so the same seed repeats the same run.
