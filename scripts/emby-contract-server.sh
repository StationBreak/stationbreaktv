#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
#
# Starts a throwaway Emby server for the Emby contract job (#1355) and prints nothing secret. A fresh config on every
# run, one ffmpeg-generated clip as the only media, no Emby Connect and no Premiere key, port 8096 on loopback only.
# The image is pulled from Docker Hub at the pinned digest and is never cached, mirrored or uploaded.
#
# Usage: bash scripts/emby-contract-server.sh <image-reference>
# With GITHUB_ENV set it exports EMBY_CONTRACT_URL, EMBY_CONTRACT_USER and EMBY_CONTRACT_PASSWORD (a password made for
# this run and masked in the log). Tear the container down afterwards with `docker rm -f emby-contract`.
set -euo pipefail

if [ "$#" -ne 1 ]; then
  echo "::error::usage: emby-contract-server.sh <image-reference>"
  exit 1
fi
image="$1"
if ! command -v ffmpeg > /dev/null; then
  echo "::error::ffmpeg is needed to make the test clip"
  exit 1
fi
base="http://127.0.0.1:8096"
work="$(mktemp -d)"
user="contract"
password="$(head -c 18 /dev/urandom | base64 | tr -d '/+=')"
echo "::add-mask::${password}"

mkdir -p "${work}/config" "${work}/media/Contract Clip (2026)"
ffmpeg -loglevel error -f lavfi -i "testsrc=duration=3:size=320x180:rate=15" -f lavfi -i "sine=duration=3" \
  -c:v libx264 -pix_fmt yuv420p -c:a aac -shortest "${work}/media/Contract Clip (2026)/Contract Clip (2026).mp4"

docker run -d --name emby-contract -p 127.0.0.1:8096:8096 \
  -v "${work}/config:/config" -v "${work}/media:/media:ro" "${image}" > /dev/null

# The server answers the public info once it is up; a timeout fails the job.
up=""
for _ in $(seq 1 60); do
  if curl -fsS --noproxy '*' "${base}/System/Info/Public" > /dev/null 2>&1; then up=yes; break; fi
  sleep 3
done
if [ -z "${up}" ]; then
  echo "::error::the Emby server did not start within 3 minutes"
  exit 1
fi

json=(-H "Content-Type: application/json")
post() { curl -fsS --noproxy '*' -X POST "$@" > /dev/null; }
# The first-run wizard: language, the first account, done. Nothing here signs in to Emby Connect.
post "${base}/Startup/Configuration" "${json[@]}" -d '{"UICulture":"en-US","MetadataCountryCode":"US","PreferredMetadataLanguage":"en"}'
post "${base}/Startup/User" "${json[@]}" -d "{\"Name\":\"${user}\",\"Password\":\"${password}\"}"
post "${base}/Startup/Complete"

auth='X-Emby-Authorization: Emby Client="StationBreak CI", Device="ci", DeviceId="emby-contract", Version="1"'
token="$(curl -fsS --noproxy '*' -X POST "${base}/Users/AuthenticateByName" "${json[@]}" -H "${auth}" \
  -d "{\"Username\":\"${user}\",\"Pw\":\"${password}\"}" | python3 -c 'import json,sys; print(json.load(sys.stdin)["AccessToken"])')"
echo "::add-mask::${token}"

# One movie library on the generated clip, then wait for the scan to find it.
post "${base}/Library/VirtualFolders?name=Movies&collectionType=movies&refreshLibrary=true" "${json[@]}" \
  -H "X-Emby-Token: ${token}" -d '{"LibraryOptions":{"PathInfos":[{"Path":"/media"}]}}'
found=""
for _ in $(seq 1 40); do
  count="$(curl -fsS --noproxy '*' -H "X-Emby-Token: ${token}" "${base}/Items?Recursive=true&IncludeItemTypes=Movie&Limit=1" \
    | python3 -c 'import json,sys; print(json.load(sys.stdin)["TotalRecordCount"])')"
  if [ "${count}" -ge 1 ]; then found=yes; break; fi
  sleep 3
done
if [ -z "${found}" ]; then
  echo "::error::the generated clip was not scanned into the library within 2 minutes"
  exit 1
fi
# Revoke the setup token; the suite signs in for itself.
curl -fsS --noproxy '*' -X POST "${base}/Sessions/Logout" -H "X-Emby-Token: ${token}" > /dev/null || true

if [ -n "${GITHUB_ENV:-}" ]; then
  {
    echo "EMBY_CONTRACT_URL=${base}"
    echo "EMBY_CONTRACT_USER=${user}"
    echo "EMBY_CONTRACT_PASSWORD=${password}"
  } >> "${GITHUB_ENV}"
fi
echo "Emby is up with one movie library."
