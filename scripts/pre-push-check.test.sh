#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
#
# Tests scripts/pre-push-check: which Gradle tasks a change maps to (pre_push_check_tasks) and that the secret scan gates
# the run, without running Gradle or gitleaks.
set -euo pipefail

here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
failures=0

check() { # <description> <condition exit status>
  if [ "$2" -eq 0 ]; then echo "ok   $1"; else echo "FAIL $1"; failures=$((failures + 1)); fi
}

# shellcheck source=scripts/pre-push-check
source "$here/pre-push-check"

repo="$work/repo"
mkdir -p "$repo"
cd "$repo"
git init -q .
git config user.email t@example.test
git config user.name t
mkdir -p app/src/amazon app/src/benchmark core/ui/src core/model/src core/domain/src app/src build-logic/convention docs gradle
echo 'plugins { id("stationbreak.android-lib") }' >core/ui/build.gradle.kts
echo 'plugins { id("stationbreak.kmp-lib") }' >core/model/build.gradle.kts
echo 'plugins { id("stationbreak.jvm-lib"); id("stationbreak.contract-test") }' >core/domain/build.gradle.kts
echo 'plugins { id("stationbreak.android-app") }' >app/build.gradle.kts
echo 'plugins {}' >build.gradle.kts
echo 'plugins {}' >build-logic/convention/build.gradle.kts
mkdir -p app/src/testAmazonRelease app/src/testPlayRelease core/ui/src/contractTest
mkdir -p core/ui/src/androidTest core/domain/src/contractTest app/src/androidTestDebug app/src/play app/src/testRelease
for f in app/src/testAmazonRelease/L.kt app/src/testPlayRelease/M.kt core/ui/src/contractTest/N.kt \
  core/ui/src/androidTest/A.kt core/domain/src/contractTest/C.kt app/src/androidTestDebug/I.kt app/src/play/J.kt \
  app/src/testRelease/K.kt core/ui/src/A.kt core/model/src/B.kt core/domain/src/C.kt app/src/D.kt app/src/amazon/G.kt app/src/benchmark/H.kt build-logic/convention/E.kt docs/F.md; do echo x >"$f"; done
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
  pre_push_check_tasks HEAD~1 HEAD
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
expect_tasks tasks_for_benchmark_source_change \
  "spotlessCheck $spotless $app_github :app:detektGithubBenchmark :app:detektGithubBenchmarkUnitTest" app/src/benchmark/H.kt
expect_tasks tasks_for_non_ascii_path_maps_to_its_module \
  "spotlessCheck $spotless :core:ui:detektDebug :core:ui:detektDebugUnitTest :core:ui:testDebugUnitTest" "$(printf 'core/ui/src/caf\303\251.kt')"
expect_tasks tasks_for_jvm_lib_change \
  "spotlessCheck $spotless :core:domain:detekt :core:domain:detektMain :core:domain:detektTest :core:domain:test" core/domain/src/C.kt
expect_tasks tasks_for_android_test_change_add_its_detekt \
  "spotlessCheck $spotless :core:ui:detektDebug :core:ui:detektDebugUnitTest :core:ui:testDebugUnitTest :core:ui:detektDebugAndroidTest" \
  core/ui/src/androidTest/A.kt
expect_tasks tasks_for_contract_test_change_add_its_detekt \
  "spotlessCheck $spotless :core:domain:detektContractTest :core:domain:detekt :core:domain:detektMain :core:domain:detektTest :core:domain:test" \
  core/domain/src/contractTest/C.kt
expect_tasks tasks_for_app_test_source_sets_add_their_detekt \
  "spotlessCheck $spotless $app_github :app:detektGithubDebugAndroidTest :app:detektPlayDebug :app:detektPlayDebugUnitTest :app:detektGithubReleaseUnitTest" \
  app/src/androidTestDebug/I.kt app/src/play/J.kt app/src/testRelease/K.kt
expect_tasks tasks_for_amazon_release_test_change \
  "spotlessCheck $spotless $app_github $app_amazon :app:detektAmazonReleaseUnitTest" app/src/testAmazonRelease/L.kt
expect_tasks tasks_for_play_release_test_change \
  "spotlessCheck $spotless $app_github :app:detektPlayReleaseUnitTest" app/src/testPlayRelease/M.kt
expect_tasks tasks_for_contract_test_dir_without_the_plugin_adds_nothing \
  "spotlessCheck $spotless :core:ui:detektDebug :core:ui:detektDebugUnitTest :core:ui:testDebugUnitTest" core/ui/src/contractTest/N.kt
expect_tasks docs_only_has_no_gradle_tasks "" docs/F.md
expect_tasks build_logic_change_runs_spotless_only "spotlessCheck $spotless" build-logic/convention/E.kt

out="$(tasks_after core/domain/src/C.kt app/src/D.kt core/model/src/B.kt)"
rc=1
if [ "$(wc -l <<<"$out")" -eq 1 ] \
  && [[ "$out" == *":core:domain:detektTest :core:domain:test"* ]] \
  && [[ "$out" == *"$app_github"* ]] \
  && [[ "$out" == *":core:model:jvmTest :core:model:detekt"* ]]; then rc=0; else echo "  got: $out"; fi
check "tasks_for_two_modules_one_invocation" "$rc"

git reset -q --hard base
rc=1
out="$(pre_push_check_tasks 4b825dc642cb6eb9a060e54bf8d69288fbee4904 HEAD)"
if [[ "$out" == *":core:ui:testDebugUnitTest"* ]]; then rc=0; else echo "  got: $out"; fi
check empty_tree_base_lists_every_module "$rc"

rc=0
if pre_push_check_tasks no-such-rev HEAD >/dev/null 2>&1; then rc=1; fi
check failing_diff_fails "$rc"

# The whole script on a docs-only change, with a stub scan that records its arguments and exits with SCAN_EXIT.
mkdir scripts
cp "$here/pre-push-check" scripts/
printf '#!/bin/sh\necho "$*" >"%s"\nexit "$SCAN_EXIT"\n' "$work/scan.args" >scripts/gitleaks-range.sh
chmod +x scripts/gitleaks-range.sh
echo changed >>docs/F.md
git commit -q -am docs
rc=1
if SCAN_EXIT=0 bash scripts/pre-push-check base HEAD >/dev/null && [ "$(cat "$work/scan.args")" = "base HEAD" ]; then rc=0; fi
check scan_gets_base_and_tip "$rc"
rc=0
if SCAN_EXIT=1 bash scripts/pre-push-check base HEAD >/dev/null; then rc=1; fi
check failing_scan_fails_the_check "$rc"

if [ "$failures" -ne 0 ]; then echo "$failures check(s) failed"; exit 1; fi
