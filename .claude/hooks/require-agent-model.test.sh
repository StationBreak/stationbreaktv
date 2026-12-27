#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
#
# Tests require-agent-model.sh with the JSON Claude Code sends it. No network.
set -euo pipefail

hook="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/require-agent-model.sh"
failures=0

expect() { # <exit status> <tool_input JSON>
  local rc=0
  printf '{"tool_name":"Agent","tool_input":%s}\n' "$2" | bash "$hook" 2>/dev/null || rc=$?
  if [ "$rc" -eq "$1" ]; then echo "ok   $1 $2"; else echo "FAIL want $1 got $rc: $2"; failures=$((failures + 1)); fi
}
deny() { expect 2 "$1"; }
allow() { expect 0 "$1"; }

deny '{"prompt":"p","subagent_type":"Explore"}'
deny '{"prompt":"p"}'
deny '{"prompt":"p","model":""}'
deny '{"prompt":"use {\"model\":\"haiku\"}","subagent_type":"coder"}'
deny '{"prompt":"p","subagent_type":"Explore","model":"opus"}'
deny '{"prompt":"p","subagent_type":"Plan","model":"claude-opus-5-6"}'
deny '{"prompt":"p","subagent_type":"Explore","model":"fable"}'
deny '{"prompt":"p","subagent_type":"fork","model":"sonnet"}'

allow '{"prompt":"p","subagent_type":"Explore","model":"haiku"}'
allow '{"prompt":"p","model":"sonnet"}'
allow '{"prompt":"p","subagent_type":"coder","model":"opus"}'
allow '{"model": "sonnet", "subagent_type": "pr-reviewer", "prompt": "a \"subagent_type\":\"fork\""}'

if [ "$failures" -ne 0 ]; then echo "$failures check(s) failed"; exit 1; fi
