#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
#
# Tests scripts/factory-check: which Gradle tasks a change maps to (factory_check_tasks), without running Gradle.
set -euo pipefail

here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
failures=0

check() { # <description> <condition exit status>
  if [ "$2" -eq 0 ]; then echo "ok   $1"; else echo "FAIL $1"; failures=$((failures + 1)); fi
}

# shellcheck source=scripts/factory-check
source "$here/factory-check"

repo="$work/repo"
mkdir -p "$repo"
cd "$repo"
git init -q .
git config user.email t@example.test
git config user.name t
mkdir -p core/ui/src core/model/src core/domain/src app/src build-logic/convention docs gradle
echo 'plugins { id("stationbreak.android-lib") }' >core/ui/build.gradle.kts
echo 'plugins { id("stationbreak.kmp-lib") }' >core/model/build.gradle.kts
echo 'plugins { id("stationbreak.jvm-lib") }' >core/domain/build.gradle.kts
echo 'plugins { id("stationbreak.android-app") }' >app/build.gradle.kts
echo 'plugins {}' >build.gradle.kts
echo 'plugins {}' >build-logic/convention/build.gradle.kts
for f in core/ui/src/A.kt core/model/src/B.kt core/domain/src/C.kt app/src/D.kt build-logic/convention/E.kt docs/F.md; do echo x >"$f"; done
git add -A
git commit -q -m base
git tag base

# <paths...>: changes each path on a commit on top of the base tag and prints the task list for base..HEAD.
tasks_after() {
  git reset -q --hard base
  local f
  for f in "$@"; do echo changed >>"$f"; done
  git add -A
  git commit -q -m change
  factory_check_tasks HEAD~1 HEAD
}

spotless=":build-logic:convention:spotlessCheck"

out="$(tasks_after core/ui/src/A.kt)"
[ "$out" = "spotlessCheck $spotless :core:ui:detektDebug :core:ui:detektDebugUnitTest :core:ui:testDebugUnitTest" ]
check "tasks_for_android_lib_change" $?

out="$(tasks_after core/model/src/B.kt)"
[ "$out" = "spotlessCheck $spotless :core:model:jvmTest :core:model:detekt :core:model:detektMainJvm :core:model:detektTestJvm" ]
check "tasks_for_kmp_change" $?

out="$(tasks_after core/domain/src/C.kt app/src/D.kt core/model/src/B.kt)"
[ "$(wc -l <<<"$out")" -eq 1 ] \
  && [[ "$out" == *":core:domain:detekt :core:domain:test"* ]] \
  && [[ "$out" == *":app:detektGithubDebug :app:detektGithubDebugUnitTest :app:testGithubDebugUnitTest"* ]] \
  && [[ "$out" == *":core:model:jvmTest"* ]]
check "tasks_for_two_modules_one_invocation" $?

out="$(tasks_after docs/F.md)"
[ -z "$out" ]
check "docs_only_has_no_gradle_tasks" $?

out="$(tasks_after build-logic/convention/E.kt)"
[ "$out" = "spotlessCheck $spotless" ]
check "build_logic_change_runs_spotless_only" $?

[ "$failures" -eq 0 ] || { echo "$failures check(s) failed"; exit 1; }
