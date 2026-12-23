# shellcheck shell=bash
# SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
#
# Sourced by review-verdict.sh and pr-review-collect.sh, so both agree on which reviews count and when a rebase keeps
# one. Needs REPO and PR; change() also needs base (the pull request's base sha).
#
# With the review App, the record of a review is a commit status of context `pr-review` that the App puts on the reviewed
# commit. Statuses cannot be edited or deleted and carry their creator, unlike a comment, which anyone with write access
# can rewrite while it still shows the App as its author.
#
# Callers use these in $(...), where errexit is off: every command that can fail says `|| return 1`.

# change <sha>: the change a commit makes, without what a rebase moves: line numbers and blob ids. A binary file keeps
# its blob ids, as the diff does not show its content. Fails when GitHub will not serve the diff (an error, or one that
# is too large).
# shellcheck disable=SC2154 # base is the caller's
change() {
  local diff
  diff="$(gh api -H 'Accept: application/vnd.github.diff' "repos/$REPO/compare/$base...$1")" || return 1
  [ -n "$diff" ] || return 1
  awk '/^index [0-9a-f]+\.\.[0-9a-f]+/ { ids = $0; next }
    /^(Binary files |GIT binary patch)/ { print ids }
    /^@@ -[0-9,]+ \+[0-9,]+ @@/ { print "@@"; next }
    { print }' <<<"$diff"
}

# records <app-login> <head>: a "sha verdict" line for each review the App recorded, on the head and on earlier commits.
# The App's comments and the pull request's timeline only say WHICH earlier commits to ask about.
records() {
  local commented pushed sha
  commented="$(gh api --paginate "repos/$REPO/issues/$PR/comments?per_page=100" | jq -rs --arg me "$1" '
    add // [] | .[] | select(.user.login == $me) | (.body // "") | split("\n")[]
    | capture("^Reviewed sha: (?<sha>[0-9a-f]{40})\r?$").sha')" || return 1
  pushed="$(gh api --paginate "repos/$REPO/issues/$PR/timeline?per_page=100" | jq -rs '
    add // [] | .[]
    | if .event == "committed" then .sha
      elif .event == "head_ref_force_pushed" or .event == "reviewed" then .commit_id
      else empty end
    | strings | select(test("^[0-9a-f]{40}$"))')" || return 1
  for sha in $(printf '%s\n' "$2" "$commented" "$pushed" | awk 'NF && !seen[$0]++'); do
    records_on "$1" "$sha" || return 1
  done
}

records_on() { # app-login sha
  gh api --paginate "repos/$REPO/commits/$2/statuses?per_page=100" | jq -rs --arg me "$1" --arg sha "$2" '
    add // [] | .[] | select(.context == "pr-review" and .creator.login == $me)
    | .description | select(. == "VERDICT: OK" or . == "VERDICT: CONCERN" or . == "VERDICT: BLOCK")
    | "\($sha) \(ltrimstr("VERDICT: "))"'
}

# counted <head>: reads "sha verdict" lines and prints the verdicts that count for the head: its own, those of a commit
# with the same change, and any BLOCK that cannot be compared with it.
counted() {
  local head_change="" sha_change sha verdict
  while read -r sha verdict; do
    [ -n "$sha" ] || continue
    if [ "$sha" != "$1" ]; then
      [ -n "$head_change" ] || head_change="$(change "$1")" || head_change=none
      if [ "$head_change" = none ] || ! sha_change="$(change "$sha")"; then
        [ "$verdict" = BLOCK ] || continue
      elif [ "$sha_change" != "$head_change" ]; then
        continue
      fi
    fi
    printf '%s ' "$verdict"
  done
}
