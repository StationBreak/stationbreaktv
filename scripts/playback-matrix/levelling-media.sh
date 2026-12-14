#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
#
# Writes the audio fixtures for the volume levelling coverage spike (#1318):
#   levelling-media.sh FFMPEG OUT_DIR
# Stereo and 5.1 clips at ONE source loudness, so the cells of docs/compatibility/levelling-coverage.md compare. Each clip
# is 60 s, named by its format only, in its own folder under OUT_DIR (one movie per clip for a media server). Every
# picture is a generated test pattern and every sound a sine: no title, file or person comes from anywhere.
# How the loudness is made equal: every sounding channel is a 440 Hz sine. Stereo uses 0.1 per channel (-20 dBFS peak);
# 5.1 (LFE silent) has five such channels, which measures 4.65 LU louder under BS.1770, so its channels use 0.1 * 10^(-4.65/20)
# = 0.0585. Target: every clip but the downmix one measures the same integrated loudness, about -20.7 LUFS (ebur128),
# whatever the codec; the test asserts it within 0.5 LU.
# One extra clip, downmix-loud-5.1, is loud (0.5 per channel) with equal energy in L, C and Ls only and silence in the
# other channels, to see what a downmix does to level and peaks.
# Deterministic for a given ffmpeg: fixed sources, one encoder thread, no metadata or timestamps. No network is used.
# A clip whose encoder this ffmpeg lacks is skipped with a note on stderr.
set -euo pipefail

if [ "$#" -ne 2 ]; then
  echo "usage: $0 FFMPEG OUT_DIR" >&2
  exit 2
fi
ffmpeg_bin=$1
out=$2
seconds=60

ff() {
  local target="${!#}"
  set -- "${@:1:$#-1}"
  "$ffmpeg_bin" -nostdin -hide_banner -loglevel error -y "$@" -threads 1 -fflags +bitexact -flags:v +bitexact \
    -flags:a +bitexact -map_metadata -1 "$target"
}

picture="-f lavfi -i testsrc=size=320x240:rate=5:duration=$seconds"
h264="-c:v libx264 -preset ultrafast -pix_fmt yuv420p"
level=0.1
level51=0.0585
loud=0.5

# A sine source: LAYOUT, then one amplitude per channel, in the layout's channel order.
tone() {
  local layout=$1 expr="" a
  shift
  for a in "$@"; do expr+="${expr:+|}$a*sin(2*PI*440*t)"; done
  echo "-f lavfi -i aevalsrc=$expr:channel_layout=$layout:sample_rate=48000:duration=$seconds"
}
stereo=$(tone stereo $level $level)
surround=$(tone 5.1 $level51 $level51 $level51 0 $level51 $level51)
# L, C and Ls (FL, FC, BL) only.
downmix=$(tone 5.1 $loud 0 $loud 0 $loud 0)

# Read the list whole: grep -q closing the pipe early would fail ffmpeg under pipefail.
encoders=$("$ffmpeg_bin" -hide_banner -encoders 2>/dev/null)
have() { grep -q " $1 " <<<"$encoders"; }

# clip NAME EXT SOURCE ENCODER [encoder options...]
clip() {
  local name=$1 ext=$2 src=$3 enc=$4
  shift 4
  if ! have "$enc"; then
    echo "levelling-media: no $enc encoder in this ffmpeg; $name.$ext skipped" >&2
    return 0
  fi
  mkdir -p "$out/$name"
  # shellcheck disable=SC2086
  ff $picture $src $h264 -c:a "$enc" "$@" "$out/$name/$name.$ext"
}

clip aac-stereo mkv "$stereo" aac
clip aac-5.1 mkv "$surround" aac
clip ac3-5.1 mkv "$surround" ac3
clip eac3-5.1 mkv "$surround" eac3
clip dts-5.1 mkv "$surround" dca -strict -2
clip flac-stereo mkv "$stereo" flac
clip downmix-loud-5.1 mkv "$downmix" ac3
