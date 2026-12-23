#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
#
# Decides whether a pull request gets an automatic review (pr-review.yml) and gathers what the reviewer reads.
#
#   REPO=owner/name PR=123 REVIEWER=app-login FORCE=true|false INPUT=dir OUT=dir pr-review-collect.sh
#
# Run from a checkout of main (CODEOWNERS is read from it). Writes the diff, the pull request and issue texts and the
# held paths to INPUT, and OUT/meta.json for pr-review-post.sh. In GITHUB_OUTPUT, `review` says whether Claude runs and
# `post` whether there is something to post. A diff too large to review gets OUT/review.md with a BLOCK here instead.
# Everything read from the pull request is untrusted data: it is only written to files.
set -euo pipefail

: "${REPO:?}" "${PR:?}" "${REVIEWER:?}" "${INPUT:?}" "${OUT:?}" "${GITHUB_OUTPUT:?}"
[[ "$PR" =~ ^[0-9]+$ ]] || { echo "PR must be a number" >&2; exit 2; }
# shellcheck source=review-common.sh
. "$(dirname "$0")/review-common.sh"
max_bytes="${MAX_DIFF_BYTES:-400000}"
mkdir -p "$INPUT" "$OUT"

decide() { # review post
  printf 'review=%s\npost=%s\n' "$1" "$2" >>"$GITHUB_OUTPUT"
}
skip() {
  echo "skip #$PR: $1"
  decide false false
  exit 0
}

pull="$(gh api "repos/$REPO/pulls/$PR")"
head="$(jq -r .head.sha <<<"$pull")"
base="$(jq -r .base.sha <<<"$pull")"
author="$(jq -r .user.login <<<"$pull")"

[ "$(jq -r .state <<<"$pull")" = open ] || skip "not open"
[ "$(jq -r .draft <<<"$pull")" = false ] || skip "a draft"
if [ "$(jq -r .user.type <<<"$pull")" = Bot ] || [[ "$author" == *"[bot]" ]]; then skip "a bot's"; fi

# An outsider costs review quota only after a merged pull request here, or the owner's label.
case "$(jq -r .author_association <<<"$pull")" in
  OWNER | MEMBER | COLLABORATOR) ;;
  *)
    if ! jq -e 'any(.labels[]?; .name == "ok-to-review")' <<<"$pull" >/dev/null; then
      merged="$(gh api -X GET search/issues -f q="repo:$REPO is:pr is:merged author:$author" | jq -r .total_count)"
      [ "$merged" -gt 0 ] || skip "a first-time contributor's, without ok-to-review"
    fi
    ;;
esac

# Never review a change twice, unless asked to by hand.
if [ "${FORCE:-false}" != true ]; then
  reviews="$(reviews_by "$REVIEWER")"
  head_change=""
  while read -r sha _; do
    [ -n "$sha" ] || continue
    [ "$sha" != "$head" ] || skip "this head has a review"
    [ -n "$head_change" ] || head_change="$(change "$head")" || head_change=none
    if [ "$head_change" != none ] && sha_change="$(change "$sha")" && [ "$sha_change" = "$head_change" ]; then
      skip "the same change has a review from before a rebase"
    fi
  done <<<"$reviews"
fi

# The paths that wait for the owner: CLAUDE.md's list and CODEOWNERS (both from main). An entry ending in / is a
# directory.
owned="$(awk '/^[[:space:]]*\// { sub(/^\//, "", $1); print $1 }' .github/CODEOWNERS)"
held="$(gh api --paginate "repos/$REPO/pulls/$PR/files?per_page=100" | jq -cs --arg owned "$owned" '
  (add // []) as $files
  | ([".github/", "renovate.json", "gradle/osv-scanner.toml", ".gitleaks.toml", ".claude/", ".githooks/",
      "scripts/pre-push-check", "scripts/gitleaks-range.sh", "CLAUDE.md"]
     + ($owned | split("\n") | map(select(. != "")))) as $held
  | [$files[] | .filename, (.previous_filename // empty)
     | . as $f | select(any($held[]; . as $h | $f == $h or ($f | startswith($h | rtrimstr("/") + "/"))))]
  | unique
  # GitHub lists 3000 files at most, so a held one could be missing.
  | if ($files | length) >= 3000 then . + ["(3000 or more files changed)"] else . end')"
jq -r '.[] | gsub("[[:cntrl:]]"; "?")' <<<"$held" >"$INPUT/held-paths.txt"
jq -n --arg head "$head" --argjson held "$held" '{head: $head, held: $held}' >"$OUT/meta.json"

# Pinned to both shas, so a push in between cannot change what is reviewed.
too_large=""
if gh api -H 'Accept: application/vnd.github.diff' "repos/$REPO/compare/$base...$head" >"$INPUT/diff.patch" 2>"$INPUT/error"; then
  size="$(wc -c <"$INPUT/diff.patch")"
  [ "$size" -gt 0 ] || { echo "GitHub served an empty diff" >&2; exit 1; }
  [ "$size" -le "$max_bytes" ] || too_large="its diff is $size bytes, over the limit of $max_bytes"
elif grep -qE 'HTTP (406|422)' "$INPUT/error"; then
  too_large="GitHub will not serve its diff"
else
  # Anything else may pass next time: fail, and the status stays pending.
  cat "$INPUT/error" >&2
  exit 1
fi
rm "$INPUT/error"
if [ -n "$too_large" ]; then
  printf 'Too large to review automatically: %s. It needs a review by hand.\n\nVERDICT: BLOCK\n' "$too_large" >"$OUT/review.md"
  echo "#$PR: too large to review"
  decide false true
  exit 0
fi

jq -r '.title, "", (.body // "")' <<<"$pull" >"$INPUT/pr.txt"
# Up to three issues of this repository that the body says it closes. Digits only reach the API path.
issues="$(jq -r '[(.body // "") | scan("(?i)\\b(?:close[sd]?|fix(?:e[sd])?|resolve[sd]?|addresses):?[ \t]+#([0-9]{1,9})\\b")[0]]
  | reduce .[] as $n ([]; if index([$n]) then . else . + [$n] end) | .[0:3][]' <<<"$pull")"
for n in $issues; do
  if gh api "repos/$REPO/issues/$n" >"$INPUT/issue.json"; then
    jq -r '.title, "", (.body // "")' "$INPUT/issue.json" >"$INPUT/issue-$n.txt"
  fi
  rm "$INPUT/issue.json"
done
echo "#$PR: review ${head:0:7}"
decide true true
