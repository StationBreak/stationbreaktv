#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
#
# The version bump that runs after merges to main (.github/workflows/version-bump.yml). version.txt holds main's
# version, MAJOR.MINOR.PATCH. The commits after the last one that changed version.txt (merges skipped) set the bump,
# by Conventional Commit type, as in release-version.sh:
#   - a breaking change (a `!` after the type or scope, or a `BREAKING CHANGE:` footer): MAJOR + 1,
#   - otherwise any `feat`: MINOR + 1, PATCH 0,
#   - otherwise any commit: PATCH + 1.
# One bump covers every merge since the last bump, so two quick merges still raise the version. Writes version.txt and
# prints the new version; with no commits since the last bump it changes nothing and prints nothing.
#
# Usage: scripts/version-bump.sh          (from the repository root, on the branch to bump)
#
# Commit text is untrusted: only counts and the new version are printed.
set -euo pipefail

# shellcheck source=scripts/release-common.sh
source "$(dirname "${BASH_SOURCE[0]}")/release-common.sh"

file=version.txt
[ -f "$file" ] || { echo "version-bump.sh: no $file" >&2; exit 1; }
current="$(tr -d '[:space:]' <"$file")"
if ! [[ "$current" =~ ^(0|[1-9][0-9]*)\.(0|[1-9][0-9]{0,2})\.(0|[1-9][0-9]{0,2})$ ]]; then
  echo "version-bump.sh: $file does not hold MAJOR.MINOR.PATCH" >&2
  exit 1
fi
major=$((BASH_REMATCH[1])) minor=$((BASH_REMATCH[2])) patch=$((BASH_REMATCH[3]))

if [ "$(git rev-parse --is-shallow-repository)" = true ]; then
  echo "version-bump.sh: this is a shallow clone; fetch the full history first" >&2
  exit 1
fi
last="$(git log -1 --format=%H -- "$file")"
shas="$(git rev-list --no-merges "$last..HEAD")"

breaking=0 features=0 others=0
while IFS= read -r full; do
  [ -n "$full" ] || continue
  subject="$(git log -1 --format=%s "$full")"
  body="$(git log -1 --format=%b "$full")"
  type="" bang=""
  if [[ "$subject" =~ $subject_re ]]; then
    type="${BASH_REMATCH[1],,}"
    bang="${BASH_REMATCH[4]}"
  fi
  if [ -n "$bang" ] || [[ "$body" =~ $footer_re ]]; then
    breaking=$((breaking + 1))
  elif [ "$type" = feat ]; then
    features=$((features + 1))
  else
    others=$((others + 1))
  fi
done <<<"$shas"

if [ "$breaking" -gt 0 ]; then
  major=$((major + 1)) minor=0 patch=0
elif [ "$features" -gt 0 ]; then
  minor=$((minor + 1)) patch=0
elif [ "$others" -gt 0 ]; then
  patch=$((patch + 1))
else
  exit 0
fi
# ReleaseVersion's limits: MINOR and PATCH 0 to 999, MAJOR 20 or below. Refuse rather than write a version no tag can have.
if [ "$major" -gt 20 ] || [ "$minor" -gt 999 ] || [ "$patch" -gt 999 ]; then
  echo "version-bump.sh: $major.$minor.$patch is above the version limits (ADR-0011 amendment, 2026-12-22); decide the next MAJOR or MINOR by hand and edit version.txt in a PR" >&2
  exit 1
fi
printf '%s.%s.%s\n' "$major" "$minor" "$patch" >"$file"
echo "$major.$minor.$patch"
