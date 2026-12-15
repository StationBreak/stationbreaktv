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
mkdir -p app/src/amazon app/src/benchmark app/src/testBenchmark core/ui/src core/model/src core/domain/src app/src build-logic/convention docs gradle
echo 'plugins { id("stationbreak.android-lib") }' >core/ui/build.gradle.kts
echo 'plugins { id("stationbreak.kmp-lib") }' >core/model/build.gradle.kts
echo 'plugins { id("stationbreak.jvm-lib") }' >core/domain/build.gradle.kts
echo 'plugins { id("stationbreak.android-app") }' >app/build.gradle.kts
echo 'plugins {}' >build.gradle.kts
echo 'plugins {}' >build-logic/convention/build.gradle.kts
for f in core/ui/src/A.kt core/model/src/B.kt core/domain/src/C.kt app/src/D.kt app/src/amazon/G.kt app/src/benchmark/H.kt app/src/testBenchmark/I.kt build-logic/convention/E.kt docs/F.md; do echo x >"$f"; done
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
app_github=":app:detektGithubDebug :app:detektGithubDebugUnitTest :app:testGithubDebugUnitTest"
app_amazon=":app:detektAmazonDebug :app:detektAmazonDebugUnitTest :app:testAmazonDebugUnitTest"

# <description> <expected output> <paths...>: the printed task list must equal the expected one.
expect_tasks() {
  local desc="$1" want="$2" rc=1 out
  shift 2
  out="$(tasks_after "$@")"
  if [ "$out" = "$want" ]; then rc=0; else echo "  got: $out"; fi
  check "$desc" "$rc"
}

expect_tasks tasks_for_android_lib_change \
  "spotlessCheck $spotless :core:ui:detektDebug :core:ui:detektDebugUnitTest :core:ui:testDebugUnitTest" core/ui/src/A.kt
expect_tasks tasks_for_kmp_change \
  "spotlessCheck $spotless :core:model:jvmTest :core:model:detekt :core:model:detektMainJvm :core:model:detektTestJvm" core/model/src/B.kt
expect_tasks tasks_for_app_change_is_github_only "spotlessCheck $spotless $app_github" app/src/D.kt
expect_tasks tasks_for_amazon_flavor_change "spotlessCheck $spotless $app_github $app_amazon" app/src/amazon/G.kt
app_benchmark=":app:detektGithubBenchmark :app:detektGithubBenchmarkUnitTest"
expect_tasks tasks_for_benchmark_source_change "spotlessCheck $spotless $app_github $app_benchmark" app/src/benchmark/H.kt
expect_tasks tasks_for_benchmark_test_change "spotlessCheck $spotless $app_github $app_benchmark" app/src/testBenchmark/I.kt
expect_tasks tasks_for_non_ascii_path_maps_to_its_module \
  "spotlessCheck $spotless :core:ui:detektDebug :core:ui:detektDebugUnitTest :core:ui:testDebugUnitTest" "$(printf 'core/ui/src/caf\303\251.kt')"
expect_tasks docs_only_has_no_gradle_tasks "" docs/F.md
expect_tasks build_logic_change_runs_spotless_only "spotlessCheck $spotless" build-logic/convention/E.kt

out="$(tasks_after core/domain/src/C.kt app/src/D.kt core/model/src/B.kt)"
rc=1
if [ "$(wc -l <<<"$out")" -eq 1 ] \
  && [[ "$out" == *":core:domain:detekt :core:domain:test"* ]] \
  && [[ "$out" == *"$app_github"* ]] \
  && [[ "$out" == *":core:model:jvmTest :core:model:detekt"* ]]; then rc=0; else echo "  got: $out"; fi
check "tasks_for_two_modules_one_invocation" "$rc"

if [ "$failures" -ne 0 ]; then echo "$failures check(s) failed"; exit 1; fi
