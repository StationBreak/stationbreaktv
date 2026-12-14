#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
#
# Tests scripts/gitleaks-scanned.sh: a scan of no commits fails when the range has commits, and passes otherwise.
set -euo pipefail

here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
failures=0

check() { # <description> <condition exit status>
  if [ "$2" -eq 0 ]; then echo "ok   $1"; else echo "FAIL $1"; failures=$((failures + 1)); fi
}

# shellcheck source=scripts/gitleaks-scanned.sh
source "$here/gitleaks-scanned.sh"

# The log of the empty scan from a worktree (#328), as gitleaks 8.30.1 wrote it with --no-color.
cat >"$work/empty.log" <<'LOG'
fatal: not a git repository: /src/main/.git/worktrees/wt
6:07AM ERR [git] fatal: not a git repository: /src/main/.git/worktrees/wt
6:07AM INF 0 commits scanned.
6:07AM INF scanned ~0 bytes (0) in 162ms
6:07AM INF no leaks found
LOG
printf '6:07AM INF 3 commits scanned.\n6:07AM INF no leaks found\n' >"$work/three.log"
printf '6:07AM INF 1 commit scanned.\n' >"$work/one.log"
printf 'fatal: not a git repository\n' >"$work/silent.log"

status=0
gitleaks_scanned_check "$work/empty.log" 2 2>/dev/null || status=$?
[ "$status" -ne 0 ]
check "0 commits scanned with 2 in the range fails" $?

status=0
gitleaks_scanned_check "$work/silent.log" 1 2>/dev/null || status=$?
[ "$status" -ne 0 ]
check "no scan count in the log with 1 in the range fails" $?

status=0
gitleaks_scanned_check "$work/empty.log" 0 || status=$?
check "0 commits scanned with none in the range passes" "$status"

status=0
gitleaks_scanned_check "$work/three.log" 3 || status=$?
check "3 commits scanned passes" "$status"

status=0
gitleaks_scanned_check "$work/one.log" 1 || status=$?
check "1 commit scanned passes" "$status"

if [ "$failures" -ne 0 ]; then
  echo "$failures check(s) failed"
  exit 1
fi
echo "all checks passed"
