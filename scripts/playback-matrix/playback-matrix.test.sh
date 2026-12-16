#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
#
# Tests the playback matrix tooling (spec 13): the Python unit tests of run.py and render.py, and temp-server.sh's
# argument handling, --dry-run and ownership checks. temp-server.sh runs against a stub `docker` that only records its
# arguments, so nothing here starts a container, contacts a host or needs a device.
set -uo pipefail

here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
failures=0

check() { # <description> <condition exit status>
  if [ "$2" -eq 0 ]; then echo "ok   $1"; else echo "FAIL $1"; failures=$((failures + 1)); fi
}

# The unit tests. -I keeps the current directory and the user's site out of the interpreter's path; discover adds the
# start directory itself.
python3 -I -m unittest discover -s "$here" -p '*_test.py'
check "python unit tests (run.py, render.py)" $?

# A stub docker: logs every call, answers `inspect` with $STUB_LABEL and `ps -a` with $STUB_PS.
mkdir -p "$work/bin"
cat >"$work/bin/docker" <<'STUB'
#!/usr/bin/env bash
echo "$*" >>"$STUB_LOG"
case "$1 $2" in
  "ps -a") printf '%s' "${STUB_PS:-}" ;;
  "container inspect" | "volume inspect") printf '%s' "${STUB_LABEL:-}" ;;
esac
exit 0
STUB
chmod +x "$work/bin/docker"
export STUB_LOG="$work/docker.log"
server="$here/temp-server.sh"

run_server() { # <args...>: output in $work/out, status in $status
  : >"$STUB_LOG"
  status=0
  PATH="$work/bin:$PATH" bash "$server" "$@" >"$work/out" 2>&1 || status=$?
}

run_server --dry-run up 10.1.2.3
check "dry-run up succeeds" "$status"
grep -q 'ghcr.io/jellyfin/jellyfin@sha256:c3efa69a22f2691fc88d6bb035e87a8560e395a6047f062fb381c61c3185e8f5' "$work/out"
check "dry-run up names the pinned image digest" $?
grep -q 'stationbreak-playback-matrix' "$work/out"
check "dry-run up names the unique container" $?
grep -q '10.1.2.3' "$work/out"
check "dry-run up binds to the address it was given" $?
grep -qi 'synthetic-media.sh' "$work/out" && grep -q 'Formats' "$work/out" && grep -q 'items.local.json' "$work/out"
check "dry-run up lists the media, library and items-file steps" $?
[ ! -s "$STUB_LOG" ]
check "dry-run up calls docker never" $?

PLAYBACK_MATRIX_PLAY_DEFAULT_AUDIO=maybe run_server --dry-run up 10.1.2.3
[ "$status" -eq 2 ] && grep -q 'must be true or false' "$work/out"
check "the play-default-audio setting must be true or false" $?
PLAYBACK_MATRIX_PLAY_DEFAULT_AUDIO=false run_server --dry-run up 10.1.2.3
check "the play-default-audio setting can be turned off" "$status"

PLAYBACK_MATRIX_BIND=10.9.8.7 run_server --dry-run up
check "the bind address can come from PLAYBACK_MATRIX_BIND" "$status"
grep -q '10.9.8.7' "$work/out"
check "the environment address is the one used" $?

run_server up
[ "$status" -eq 2 ]
check "up without a bind address is a usage error" $?
run_server --dry-run up 0.0.0.0
[ "$status" -eq 2 ]
check "up refuses every interface (0.0.0.0)" $?
run_server --dry-run up 127.0.0.1
[ "$status" -eq 2 ]
check "up refuses loopback, which the device cannot reach" $?
run_server --dry-run up 'not-an-address'
[ "$status" -eq 2 ]
check "up refuses a bind that is not an IPv4 address" $?

for bad in 8.8.8.8 100.64.1.1 172.15.0.1 172.32.0.1 192.169.1.1 169.253.1.1 11.0.0.1 224.0.0.1; do
  run_server --dry-run up "$bad"
  [ "$status" -eq 2 ]
  check "up refuses a bind outside private ranges ($bad)" $?
done
for good in 10.0.0.1 172.16.0.1 172.31.255.254 192.168.0.9 169.254.1.1; do
  run_server --dry-run up "$good"
  check "up accepts a private bind ($good)" "$status"
done

run_server --dry-run up 10.1.2.3
grep -q -- '-p 127.0.0.1::8096' "$work/out"
check "dry-run up starts the server on loopback only, before the wizard" $?
grep -q 'recreate the container' "$work/out"
check "dry-run up publishes on the LAN address only after the setup" $?

STUB_PS='stationbreak-playback-matrix' run_server up 10.1.2.3
[ "$status" -ne 0 ] && ! grep -q '^run' "$STUB_LOG"
check "up refuses to start over an existing container" $?

# A whole `up` against stubs: curl logs its arguments and answers from the URL; docker answers port, ls and ps.
cat >"$work/bin/curl" <<'STUB'
#!/usr/bin/env bash
echo "$*" >>"$STUB_CURL_LOG"
url=${!#}
while [ "$#" -gt 1 ]; do
  [ "$1" = --config ] && cat "$2" >>"$STUB_CFG_LOG"
  shift
done
cat >/dev/null
case "$url" in
  *AuthenticateByName) echo '{"AccessToken":"tok123secret"}' ;;
  *Users/Me) echo '{"Id":"u1"}' ;;
  *Users/u1) echo '{"Configuration":{}}' ;;
  *Items*) echo '{"Items":[{"Id":"i1","Path":"/media/formats/clip/a.mkv","RunTimeTicks":600000000,"MediaSources":[{}]}]}' ;;
  *) echo '{}' ;;
esac
STUB
chmod +x "$work/bin/curl"
cat >"$work/bin/docker" <<'STUB'
#!/usr/bin/env bash
echo "$*" >>"$STUB_LOG"
case "$1 $2" in
  "ps -a") printf '%s' "${STUB_PS:-}" ;;
  "container inspect" | "volume inspect") printf '%s' "${STUB_LABEL:-}" ;;
esac
case "$1" in
  port) echo "127.0.0.1:41234" ;;
  exec) [ "$3" = ls ] && echo clip ;;
esac
exit 0
STUB
export STUB_CURL_LOG="$work/curl.log" STUB_CFG_LOG="$work/cfg.log"
mkdir -p "$work/copy"
cp "$server" "$here/synthetic-media.sh" "$work/copy/"
: >"$STUB_LOG"
status=0
PATH="$work/bin:$PATH" bash "$work/copy/temp-server.sh" up 10.1.2.3 >"$work/out" 2>&1 || status=$?
check "a full up against stubs succeeds" "$status"
! grep -q 'tok123secret' "$STUB_CURL_LOG" && grep -q -- '--config' "$STUB_CURL_LOG"
check "the admin token never appears in curl's arguments" $?
grep -q 'Token=.*tok123secret' "$STUB_CFG_LOG"
check "the token still reaches curl, in its config file" $?
! grep -q -i 'authorization' "$STUB_CURL_LOG"
check "no Authorization header is passed on curl's command line" $?
grep -q 'http://127.0.0.1:41234/Startup/User' "$STUB_CURL_LOG"
check "the wizard is completed over loopback" $?
[ "$(grep -c '^run ' "$STUB_LOG")" -eq 2 ] && grep '^run ' "$STUB_LOG" | head -n 1 | grep -q -- '-p 127.0.0.1::8096' &&
  grep '^run ' "$STUB_LOG" | tail -n 1 | grep -q -- '-p 10.1.2.3:8096:8096'
check "the container runs on loopback first and is recreated on the LAN address" $?
last_run=$(grep -n '^run ' "$STUB_LOG" | tail -n 1 | cut -d: -f1)
[ "$last_run" -gt "$(grep -n '^rm ' "$STUB_LOG" | head -n 1 | cut -d: -f1)" ]
check "the LAN publish comes after the old container is removed" $?
[ -s "$work/copy/items.local.json" ] && [ "$(stat -c %a "$work/copy/items.local.json")" = 600 ]
check "items.local.json is written, mode 0600" $?
[ "$(find "$work/copy" -name 'items.local.json*' | wc -l)" -eq 1 ]
check "no temporary items file is left behind" $?
secret=$(sed -n 's/^Password[^:]*: //p' "$work/out")
[ -n "$secret" ] && ! grep -rqF -- "$secret" "$work/copy" "$STUB_CURL_LOG"
check "the admin password is printed and written nowhere" $?

run_server --dry-run down
check "dry-run down succeeds" "$status"
grep -q 'rm -f -v stationbreak-playback-matrix' "$work/out" && grep -q 'volume rm' "$work/out"
check "dry-run down removes the container and its volume" $?

STUB_PS=stationbreak-playback-matrix STUB_LABEL='' run_server down
[ "$status" -ne 0 ] && ! grep -q ' rm ' "$STUB_LOG"
check "down refuses a container it did not create" $?
STUB_PS=stationbreak-playback-matrix STUB_LABEL=1 run_server down
[ "$status" -eq 0 ] && grep -q 'rm -f -v stationbreak-playback-matrix' "$STUB_LOG" && grep -q 'volume rm' "$STUB_LOG"
check "down removes a container it created, with its volume" $?

! grep -nE '192\.168\.|(^|[^0-9])10\.[0-9]+\.[0-9]+\.[0-9]+|172\.(1[6-9]|2[0-9]|3[01])\.' "$server" >/dev/null
check "temp-server.sh hard-codes no private address" $?

# The ignore file keeps IDs and raw results off git.
ignored=0
for name in items.local.json items.local.json.AbC123 plan.json results/x.jsonl; do
  (cd "$here" && git check-ignore -q "$name") || ignored=1
done
check "items, plans and results are gitignored" "$ignored"

# (That this tooling never passes the device-proof instrumentation argument is checked by preflight's device-proof guard.)

# levelling-media.sh (#1318): needs an ffmpeg, so it skips without one. Every clip but the downmix one must measure the
# same integrated loudness (within 0.5 LU of the stereo clips, lossy codecs included), and the downmix clip must be loud.
levelling="$here/levelling-media.sh"
if command -v ffmpeg >/dev/null 2>&1; then
  media="$work/levelling"
  bash "$levelling" ffmpeg "$media" 2>"$work/levelling.err"
  check "levelling-media.sh writes its clips" $?
  lufs() { ffmpeg -nostdin -hide_banner -i "$1" -vn -af ebur128 -f null - 2>&1 | awk '/^ +I:/ { v = $2 } END { print v }'; }
  within() { awk -v a="$1" -v b="$2" 'BEGIN { d = a - b; exit !(d < 0.5 && d > -0.5) }'; }
  skipped() { grep -qF -- " $1.mkv skipped" "${2:-$work/levelling.err}"; }
  # The anchoring: "ac3-5.1" is a suffix of "eac3-5.1", so a missing eac3 encoder must not skip the ac3 check.
  printf 'x: no eac3 encoder in this ffmpeg; eac3-5.1.mkv skipped\n' >"$work/anchor.err"
  skipped eac3-5.1 "$work/anchor.err" && ! skipped ac3-5.1 "$work/anchor.err"
  check "a skipped eac3 clip does not read as a skipped ac3 clip" $?
  refst=""
  skipped flac-stereo || refst=$(lufs "$media/flac-stereo/flac-stereo.mkv")
  if [ -z "$refst" ]; then
    echo "skip levelling loudness checks (no flac encoder)"
  else
    for name in aac-5.1 ac3-5.1 eac3-5.1 dts-5.1; do
      if skipped "$name"; then echo "skip $name (no encoder)"; continue; fi
      v=$(lufs "$media/$name/$name.mkv")
      within "$v" "$refst"
      check "$name is at the stereo source loudness ($v LUFS, stereo $refst)" $?
    done
    if ! skipped aac-stereo && ! skipped flac-stereo; then
      within "$(lufs "$media/aac-stereo/aac-stereo.mkv")" "$refst"
      check "aac and flac stereo are at one source loudness" $?
    fi
    if ! skipped downmix-loud-5.1; then
      awk -v v="$(lufs "$media/downmix-loud-5.1/downmix-loud-5.1.mkv")" 'BEGIN { exit !(v > -10) }'
      check "the downmix clip is loud" $?
    fi
    [ -z "$(find "$media" -mindepth 1 -maxdepth 1 -type d | grep -v -E '/(aac|ac3|eac3|dts|flac|downmix)-')" ]
    check "each clip folder is named by format only" $?
  fi
else
  echo "skip levelling-media.sh (no ffmpeg)"
fi

# cold-parse-media.sh (#1324): needs an ffmpeg, so it skips without one. Only the short clips are made here (the 2 h files
# take minutes). The faststart clip must have its moov before its mdat and the default one after it, a box walk of the
# top level; a rerun must keep the files, and a missing ffmpeg must stop with a message.
coldparse="$here/cold-parse-media.sh"
bash "$coldparse" /nonexistent/ffmpeg "$work/none" 2>"$work/cold.err"
[ $? -eq 1 ] && grep -q 'ffmpeg not found' "$work/cold.err"
check "cold-parse-media.sh refuses to run without ffmpeg" $?
if command -v ffmpeg >/dev/null 2>&1; then
  media="$work/coldparse"
  bash "$coldparse" ffmpeg "$media" short
  check "cold-parse-media.sh writes the short clips" $?
  boxes() { python3 -I -c '
import struct, sys
data = open(sys.argv[1], "rb").read()
pos, names = 0, []
while pos + 8 <= len(data):
    size, name = struct.unpack(">I4s", data[pos:pos + 8])
    names.append(name.decode("latin-1"))
    pos += size if size > 1 else len(data)
print(" ".join(names))' "$1"; }
  case "$(boxes "$media/floor-10s.mp4")" in *moov*mdat*) ok=0 ;; *) ok=1 ;; esac
  check "the faststart clip has moov before mdat" "$ok"
  case "$(boxes "$media/floor-10s-moovend.mp4")" in *mdat*moov*) ok=0 ;; *) ok=1 ;; esac
  check "the default clip has moov after mdat" "$ok"
  before=$(cksum <"$media/floor-10s.mp4")
  bash "$coldparse" ffmpeg "$media" short
  [ "$before" = "$(cksum <"$media/floor-10s.mp4")" ]
  check "cold-parse-media.sh is idempotent" $?
else
  echo "skip cold-parse-media.sh clips (no ffmpeg)"
fi

if command -v shellcheck >/dev/null 2>&1; then
  shellcheck "$server" "$here/playback-matrix.test.sh" "$here/synthetic-media.sh" "$levelling" "$coldparse"
  check "shellcheck is clean" $?
else
  echo "skip shellcheck (not installed)"
fi

if [ "$failures" -ne 0 ]; then
  echo "$failures check(s) failed"
  exit 1
fi
echo "all checks passed"
