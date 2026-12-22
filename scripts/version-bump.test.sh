#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
#
# Tests for version-bump.sh, in a throwaway repository. Usage: bash scripts/version-bump.test.sh
set -uo pipefail
script="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
failures=0

new_repo() { # <start version>
  rm -rf "$work/r" && mkdir "$work/r" && cd "$work/r" || exit 1
  git init -q -b main .
  git config user.email t@example.com && git config user.name t && git config commit.gpgsign false
  mkdir scripts && cp "$script/version-bump.sh" "$script/release-common.sh" scripts/
  echo "$1" >version.txt
  git add -A && git commit -q -m "chore: start"
}
commit() { echo "$RANDOM$1" >>"f.txt" && git add -A && git commit -q -m "$1" ${2:+-m "$2"}; }
expect() { # <name> <want version, or - for none> <want file>
  local out
  out="$(bash scripts/version-bump.sh 2>&1)"
  local got=$?
  [ "$out" = "${2/#-/}" ] && [ "$(cat version.txt)" = "$3" ] && [ "$got" -eq 0 ] && echo "ok   $1" || {
    echo "FAIL $1: exit $got, out '$out', file '$(cat version.txt)'"
    failures=$((failures + 1))
  }
}

new_repo 1.1.0; commit "fix: a"; expect "fix is PATCH" 1.1.1 1.1.1
new_repo 1.1.0; commit "docs: a"; expect "docs is PATCH" 1.1.1 1.1.1
new_repo 1.1.0; commit "Plain English title"; expect "an untyped commit is PATCH" 1.1.1 1.1.1
new_repo 1.1.5; commit "fix: a"; commit "feat(x): b"; expect "feat is MINOR, PATCH resets" 1.2.0 1.2.0
new_repo 1.1.5; commit "feat!: b"; expect "bang is MAJOR" 2.0.0 2.0.0
new_repo 1.1.5; commit "fix: b" "BREAKING CHANGE: gone"; expect "footer is MAJOR" 2.0.0 2.0.0
new_repo 1.1.5; expect "no commits since the version: nothing" - 1.1.5
new_repo 1.1.5; commit "fix: a"; bash scripts/version-bump.sh >/dev/null; git add -A; git commit -q -m "chore(release): 1.1.6"; expect "nothing after a bump" - 1.1.6
new_repo 1.1.5; commit "fix: a"; bash scripts/version-bump.sh >/dev/null; git add -A; git commit -q -m "chore(release): 1.1.6"; commit "feat: z"; expect "the next merge bumps again" 1.2.0 1.2.0
new_repo 1.1.999; commit "fix: a"; out="$(bash scripts/version-bump.sh 2>&1)"; [ $? -ne 0 ] && [ "$(cat version.txt)" = 1.1.999 ] && echo "ok   refuses PATCH above 999" || { echo "FAIL PATCH limit"; failures=$((failures + 1)); }
new_repo 20.5.0; commit "feat!: z"; out="$(bash scripts/version-bump.sh 2>&1)"; [ $? -ne 0 ] && echo "ok   refuses MAJOR above 20" || { echo "FAIL MAJOR limit"; failures=$((failures + 1)); }

if [ "$failures" -gt 0 ]; then echo "$failures failed"; exit 1; fi
echo "all passed"
