#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
#
# Claude PreToolUse hook (matcher: Agent|Task). Denies a subagent spawn with no model, a fork (it always inherits the
# parent's model), and Opus or Fable for a read-only subagent type. The rule is "Model routing" in CLAUDE.md.
# Reads the tool JSON on stdin (no jq); deny = exit 2 with the reason on stderr.
set -euo pipefail

json="$(tr '\n' ' ')"

# A real key only: inside a JSON string (the prompt) the quotes are escaped, so they don't match.
field() { # <key>
  printf '%s\n' "$json" | grep -Eo "(^|[{,])[[:space:]]*\"$1\"[[:space:]]*:[[:space:]]*\"[^\"]*\"" | head -n 1 \
    | sed -E 's/.*:[[:space:]]*"([^"]*)"$/\1/' || true
}

deny() { echo "blocked: $1. See \"Model routing\" in CLAUDE.md." >&2; exit 2; }

model="$(field model)"
type="$(field subagent_type)"

[ "$type" != fork ] || deny "a fork always inherits the parent's model; spawn a named subagent with model haiku or sonnet"
[ -n "$model" ] || deny "set an explicit model: haiku for read-only work, sonnet for code, tests and docs"
case "$type" in
  Explore | Plan | claude-code-guide | pr-reviewer)
    case "$model" in
      *opus* | *fable*) deny "$type is read-only; use model haiku (or sonnet)" ;;
    esac
    ;;
esac
exit 0
