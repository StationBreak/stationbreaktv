#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
#
# Tests scripts/check-set-styling.sh: a new use fails, an allowlisted file and a test file pass.
set -euo pipefail

here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
failures=0

check() { # <description> <condition exit status>
  if [ "$2" -eq 0 ]; then echo "ok   $1"; else echo "FAIL $1"; failures=$((failures + 1)); fi
}

cd "$work"
git init -q .
mkdir -p config m/src/main m/src/test
printf '# none\nm/src/main/Old.kt\n' >config/set-styling-allowlist.txt
echo 'val x = FocusStyle.ring' >m/src/main/Old.kt
echo 'val y = SetFocusStyle.ring' >m/src/main/Fine.kt
echo 'val z = FocusStyle.ring' >m/src/test/T.kt
git add -A
rc=0
"$here/check-set-styling.sh" "$work" 2>/dev/null || rc=$?
check "an allowlisted file, a Set symbol and a test file pass" "$rc"

echo 'val w = panelFocus(true)' >m/src/main/New.kt
git add -A
rc=0
"$here/check-set-styling.sh" "$work" 2>/dev/null || rc=$?
check "a new legacy use fails" "$([ "$rc" -eq 1 ] && echo 0 || echo 1)"

[ "$failures" -eq 0 ]
