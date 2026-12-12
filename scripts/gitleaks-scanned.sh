#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
#
# Sourced by scripts/preflight.sh (and its test); defines gitleaks_scanned_check and runs nothing itself.
#
# gitleaks_scanned_check <gitleaks log> <commits in the range>: fails when the range has commits but gitleaks scanned
# none. gitleaks passes a scan that never ran (from a git worktree it logged "not a git repository", scanned 0 commits
# and still exited 0, #328), so a pass alone does not show the commits were read. Run gitleaks with --no-color.
gitleaks_scanned_check() {
  local log="$1" ahead="$2" scanned
  scanned="$(sed -n 's/.*INF \([0-9][0-9]*\) commits\{0,1\} scanned\..*/\1/p' "$log" | tail -n 1)"
  if [ "$ahead" -gt 0 ] && [ "${scanned:-0}" -eq 0 ]; then
    echo "gitleaks scanned ${scanned:-no} commits, but the range has $ahead: the scan did not run." >&2
    return 1
  fi
}
