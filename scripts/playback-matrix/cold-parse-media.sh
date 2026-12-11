#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
#
# Writes the media for the cold first-tune measurements (#1324, docs/compatibility/cold-first-tune.md section 6):
#   cold-parse-media.sh FFMPEG OUT_DIR [short]
# Files in OUT_DIR (an existing file is kept, so a rerun only fills gaps):
#   faststart-2h.mp4  H.264 + one AAC track, 2 h at 24 fps, moov at the start (-movflags +faststart)
#   moovend-2h.mp4    the same content, moov at the end (the muxer's default); the other forms are remuxed from it
#   control-2h.mkv    the same content as Matroska (no per-sample table), the control
#   fourtrack.mp4     H.264 + three AAC tracks, 95 min at 24 fps, moov at the end: about 0.9 of Mp4HeaderCost's budget on a
#                     192 MiB heap (938 k estimated samples against 1 048 k)
#   floor-10s.mp4     the same as faststart-2h.mp4 but 10 s, the floor (moov at the start)
# With the word "short" only floor-10s.mp4 (moov at the start) and floor-10s-moovend.mp4 are written (the test uses it).
# Cheap on purpose: 160x90 testsrc2, ultrafast, a few kbit/s, so a 2 h file is a few tens of MB and takes a minute or so.
# Every picture is a generated pattern and every sound a sine; no title, file or person comes from anywhere.
# Deterministic for a given ffmpeg: fixed sources, one encoder thread, no metadata or timestamps. No network is used.
set -euo pipefail

if [ "$#" -lt 2 ] || [ "$#" -gt 3 ] || { [ "$#" -eq 3 ] && [ "$3" != short ]; }; then
  echo "usage: $0 FFMPEG OUT_DIR [short]" >&2
  exit 2
fi
ffmpeg_bin=$1
out=$2
short=${3:-}
if ! command -v "$ffmpeg_bin" >/dev/null 2>&1; then
  echo "cold-parse-media: ffmpeg not found ($ffmpeg_bin); install it or pass its path as the first argument" >&2
  exit 1
fi
mkdir -p "$out"

bitexact=(-threads 1 -fflags +bitexact -flags:v +bitexact -flags:a +bitexact -map_metadata -1)

# encode FILE SECONDS AUDIO_TRACKS FORMAT [muxer options...]: skips a file that exists; writes a temp name, then renames.
encode() {
  local file="$out/$1" seconds=$2 tracks=$3 format=$4 n
  shift 4
  [ -e "$file" ] && return 0
  local args=(-f lavfi -i "testsrc2=size=160x90:rate=24:duration=$seconds")
  for ((n = 0; n < tracks; n++)); do
    args+=(-f lavfi -i "sine=frequency=$((440 * (n + 1))):sample_rate=48000:duration=$seconds")
  done
  args+=(-map 0:v)
  for ((n = 1; n <= tracks; n++)); do args+=(-map "$n:a"); done
  "$ffmpeg_bin" -nostdin -hide_banner -loglevel error -y "${args[@]}" \
    -c:v libx264 -preset ultrafast -pix_fmt yuv420p -g 48 -b:v 20k -c:a aac -b:a 16k -ac 1 \
    "${bitexact[@]}" "$@" -f "$format" "$file.part"
  mv "$file.part" "$file"
}

# remux FROM TO FORMAT [muxer options...]: the same samples in another container, so the forms hold identical content.
remux() {
  local to="$out/$2" format=$3
  local from="$out/$1"
  shift 3
  [ -e "$to" ] && return 0
  "$ffmpeg_bin" -nostdin -hide_banner -loglevel error -y -i "$from" -map 0 -c copy "${bitexact[@]}" "$@" -f "$format" "$to.part"
  mv "$to.part" "$to"
}

encode floor-10s-moovend.mp4 10 1 mp4
remux floor-10s-moovend.mp4 floor-10s.mp4 mp4 -movflags +faststart
[ "$short" = short ] && exit 0
encode moovend-2h.mp4 7200 1 mp4
remux moovend-2h.mp4 faststart-2h.mp4 mp4 -movflags +faststart
remux moovend-2h.mp4 control-2h.mkv matroska
encode fourtrack.mp4 5700 3 mp4
