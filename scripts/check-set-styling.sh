#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
#
# "The set" styling guard (#2009): fails when a main source file outside config/set-styling-allowlist.txt uses a legacy
# look symbol (LocalPanelColors, panelFocus, drawnFocus, FocusStyle, KeyHintRow). The allowlist lists the files that
# still do and only shrinks. Run from inside the repo:
#   scripts/check-set-styling.sh [repo-root]
set -euo pipefail

root="${1:-$(git rev-parse --show-toplevel)}"
cd "$root"
allowlist="config/set-styling-allowlist.txt"
symbols='LocalPanelColors|panelFocus|drawnFocus|FocusStyle|KeyHintRow'

status=0
while IFS= read -r file; do
  case "$file" in
    */src/main/*) ;;
    *) continue ;;
  esac
  if grep -qxF "$file" "$allowlist" 2>/dev/null; then continue; fi
  if grep -qwE "$symbols" "$file"; then
    echo "legacy look symbol in $file (use the Set look, or the allowlist only for a file that already had it)" >&2
    status=1
  fi
done < <(git ls-files '*.kt')
exit "$status"
