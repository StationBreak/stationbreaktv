#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
"""Reference for rules format version 6, curated passes (docs/adr/0034-curated-passes-format-6.md), and version 7, the
fair walk (docs/adr/0035-curated-fair-walk-format-7.md).

Writes docs/rules-format/vectors/key-order-v6.json, lineup-v6.json, repair-tail-v6.json, key-order-v7.json, lineup-v7.json and
repair-tail-v7.json, and the Kotlin copies the
scheduler tests read (core/scheduler/src/commonTest/.../vectors/*VectorFile.kt).

The model is written from docs/rules-format.md ("Curated passes, version 6", "curated", "The regular layout", "The
spread end of the day", Primitives, "The pool of an epoch"), not translated from the Kotlin scheduler. The author had
read the PR 2 scheduler before writing it, so the independence is partial. The text had two sentences with more than one
reading; the format's readings are fixed (see READINGS: the first of each list) and every case is laid out under the
alternatives too. A case either agrees under all of them or is marked as pinning one question, and must then differ
under every alternative to it.

Usage:
    curated_passes_vectors.py [REPO_ROOT]     (default: the repository this script is in)
"""

from __future__ import annotations

import json
import math
from dataclasses import replace
from fractions import Fraction
import random
import pathlib
import sys
from dataclasses import dataclass, field
from typing import Optional

M64 = (1 << 64) - 1
GAMMA = 0x9E3779B97F4A7C15
ORIGIN = 20760
TAG_TEXT = "stationbreak.curated.pass.v6"
BREAK_SPACING_MS = 9_000_000
MIN_CARD_MS = 60_000
MAX_FIT = 64
MS_MIN = 60_000
MS_HOUR = 3_600_000
ITEM_LIMIT = 1 << 24
JIT = 5_400_000

# --- primitives -------------------------------------------------------------------------------------------------------


def splitmix64(x: int) -> int:
    z = (x + GAMMA) & M64
    z = ((z ^ (z >> 30)) * 0xBF58476D1CE4E5B9) & M64
    z = ((z ^ (z >> 27)) * 0x94D049BB133111EB) & M64
    return z ^ (z >> 31)


def fnv1a64(data: bytes) -> int:
    h = 0xCBF29CE484222325
    for b in data:
        h = ((h ^ b) * 0x100000001B3) & M64
    return h


def mul_high(a: int, b: int) -> int:
    """The high 64 bits of the exact product, by the 32-bit limbs of Primitives (the doc's steps, not a*b >> 64)."""
    al, ah, bl, bh = a & 0xFFFFFFFF, a >> 32, b & 0xFFFFFFFF, b >> 32
    p0, p1, p2, p3 = al * bl, ah * bl, al * bh, ah * bh
    mid = (p0 >> 32) + (p1 & 0xFFFFFFFF) + (p2 & 0xFFFFFFFF)
    out = p3 + (p1 >> 32) + (p2 >> 32) + (mid >> 32)
    assert out == (a * b) >> 64
    return out


def seed_n(seed: int, n: int) -> int:
    return splitmix64((seed + (n & M64) * GAMMA) & M64)


TAG = fnv1a64(TAG_TEXT.encode("ascii"))


def u64(v: int) -> dict:
    return {"dec": str(v), "hex": f"{v:016x}", "hi": f"{v >> 32:08x}", "lo": f"{v & 0xFFFFFFFF:08x}"}


def ceil_div(a: int, b: int) -> int:
    return -((-a) // b)


# --- the model --------------------------------------------------------------------------------------------------------


@dataclass(frozen=True)
class Item:
    id: str
    kind: str
    rt: int
    created: int = -1_000_000_000_000
    premiere: Optional[str] = None
    year: Optional[int] = None
    series: Optional[str] = None
    season: Optional[int] = None
    episode: Optional[int] = None

    def title(self) -> str:
        return self.series if self.series else self.id


@dataclass
class Settings:
    seed: int
    aligned: bool
    grid_min: int = 30
    epoch_hours: int = 24
    grace_hours: int = 6
    min_runtime_s: int = 60
    offset_min: int = 0
    start: str = "06:00"
    gap_ms: int = 10_800_000
    pair_ms: int = 2_100_000
    block_length: int = 1
    version: int = 6
    mode: str = "curated"

    @property
    def epoch_ms(self) -> int:
        return self.epoch_hours * MS_HOUR

    @property
    def grid_ms(self) -> int:
        return self.grid_min * MS_MIN

    @property
    def offset_ms(self) -> int:
        return self.offset_min * MS_MIN

    @property
    def start_ms(self) -> int:
        h, m = self.start.split(":")
        return (int(h) * 60 + int(m)) * MS_MIN

    def epoch_start(self, n: int) -> int:
        return n * self.epoch_ms + self.start_ms - self.offset_ms

    def next_mark(self, t: int) -> int:
        return t + ((-(t + self.offset_ms)) % self.grid_ms) if self.aligned else t

    def slot(self, rt: int) -> int:
        return ceil_div(rt, self.grid_ms) * self.grid_ms if self.aligned else rt


def season_class(it: Item) -> int:
    return 2 if it.season is None else (1 if it.season == 0 else 0)


def date_of(it: Item) -> Optional[str]:
    if it.premiere:
        return it.premiere
    return f"{it.year:04d}-01-01" if it.year else None


def in_group_key(it: Item):
    date = date_of(it)
    return (
        season_class(it),
        it.season if it.season is not None else 0,
        (1, 0) if it.episode is None else (0, it.episode),
        0 if date else 1,
        date or "",
        it.id,
    )


def release_key(it: Item):
    date = date_of(it)
    return (0 if date else 1, date or "", it.id)


# --- the pool of an epoch ---------------------------------------------------------------------------------------------


def epoch_pool(st: Settings, items, n: int):
    cutoff = st.epoch_start(n) - st.grace_hours * MS_HOUR
    kept = [i for i in items if i.created < cutoff and i.rt >= st.min_runtime_s * 1000 and i.rt <= st.epoch_ms]
    return sorted(kept, key=lambda i: i.id)


def trim(pool, n: int, keeps: dict):
    dropped = set()
    for series, cap in keeps.items():
        eps = sorted([i for i in pool if i.kind == "episode" and i.series == series], key=in_group_key)
        s = len(eps)
        if s == 0:
            continue
        total, k = 0, 0
        for e in eps:
            total += e.rt
            if total > cap:
                break
            k += 1
        k = max(k, 1)
        if k == s:
            continue
        start = ((n % s) * k) % s
        keep = {(start + j) % s for j in range(k)}
        for idx, e in enumerate(eps):
            if idx not in keep:
                dropped.add(e.id)
    return [i for i in pool if i.id not in dropped]


# --- groups, runs, the walk -------------------------------------------------------------------------------------------


def group_of(it: Item, franchises: dict) -> str:
    if it.kind == "episode" and it.series:
        return it.series
    if it.kind == "movie" and it.id in franchises:
        return franchises[it.id]
    return it.id


def groups_of(pool, franchises: dict, weights: dict):
    members: dict = {}
    for it in pool:
        members.setdefault(group_of(it, franchises), []).append(it)
    out = []
    for gid, items in sorted(members.items()):
        first = items[0]
        if first.kind == "episode" and first.series:
            kind, queue = "series", sorted(items, key=in_group_key)
        elif gid != first.id:
            kind, queue = "franchise", sorted(items, key=release_key)
        else:
            kind, queue = "single", list(items)
        w = max(weights.get(i.title(), 1) for i in items)
        out.append({"id": gid, "kind": kind, "items": queue, "weight": w})
    return out


def form_runs(queue, kind: str, pair_ms: int):
    """Runs of a group in queue order, left to right (docs: 'Runs, without the seed')."""
    runs, at = [], 0
    while at < len(queue):
        if kind == "series" and at + 1 < len(queue) and queue[at].rt <= pair_ms and queue[at + 1].rt <= pair_ms:
            runs.append([queue[at], queue[at + 1]])
            at += 2
        else:
            runs.append([queue[at]])
            at += 1
    return runs


def run_rt(run) -> int:
    return sum(i.rt for i in run)


class WalkGroup:
    def __init__(self, gid, key, weight, kind, queue=None, fixed=None):
        self.id, self.key, self.weight, self.kind = gid, key, weight, kind
        self.queue, self.fixed = queue, fixed
        self.next = 0
        self.last = None
        self.pass_ = ((key % JIT) * 6) // weight
        self.units = len(fixed) if fixed is not None else len(queue)
        self.gap = None


def fair_gap(units: int, length: int, gap_ms: int) -> int:
    """Version 7: a group that needs more than 0.75 * L between its turns spreads at 0.6 * L / u instead."""
    return (3 * length) // (5 * units) if 4 * units * gap_ms > 3 * length else gap_ms


def tab_num(g: WalkGroup) -> int:
    """Version 7: the numerator j * JIT + jit of the tab of the group's next run."""
    return g.next * JIT + g.key % JIT


def walk(groups, st: Settings, trace=None, fair_length=None):
    """The walk of `curated`, steps 4 and 5; `fixed` groups (version 6) take their runs from a list.

    fair_length is None for the walk of version 6 and the pass length L for the fair walk of version 7 (exact fractions
    for the tab, and a gap for each group)."""
    fair = fair_length is not None
    for g in groups:
        g.gap = fair_gap(g.units, fair_length, st.gap_ms) if fair else st.gap_ms
    tab = (lambda x: Fraction(tab_num(x), x.units)) if fair else (lambda x: x.pass_)
    clock, runs = 0, []
    while any(g.next < g.units for g in groups):
        live = [g for g in groups if g.next < g.units]
        ready = [g for g in live if g.last is None or clock - g.last >= g.gap]
        if ready:
            g = min(ready, key=lambda x: (tab(x), x.key, x.id.encode("ascii")))
        else:
            g = min(live, key=lambda x: (x.last, tab(x), x.key, x.id.encode("ascii")))
            # What a walk that picks from its wake order (smallest last + gap) would take: differs once gaps differ.
            wake_first = min(live, key=lambda x: (x.last + x.gap, tab(x), x.key, x.id.encode("ascii"))).id
        before = tab_num(g) if fair else g.pass_
        if g.fixed is not None:
            run = g.fixed[g.next]
            g.next += 1
        else:
            x = g.queue[g.next]
            left = g.units - g.next
            if g.kind == "series" and left >= 2 and x.rt <= st.pair_ms and g.queue[g.next + 1].rt <= st.pair_ms:
                run = [x, g.queue[g.next + 1]]
                g.next += 2
            else:
                run = [x]
                g.next += 1
        slot = st.slot(run_rt(run))
        g.last = clock
        if not fair:
            g.pass_ += (run_rt(run) * 6) // g.weight
        if trace is not None:
            trace.append(
                {
                    "clock": clock,
                    "ready": sorted(r.id for r in ready),
                    "relaxed": not ready,
                    "chosen": g.id,
                    "run": [i.id for i in run],
                    "slot": slot,
                    "passBefore": before,
                    "passAfter": tab_num(g) if fair else g.pass_,
                    "wakeFirst": None if ready else wake_first,
                }
            )
        clock += slot
        runs.append(run)
    return runs


def highest_one_bit(m: int) -> int:
    return 1 << (m.bit_length() - 1)


def period(rung: int, epoch_ms: int):
    m = ceil_div(rung, epoch_ms)
    step = max(1, highest_one_bit(m) // 4)
    return m, step, ceil_div(m, step) * step


@dataclass
class Plan:
    passes: bool
    cycle: list = field(default_factory=list)  # the runs of the pass cycle (version 6) or of the day's walk (5)
    start_run: int = 0
    length: int = 0
    rung: int = 0
    m: int = 0
    step: int = 0
    P: int = 0
    k: int = 0
    p: int = 0
    d: int = 0
    pos: int = 0
    pass_seed: int = 0
    groups: list = field(default_factory=list)
    trace: list = field(default_factory=list)


def chrono_key(it: Item):
    date = date_of(it)
    return (
        0 if date else 1,
        date or "",
        it.series if it.kind == "episode" and it.series else it.id,
        (1, 0) if it.season is None else (0, it.season),
        (1, 0) if it.episode is None else (0, it.episode),
        it.id,
    )


def plain_plan(st: Settings, pool, n: int) -> Plan:
    """`shuffle` (no caps) and `chronological` with blockLength 1: a run is an item; a file that says 6 lays them out
    as version 5 does, whatever the size of the pool."""
    E = st.epoch_ms
    if st.mode == "shuffle":
        sn = seed_n(st.seed, n)
        order = sorted(pool, key=lambda i: (splitmix64((sn + fnv1a64(i.id.encode("ascii"))) & M64), i.id))
    else:
        order = sorted(pool, key=chrono_key)
    cycle = [[i] for i in order if st.slot(i.rt) <= E]
    plan = Plan(passes=False, cycle=cycle, length=sum(st.slot(r[0].rt) for r in cycle))
    if st.mode == "chronological" and cycle:
        q = [0]
        for r in cycle:
            q.append(q[-1] + st.slot(r[0].rt))
        pos = (st.epoch_start(n) + st.offset_ms) % q[-1]
        plan.start_run = max(j for j in range(len(cycle)) if q[j] <= pos)
    return plan


def group_key_fn(st: Settings, franchises: dict):
    if st.mode == "curated":
        return lambda it: group_of(it, franchises)
    if st.mode == "shuffle":
        return lambda it: it.id
    return lambda it: it.series if it.kind == "episode" and it.series else it.id


def plan_of(st: Settings, pool, n: int, franchises: dict, weights: dict, keeps: dict) -> Plan:
    if st.mode != "curated":
        return plain_plan(st, pool, n)
    E = st.epoch_ms
    gl = groups_of(pool, franchises, weights)
    passes = False
    length = rung = 0
    if st.version >= 6:
        for g in gl:
            g["runs"] = form_runs(g["items"], g["kind"], st.pair_ms)
            slots = sum(st.slot(run_rt(r)) for r in g["runs"] if st.slot(run_rt(r)) <= E)
            length += g["weight"] * slots
            cap = keeps.get(g["id"]) if g["kind"] == "series" else None
            rung += g["weight"] * (slots if cap is None else max(cap, slots))
        passes = 2 * length > 3 * E
    plan = Plan(passes=passes, length=length, rung=rung)
    if not passes:
        sn = seed_n(st.seed, n)
        wg = []
        for g in gl:
            key = splitmix64((sn + fnv1a64(g["id"].encode("ascii"))) & M64)
            start = key % len(g["items"])
            queue = g["items"][start:] + g["items"][:start]
            wg.append(WalkGroup(g["id"], key, g["weight"], g["kind"], queue=queue))
        plan.cycle = [r for r in walk(wg, st, plan.trace) if st.slot(run_rt(r)) <= E]
        return plan
    plan.m, plan.step, plan.P = period(max(rung, length), E)
    plan.k = n - ORIGIN
    plan.p, plan.d = plan.k // plan.P, plan.k % plan.P
    plan.pos = (plan.d * E) % length
    plan.pass_seed = splitmix64((((st.seed ^ TAG) & M64) + (plan.p & M64) * GAMMA) & M64)
    wg = []
    for g in gl:
        key = splitmix64((plan.pass_seed + fnv1a64(g["id"].encode("ascii"))) & M64)
        count = len(g["runs"])
        start = mul_high(key, count)
        rotated = g["runs"][start:] + g["runs"][:start]
        g["key"], g["start"], g["rotated"] = key, start, rotated * g["weight"]
        wg.append(WalkGroup(g["id"], key, g["weight"], g["kind"], fixed=g["rotated"]))
    plan.groups = gl
    plan.cycle = [r for r in walk(wg, st, plan.trace, length if st.version >= 7 else None) if st.slot(run_rt(r)) <= E]
    q = [0]
    for r in plan.cycle:
        q.append(q[-1] + st.slot(run_rt(r)))
    assert q[-1] == length
    plan.start_run = max(j for j in range(len(plan.cycle)) if q[j] <= plan.pos) if plan.cycle else 0
    return plan


# --- the layout and the end of the day --------------------------------------------------------------------------------

# The readings of "A group's fill members are sorted ascending by v" (The end of the day, version 6) and of "x is not in
# Best" (Grid channels). The first of each list is the format's; the others are the alternatives a pinned case must beat.
READINGS = {
    "unitSort": ["list index", "firstItem + list index", "firstItem + visit index"],
    "extraEligible": ["by ID", "by position"],
}


@dataclass
class Choice:
    unit_sort: str = "list index"
    extra_eligible: str = "by ID"


def knapsack(cands, budget_ms, weight):
    """bestFit: the positions of [cands] whose weights add up to the most whole seconds that fit in the budget."""
    B = min(budget_ms // 1000, 86400)
    if B <= 0:
        return []
    ws = [min(ceil_div(weight(c), 1000), 86401) for c in cands]
    pool = [p for p in range(len(cands)) if ws[p] <= B][:MAX_FIT]
    reach = [None] * (B + 1)
    reach[0] = -1
    for p in pool:
        w = ws[p]
        for s in range(B, w - 1, -1):
            if reach[s] is None and reach[s - w] is not None:
                reach[s] = p
    s = max(i for i in range(B + 1) if reach[i] is not None)
    taken = []
    while s > 0:
        p = reach[s]
        taken.append(p)
        s -= ws[p]
    return sorted(taken)


def layout(st: Settings, cycle, start_run, day_start, day_end, groups_of_item, past, half_fill, choice: Choice):
    """The blocks of [day_start, day_end): the regular layout, then the spread end (a file that says 5 or 6)."""
    blocks, run_ends = [], []
    aired = [(it, end, end) for it, end in past]  # (item, end, end of its run)
    c, i, unstarted = day_start, start_run, None
    B = len(cycle)
    while c < day_end:
        run = cycle[i]
        r = st.next_mark(c)
        if r + run_rt(run) > day_end:
            unstarted = i
            break
        if r > c:
            blocks.append((c, r, "slate", None))
        t = r
        first_aired = len(aired)
        for it in run:
            blocks.append((t, t + it.rt, "program", it.id))
            t += it.rt
            aired.append((it, t, t))
        for k in range(first_aired, len(aired)):
            aired[k] = (aired[k][0], aired[k][1], t)
        run_ends.append(t)
        c = t
        i = (i + 1) % B
    if unstarted is None:
        return blocks
    items = [it for run in cycle for it in run]
    N = len(items)
    f = sum(len(cycle[j]) for j in range(unstarted))
    first = (f + N // 2) % N if half_fill else f
    wraps = st.mode in ("curated", "shuffle")
    visit = [items[(first + v) % N] for v in range(N)] if wraps else items[f:]
    return spread_end(st, blocks, run_ends, visit, first, f, aired, groups_of_item, day_start, day_end, c, choice)


def unit_key(choice: Choice, half_fill: bool, first: int, f: int, v: int, N: int) -> int:
    u = (first + v) % N  # the item's index in the (rotated) list the fill indexes
    if not half_fill or choice.unit_sort == "list index":
        return u
    if choice.unit_sort == "firstItem + list index":
        return (f + u) % N
    return (f + v) % N  # "firstItem + visit index"


def spread_end(st, regular, run_ends, visit, first, f, aired, gk, S, E, c, choice):
    N = len(visit)
    half = first != f
    left = E - c
    airing_ids = {it.id for it, _, _ in aired}
    wraps = st.mode in ("curated", "shuffle")
    unaired = [v for v in range(N) if visit[v].id not in airing_ids]
    if st.aligned:
        assert wraps, "the ordered modes on a grid are not in these vectors"
        return grid_end(st, regular, visit, unaired, c, E, choice)
    # off the grid: three candidate fills (two for the ordered modes)
    FF, s, passed = [], 0, set()
    for v in range(N):
        if not wraps and gk(visit[v]) in passed:
            continue
        if s + visit[v].rt <= left:
            FF.append(v)
            s += visit[v].rt
        elif not wraps:
            passed.add(gk(visit[v]))
    if wraps:
        U = [unaired[p] for p in knapsack([visit[v] for v in unaired], left, lambda x: x.rt)]
        candidates = (U, knapsack(visit, left, lambda x: x.rt), FF)
    else:
        candidates = (grouped_fit(visit, gk, left, lambda x: x.rt), FF)
    best = None
    for fill in candidates:
        plan = plan_break(st, fill, run_ends, visit, first, f, aired, gk, S, E, c, choice, half)
        if best is None or plan["placed"] > best["placed"]:
            best = plan
    return emit_breaks(regular, best, S, run_ends)


def plan_break(st, fill, run_ends, visit, first, f, aired, gk, S, E, c, choice, half):
    N = len(visit)
    left = E - c
    R0 = left - sum(visit[v].rt for v in fill)
    wraps = st.mode in ("curated", "shuffle")
    n0 = len(fill) if wraps else 0
    k = max(1, min((E - S) // BREAK_SPACING_MS, n0 + R0 // MIN_CARD_MS))
    # S2: the points
    q = len(run_ends)
    if q == 0:
        points = [S]
    else:
        chosen = {q - 1}
        for i in range(k - 1):
            t = S + ((i + 1) * (c - S)) // k
            best_j, best_d = None, None
            for j in range(q - 1):
                if j in chosen:
                    continue
                ok = True
                for p in chosen:
                    lo, hi = min(j, p), max(j, p)
                    if not [x for x in range(lo + 1, hi) if x not in chosen]:
                        ok = False
                        break
                if not ok:
                    continue
                d = abs(run_ends[j] - t)
                if best_d is None or d < best_d:
                    best_j, best_d = j, d
            if best_j is not None:
                chosen.add(best_j)
        points = sorted(run_ends[j] for j in chosen)
    kk = len(points)
    # S3: units (curated: the items of a group; shuffle: each item; the ordered modes keep the fill at the end)
    order, by_group = [], {}
    for v in fill if wraps else []:
        g = gk(visit[v]) if st.mode == "curated" else v
        by_group.setdefault(g, [])
        if g not in order:
            order.append(g)
        by_group[g].append(v)
    earliest = {}
    for it, end, rend in aired:
        g = gk(it)
        when = end + st.gap_ms if st.mode == "curated" else rend + 1
        earliest[g] = max(earliest.get(g, -(1 << 62)), when)
    units = [[] for _ in range(kk)]
    placed = 0
    for j, g in enumerate(order):
        members = sorted(by_group[g], key=lambda v: unit_key(choice, half, first, f, v, N))
        from_ms = earliest.get(gk(visit[members[0]]), -(1 << 62))
        at = next((b for b in range(j % kk, kk) if points[b] >= from_ms), None)
        if at is None:
            continue
        units[at].append([visit[v] for v in members])
        placed += sum(visit[v].rt for v in members)
    if not wraps:
        placed = sum(visit[v].rt for v in fill)
    R = left - placed
    cards = [0] * kk
    if R:
        m = max(1, min(kk, R // MIN_CARD_MS))
        each = (R // m) // 1000 * 1000
        for j in range(m):
            cards[((j + 1) * kk) // m - 1] += each
        cards[kk - 1] += R - m * each
    return {"points": points, "units": units, "cards": cards, "placed": placed, "fill": [visit[v] for v in fill], "wraps": wraps}


def emit_breaks(regular, plan, S, run_ends):
    out, shift, nxt = [], 0, 0
    points = plan["points"]

    def brk(index, at):
        t = at
        card = plan["cards"][index]
        if not plan["wraps"]:
            # the ordered modes: a break is its card; the last one is its card, then the fill (the fill, then the card
            # when the card is under MIN_CARD_MS)
            fill = plan["fill"] if index == len(points) - 1 else []
            if card >= MIN_CARD_MS and card:
                out.append((t, t + card, "break", None))
                t += card
            for it in fill:
                out.append((t, t + it.rt, "program", it.id))
                t += it.rt
            if 0 < card < MIN_CARD_MS:
                out.append((t, t + card, "break", None))
                t += card
            return t - at
        for unit in plan["units"][index]:
            for it in unit:
                out.append((t, t + it.rt, "program", it.id))
                t += it.rt
        if card:
            out.append((t, t + card, "break", None))
            t += card
        return t - at

    if points[0] == S:
        shift += brk(nxt, S)
        nxt += 1
    for (s, e, kind, iid) in regular:
        out.append((s + shift, e + shift, kind, iid))
        if nxt < len(points) and points[nxt] == e:
            shift += brk(nxt, e + shift)
            nxt += 1
    return out


def grouped_fit(cands, gk, budget_ms, weight):
    """bestGroupedFit: inside a group only a prefix may be taken."""
    B = min(budget_ms // 1000, 86400)
    if B <= 0:
        return []
    w = lambda x: min(ceil_div(weight(x), 1000), 86401)  # noqa: E731
    passed, pool = set(), []
    for p, c in enumerate(cands):
        g = gk(c)
        if w(c) > B:
            passed.add(g)
        elif g not in passed:
            pool.append(p)
    pool = pool[:MAX_FIT]
    groups, order = {}, []
    for p in pool:
        g = gk(cands[p])
        if g not in groups:
            groups[g] = []
            order.append(g)
        groups[g].append(p)
    reach = [None] * (B + 1)
    reach[0] = -1
    for g in order:
        m = groups[g]
        W, acc = [], 0
        for p in m:
            acc += w(cands[p])
            W.append(acc)
        snap = list(reach)
        for s in range(B, 0, -1):
            for j in range(len(m)):
                if reach[s] is None and s >= W[j] and snap[s - W[j]] is not None:
                    reach[s] = m[j]
    s = max(i for i in range(B + 1) if reach[i] is not None)
    taken = []
    while s > 0:
        p = reach[s]
        g = gk(cands[p])
        j = groups[g].index(p)
        taken += groups[g][: j + 1]
        s -= sum(w(cands[q]) for q in groups[g][: j + 1])
    return sorted(taken)


def grid_end(st, regular, visit, unaired, c, E, choice):
    slot = lambda x: st.slot(x.rt)  # noqa: E731
    G = E - st.next_mark(c)
    Bu = [unaired[p] for p in knapsack([visit[v] for v in unaired], G, slot)]
    Ba = knapsack(visit, G, slot)
    best = Ba if sum(slot(visit[v]) for v in Ba) > sum(slot(visit[v]) for v in Bu) else Bu

    def end_of(sel):
        cur = c
        for v in sel:
            cur = st.next_mark(cur) + visit[v].rt
        return cur

    frm = st.next_mark(end_of(best))
    in_best = set(best)
    best_ids = {visit[v].id for v in best}
    extra = None
    for v in range(len(visit)):
        eligible = (v not in in_best) if choice.extra_eligible == "by position" else (visit[v].id not in best_ids)
        if eligible and frm + visit[v].rt <= E:
            extra = v
            break
    withx = best + ([extra] if extra is not None else [])
    ff, cur = [], c
    for v in range(len(visit)):
        s = st.next_mark(cur)
        if s + visit[v].rt <= E:
            ff.append(v)
            cur = s + visit[v].rt
    kept = ff if end_of(ff) > end_of(withx) else withx
    out, cur = list(regular), c
    for v in kept:
        s = st.next_mark(cur)
        if s > cur:
            out.append((cur, s, "slate", None))
        out.append((s, s + visit[v].rt, "program", visit[v].id))
        cur = s + visit[v].rt
    if cur < E:
        out.append((cur, E, "break", None))
    return out


# --- a day and a tail -------------------------------------------------------------------------------------------------


def all_choices(half: bool):
    if not half:
        return [Choice()]
    return [Choice(u, e) for u in READINGS["unitSort"] for e in READINGS["extraEligible"]]


def build_day(st, items, n, franchises, weights, keeps, name="?", pin=None):
    pool = trim(epoch_pool(st, items, n), n, keeps)
    plan = plan_of(st, pool, n, franchises, weights, keeps)
    S = st.epoch_start(n)
    E = S + st.epoch_ms
    if not plan.cycle:
        return pool, plan, [(S, E, "slate", None)]
    gk = group_key_fn(st, franchises)
    results = []
    choices = all_choices(plan.passes)
    for ch in choices:
        if plan.passes:
            rotated = plan.cycle[plan.start_run:] + plan.cycle[:plan.start_run]
            results.append(layout(st, rotated, 0, S, E, gk, [], True, ch))
        else:
            results.append(layout(st, plan.cycle, plan.start_run, S, E, gk, [], False, ch))
    check_readings(name, choices, results, pin)
    return pool, plan, results[0]


def check_readings(name, choices, results, pin=None):
    """The first choice is the format's reading. A case either agrees under every reading, or pins one question:
    pin "unit" (the sort of a unit's members) or "extra" (eligibility of the extra item) must make every other reading
    of that question give other blocks."""
    base = results[0]
    for ch, r in zip(choices[1:], results[1:]):
        other_unit = ch.unit_sort != choices[0].unit_sort
        other_extra = ch.extra_eligible != choices[0].extra_eligible
        pinned = (pin == "unit" and other_unit and not other_extra) or (pin == "extra" and other_extra and not other_unit)
        if pinned and r == base:
            raise SystemExit(f"case {name!r} is meant to pin {pin} but {ch} gives the same day")
        if not pin and r != base:
            raise SystemExit(f"case {name!r} depends on a reading: pin it or pick another fixture")


def build_tail(st, pool, n, franchises, weights, keeps, from_ms, aired_ids, past, name="?", pin=None):
    plan = plan_of(st, pool, n, franchises, weights, keeps)
    S = st.epoch_start(n)
    E = S + st.epoch_ms
    if from_ms == E:
        return []
    gk = lambda it: group_of(it, franchises)  # noqa: E731
    if plan.passes:
        rotated = plan.cycle[plan.start_run:] + plan.cycle[:plan.start_run]
        counts = {}
        for it, _ in past:
            counts[it.id] = counts.get(it.id, 0) + 1
        for i in aired_ids:
            counts[i] = max(counts.get(i, 0), 1)
        kept = []
        for run in rotated:
            if all(counts.get(i.id, 0) > 0 for i in run):
                for i in run:
                    counts[i.id] -= 1
            else:
                kept.append(run)
        cycle = kept or rotated
    else:
        cycle = [r for r in plan.cycle if not all(i.id in aired_ids for i in r)] or plan.cycle
    if not cycle:
        return [(from_ms, E, "slate", None)]
    choices = all_choices(plan.passes)
    results = [layout(st, cycle, 0, from_ms, E, gk, past, plan.passes, ch) for ch in choices]
    check_readings(name, choices, results, pin)
    return results[0]


# --- JSON -------------------------------------------------------------------------------------------------------------


def item_json(it: Item, full: bool):
    d = {"id": it.id, "kind": it.kind, "runtimeMs": str(it.rt)}
    if full:
        d["createdAtMs"] = str(it.created)
    if it.premiere:
        d["premiere" if not full else "premiereDate"] = it.premiere
    if it.year and not full:
        d["year"] = it.year
    if it.series:
        d["seriesId"] = it.series
    if it.season is not None:
        d["season"] = it.season
    if it.episode is not None:
        d["episode"] = it.episode
    return d


def block_json(b):
    s, e, kind, iid = b
    d = {"startMs": str(s), "endMs": str(e)}
    if kind == "program":
        d["itemId"] = iid
    elif kind == "slate":
        d["slate"] = True
    else:
        d["break"] = True
    return d


def settings_json(st: Settings, weights, keeps, franchises):
    d = {
        "seed": str(st.seed),
        "formatVersion": st.version,
        "ordering": {"mode": st.mode},
        "timing": {
            "blockLength": 1,
            "alignToGrid": st.aligned,
            "epochHours": st.epoch_hours,
            "graceHours": st.grace_hours,
            "gridMinutes": st.grid_min,
            "minRuntimeSeconds": st.min_runtime_s,
            "broadcastDay": {"utcOffsetMinutes": st.offset_min, "start": st.start},
        },
    }
    if st.mode == "curated":
        d["repeatGapMs"] = str(st.gap_ms)
        d["pairUpToMs"] = str(st.pair_ms)
    if weights:
        d["weights"] = dict(sorted(weights.items()))
    if keeps:
        d["keeps"] = {k: str(v) for k, v in sorted(keeps.items())}
    if franchises:
        d["franchises"] = dict(sorted(franchises.items()))
    return d


def queries_of(st, blocks, S, E):
    """whatsOn queries: the start, the middle and the last millisecond of a sample of blocks."""
    out = []
    picks = sorted({0, 1, len(blocks) // 3, len(blocks) // 2, (2 * len(blocks)) // 3, len(blocks) - 1})
    for idx in picks:
        s, e, kind, _ = blocks[idx]
        for t in sorted({s, (s + e) // 2, e - 1}):
            at = next(i for i, b in enumerate(blocks) if b[0] <= t < b[1])
            k = 2
            q = {"t": str(t), "k": k, "blockIndex": at, "nextIndexes": list(range(at + 1, min(len(blocks), at + 1 + k)))}
            if blocks[at][2] == "program":
                q["offsetMs"] = str(t - blocks[at][0])
            out.append(q)
    return out


# --- fixtures ---------------------------------------------------------------------------------------------------------


def hid(tag: int, num: int) -> str:
    return f"{tag:016x}{num:016x}"


def series_items(tag, count, rt, prefix, rts=None, year=None):
    sid = hid(0x5E, tag)
    return [
        Item(hid(prefix, i + 1), "episode", rts[i] if rts else rt, series=sid, season=1, episode=i + 1,
             premiere=f"{2000 + tag}-01-{i % 28 + 1:02d}")
        for i in range(count)
    ], sid


def films(prefix, minutes, year=2005):
    return [Item(hid(prefix, i + 1), "movie", rt * MS_MIN, premiere=f"{year + i % 9}-03-0{i % 9 + 1}") for i, rt in enumerate(minutes)]


def base_pool():
    """About 3.4 days of curated pool at 24-hour epochs: weights 1 to 3, pairs, an odd tail, a franchise, shorts."""
    a, A = series_items(1, 14, 22 * MS_MIN, 0xA1)
    b, B = series_items(2, 10, 44 * MS_MIN, 0xB1)
    c, C = series_items(3, 9, 23 * MS_MIN, 0xC1)
    d, D = series_items(4, 8, 31 * MS_MIN, 0xD1)
    fr = films(0xF1, [102, 118, 97, 125])
    franchises = {x.id: hid(0xC011, 1) for x in fr}
    loose = films(0xF2, [88, 93, 107, 111, 96, 121, 128, 84, 99, 115, 104, 90])
    shorts = films(0xF3, [7, 11, 13, 9, 14, 6])
    shorts = [Item(s.id, "movie", s.rt + 20_000 * (i % 3), premiere=s.premiere) for i, s in enumerate(shorts)]
    weights = {A: 2, B: 3, loose[0].id: 3, loose[1].id: 2, shorts[0].id: 2}
    return a + b + c + d + fr + loose + shorts, franchises, weights, {"A": A, "B": B, "C": C, "D": D}


# --- the files --------------------------------------------------------------------------------------------------------

DAYS_NOTE = (
    "Times in blocks are milliseconds since the Unix epoch. plan is the pass geometry the case was worked out with: "
    "passes false means the format 5 layout (the pool is 1.5 epochs or less); otherwise length (L), rung (Lr), m, step, "
    "periodEpochs (P), k = n - 20760, pass (p = floorDiv(k, P)), day (d = floorMod(k, P)), pos = (d * epochMs) mod L and "
    "startRun, the index in the pass cycle of the run the day starts at."
)


def plan_json(plan: Plan):
    if not plan.passes:
        return {"passes": False, "length": str(plan.length)}
    return {
        "passes": True,
        "length": str(plan.length),
        "rung": str(plan.rung),
        "m": str(plan.m),
        "step": str(plan.step),
        "periodEpochs": str(plan.P),
        "k": str(plan.k),
        "pass": str(plan.p),
        "day": str(plan.d),
        "pos": str(plan.pos),
        "startRun": plan.start_run,
        "passSeed": u64(plan.pass_seed),
    }


def day_case(name, note, st, items, n, franchises, weights, keeps, pin=None):
    pool, plan, blocks = build_day(st, items, n, franchises, weights, keeps, name, pin)
    S = st.epoch_start(n)
    E = S + st.epoch_ms
    assert blocks[0][0] == S and blocks[-1][1] == E
    for x, y in zip(blocks, blocks[1:]):
        assert x[1] == y[0], name
    return {
        "name": name,
        "note": f"{note} [{summary(plan)}]",
        "settings": settings_json(st, weights, keeps, franchises),
        "items": [item_json(i, True) for i in items],
        "n": str(n),
        "plan": plan_json(plan),
        "blocks": [block_json(b) for b in blocks],
        "queries": queries_of(st, blocks, S, E),
        "errorTimes": [str(S - 1), str(E)],
    }, plan, blocks


def summary(plan: Plan) -> str:
    if not plan.passes:
        return f"format 5 layout, L = {plan.length // MS_MIN} min"
    return (
        f"L = {plan.length // MS_MIN} min, Lr = {plan.rung // MS_MIN} min, P = {plan.P}, k = {plan.k}, p = {plan.p}, "
        f"d = {plan.d}, startRun = {plan.start_run}/{len(plan.cycle)}"
    )


def pin_unit_fixture(seed=55):
    """A pool found by search (seed 55): the off-grid fill takes several episodes of one series, and the members of that
    unit lie on both sides of the wrap of the rotated list, so reading (a) of The end of the day differs from (b), (c)."""
    r = random.Random(seed)
    its, w = [], {}
    for t in range(r.randint(2, 4)):
        eps, sid = series_items(10 + t, r.randint(3, 6), r.choice([6, 7, 8, 9]) * MS_MIN, 0x100 * (t + 1))
        its += eps
        if r.random() < 0.5:
            w[sid] = r.choice([2, 3])
    k = 0
    while sum(i.rt for i in its) * max(w.values() or [1]) < 40 * MS_HOUR:
        k += 1
        its.append(Item(hid(0x900, k), "movie", r.randint(80, 130) * MS_MIN))
    st = Settings(seed=r.randint(1, 10**6), aligned=False)
    return st, its, w, r.randint(20760, 20900)


def pin_extra_fixture(seed=2849):
    """A pool found by search (seed 2849): a grid day whose best fit leaves 30 minutes, and the extra pass finds a
    second weight copy of an ID that is already in Best. By ID it is not eligible; by position it would be."""
    r = random.Random(seed)
    its = [Item(hid(0x900, k), "movie", r.randint(155, 175) * MS_MIN) for k in range(1, r.randint(3, 9))]
    its += [Item(hid(0x700, k), "movie", r.randint(61, 90) * MS_MIN) for k in range(1, r.randint(110, 150))]
    xs = [Item(hid(0x800, k), "movie", r.randint(18, 29) * MS_MIN) for k in range(1, r.randint(2, 4))]
    its += xs
    st = Settings(seed=r.randint(1, 10**6), aligned=True)
    return st, its, {x.id: 2 for x in xs}, r.randint(20760, 20900)


def lineup_file(version=6):
    items, franchises, weights, names = base_pool()
    cases = []
    al = Settings(seed=20791, aligned=True)
    un = Settings(seed=5, aligned=False)
    keep_none: dict = {}

    def add(*args):
        args = list(args)
        args[2] = replace(args[2], version=version)
        case, plan, blocks = day_case(*args)
        cases.append(case)
        return plan, blocks

    plan, _ = add("aligned, weights 1 to 3, ORIGIN (k = 0, p = 0)", "n is the origin epoch: the first day of pass 0 at d = 0.", al, items, ORIGIN, franchises, weights, keep_none)
    add("aligned, the day after ORIGIN", "d = 1 of the same pass: the start moves by one epoch of airtime.", al, items, ORIGIN + 1, franchises, weights, keep_none)
    add("aligned, the day before ORIGIN (k = -1, p = -1)", "A negative k: floorDiv and floorMod round down, so p = -1 and d = P - 1.", al, items, ORIGIN - 1, franchises, weights, keep_none)
    add("aligned, a realistic epoch index", "Near today's index: p and d well away from 0.", al, items, 20791, franchises, weights, keep_none)
    add("off the grid, a realistic epoch index", "Not aligned: the end of the day is spread as breaks.", un, items, 20791, franchises, weights, keep_none)
    add("off the grid, the next day", "Day n + 1 in the same pass.", un, items, 20792, franchises, weights, keep_none)
    P = plan.P
    # the last day of a period (head replay) and the first day of the next pass
    add("off the grid, last day of the period (head replay)", "d = P - 1: the day reaches the end of the cycle and replays the head of the same pass.", un, items, ORIGIN + P - 1, franchises, weights, keep_none)
    add("off the grid, first day of the next pass", "d = 0 with p = 1: a new pass seed, so a new order.", un, items, ORIGIN + P, franchises, weights, keep_none)
    add("aligned, last day of the period (head replay)", "d = P - 1 on a grid: the day wraps inside the cycle.", al, items, ORIGIN + P - 1, franchises, weights, keep_none)
    add("aligned, first day of the next pass", "d = 0, p = 1, on a grid.", al, items, ORIGIN + P, franchises, weights, keep_none)
    # a pool change that moves P: drop two series so L falls below a rung
    smaller = [i for i in items if i.series not in (names["B"],)]
    add("off the grid, a pool change moves P", "The weight-3 series B is gone: L and P are smaller, so the same day n starts elsewhere.", un, smaller, ORIGIN + 9, franchises, weights, keep_none)
    add("off the grid, the same day with the full pool", "The same n as the case before, with B back.", un, items, ORIGIN + 9, franchises, weights, keep_none)
    # the straddle: an odd series with weight 2 (its last run is a single; no pair crosses a copy)
    odd, O = series_items(7, 7, 20 * MS_MIN, 0x77)
    filler = films(0x78, [95, 101, 87, 110, 93, 118, 99, 104, 91, 120, 85, 97, 106, 112, 89, 100, 94, 108, 96, 103, 111, 98])
    add("off the grid, a weight-2 odd series: no pair across a copy", "Seven 20-minute episodes pair as 3 pairs and a single; the run list is repeated twice, so the single is followed by the first pair, never paired with it.", un, odd + filler, 20800, {}, {O: 2}, keep_none)
    # the 1.5-epoch threshold, both sides (unaligned: odd milliseconds make L exactly 1.5 epochs, then 1 ms over)
    exact = films(0x90, [120] * 18)
    over = exact[:17] + [Item(exact[17].id, "movie", 2 * MS_HOUR + 1, premiere=exact[17].premiere)]
    add("threshold: L is exactly 1.5 epochs (format 5 layout)", "L = 36 h = 1.5 * epochMs: not above the threshold, so the version 5 layout, a day of its own order.", un, exact, 20791, {}, {}, keep_none)
    add("threshold: L is 1 ms over 1.5 epochs (passes)", "One film is 1 ms longer: L > 1.5 * epochMs, so passes.", un, over, 20791, {}, {}, keep_none)
    add("threshold: aligned, 36 h of slots (format 5 layout)", "Aligned: slots, not runtimes, add up to L.", al, exact, 20791, {}, {}, keep_none)
    over_al = exact + [Item(hid(0x91, 99), "movie", 25 * MS_MIN)]
    add("threshold: aligned, 30 min over (passes)", "One extra 25-minute film, one 30-minute slot over 36 h.", al, over_al, 20791, {}, {}, keep_none)
    # capped series: the share cap keeps; the rung counts the series at its cap
    cap_eps, CS = series_items(5, 40, 45 * MS_MIN, 0xCA)
    cap_films = films(0xCB, [60] * 28 + [15])
    keeps = {CS: 20 * 60 * MS_MIN}
    capped = cap_eps + cap_films
    for n in (20800, 20801):
        add(f"off the grid, a capped series at its cap (day {n})", "The 45-minute series is trimmed to 26 of 40 episodes (19.5 h) by a 20 h cap; the rung counts it at 20 h, so Lr is 48.25 h while L is 47.75 h: m = 3 where plain L gives 2.", un, capped, n, {}, {}, keeps)
    add("the capped series without its keeps", "The same pool with no keeps: the trim window does not apply and L = Lr.", un, capped, 20800, {}, {}, keep_none)
    slot_eps, SS = series_items(6, 30, 45 * MS_MIN, 0xCC)
    slot_films = films(0xCD, [60] * 30)
    add("aligned, a cap below the aligned slots", "On a 30-minute grid a 45-minute episode takes a 60-minute slot, so the kept episodes' slots exceed the cap: the rung uses the slots (Lr is never below L).", al, slot_eps + slot_films, 20800, {}, {}, {SS: 10 * 60 * MS_MIN})
    # a left-out run: a pair whose slot is longer than the epoch
    one = Settings(seed=3, aligned=True, epoch_hours=1, start="06:00")
    pair_eps, PS = series_items(8, 8, 31 * MS_MIN, 0xD8)
    short_films = films(0xD9, [25, 28, 22, 29, 26, 24, 27, 21, 23, 20])
    add("one-hour epoch, aligned: a pair with a slot over the epoch is left out", "Two 31-minute episodes pair (62 min) and take a 90-minute slot on a 30-minute grid, longer than the 60-minute epoch: left out of the cycle and of L, but the walk's clock still counts it.", one, pair_eps + short_films, 20791, {}, {}, keep_none)
    two = Settings(seed=3, aligned=False, epoch_hours=1, start="06:00")
    add("one-hour epoch, off the grid: spread end with breaks", "Short epoch, no grid: the end of the hour is filled and spread.", two, pair_eps + short_films, 20791, {}, {}, keep_none)
    base, _, _, _ = base_pool()
    for mode in ("shuffle", "chronological"):
        plain = Settings(seed=11, aligned=False, mode=mode)
        add(f"{mode} at {version}, off the grid: the layout of version 5", f"A file that says {version} lays {mode} out as version 5 does, with a pool above 1.5 epochs: no passes, and the end of the day is spread.", plain, base, 20791, {}, {}, keep_none)
    add(f"shuffle at {version}, aligned: the layout of version 5", f"Shuffle on a grid at {version}: the version 5 layout and the best fit at the end.", Settings(seed=11, aligned=True, mode="shuffle"), base, 20792, {}, {}, keep_none)
    def add_pinned(make, first_seed, name, note, pin, search=True):
        """The first seed that pins its question under the version's walk: the walk decides the order the fixture needs.
        With search off (no seed of the first 34,000 pins `extra` under the fair walk) the version 6 fixture is kept as a
        day every reading agrees on."""
        seeds = [first_seed] + ([x for x in range(1, 4000) if x != first_seed] if version >= 7 and search else [])
        for seed in seeds:
            st, its, w, n = make(seed)
            try:
                add(name, note, st, its, n, {}, w, keep_none, pin)
                return
            except SystemExit:
                if version < 7:
                    raise
        raise SystemExit(f"no seed pins {pin} at version {version}")

    add_pinned(pin_unit_fixture, 55, "off the grid, a unit straddles the wrap of the fill list (pins the unit order)", "The fill places several episodes of one series as one unit; they lie on both sides of the wrap of the rotated list, and the unit's order is the order of their indexes in that list (0 = the start run), not the order from the fill's start.", "unit")
    if version < 7:
        add_pinned(pin_extra_fixture, 2849, "aligned, a weight copy of an ID in Best is not the extra item (pins by ID)", "Best holds one copy of a weight-2 short and 30 minutes are left; the second copy would fit, but it is in Best by ID, so it is not eligible and no extra item is added.", "extra")
    else:
        st, its, w, n = pin_extra_fixture()
        add("aligned, a weight-2 short and 30 minutes left at the end of the day", "The grid day of lineup-v6.json's pinned case under the fair walk: every reading of the extra item gives this day (no seed searched pins the question under the fair walk), so the case pins nothing and keeps the day under test.", st, its, n, {}, w, keep_none)
    return cases


LADDER_E = [3_600_000, 86_400_000]


def ladder_rows():
    rows = []
    for E in LADDER_E:
        ms = sorted({1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 15, 16, 17, 20, 21, 31, 32, 33, 40, 41, 47, 48, 49, 63, 64, 65, 80, 81, 100})
        for m in ms:
            for rung in (m * E, m * E - 1, m * E - E + 1) if m > 1 else (E - 1, E):
                if rung <= 0:
                    continue
                mm, step, P = period(rung, E)
                rows.append({"epochMs": str(E), "rungMs": str(rung), "m": str(mm), "step": str(step), "periodEpochs": str(P)})
    seen, out = set(), []
    for r in rows:
        key = (r["epochMs"], r["rungMs"])
        if key not in seen:
            seen.add(key)
            out.append(r)
    return out


def compare_vectors():
    """Cross-product compares of a / u against b / v whose products pass 2^63 (a 64-bit signed compare overflows), 2^64
    and equal each other. The pairs are convergents of a continued fraction, so a * v - b * u is exactly 1 in size: the
    two products agree in their high 64 bits and differ in the low ones."""
    lim_a, lim_u = 1 << 49, 1 << 26
    cases = [
        ("a * v and b * u both above 2^63, left larger", (1 << 49) - 1, (1 << 26) - 1, (1 << 49) - 2, (1 << 26) - 1),
        ("equal fractions, both products above 2^64", ((1 << 20) + 3) << 27, (((1 << 22) + 5) << 3), ((1 << 20) + 3) << 26, ((1 << 22) + 5) << 2),
        ("a * v above 2^63, b * u below it", (1 << 40), (1 << 26) - 1, 5, 7),
    ]
    x, convergents = Fraction(8_388_608_314_159_265, 1_000_000_000), []
    h0, h1, k0, k1, y = 1, int(x), 0, 1, x
    while True:
        y = 1 / (y - int(y))
        c = int(y)
        h0, h1, k0, k1 = h1, c * h1 + h0, k1, c * k1 + k0
        if h1 >= lim_a or k1 >= lim_u:
            break
        convergents.append((h1, k1))
    for i in range(len(convergents) - 1, len(convergents) - 3, -1):
        (a, u), (b, v) = convergents[i - 1], convergents[i]
        assert a * v - b * u in (1, -1) and a * v > 1 << 63
        cases.append((f"neighbouring convergents, a * v - b * u = {a * v - b * u:+d}", a, u, b, v))
    rows = []
    for name, a, u, b, v in cases:
        assert 0 <= a < lim_a and 0 < u <= lim_u and 0 <= b < lim_a and 0 < v <= lim_u, name
        left, right = a * v, b * u
        rows.append({"name": name, "a": str(a), "u": str(u), "b": str(b), "v": str(v), "aTimesV": str(left), "bTimesU": str(right), "sign": (left > right) - (left < right)})
    assert any(int(r["aTimesV"]) >= 1 << 64 for r in rows) and all(r["sign"] in (-1, 0, 1) for r in rows)
    return rows


def lineup_json(version=6):
    cases = lineup_file(version)
    if version >= 7:
        return {
            "description": (
                "Version 7 whole days: the fair walk (docs/rules-format.md, The fair walk, version 7; "
                "docs/adr/0035-curated-fair-walk-format-7.md). The case shape is lineup-v6.json's (read its description), "
                "with settings.formatVersion 7: the same pools, settings and days laid out under the fair walk, so a "
                "port can check a composed version 7 day end to end. tag, origin, ladder and inputErrors are those of "
                "lineup-v6.json. compare: cross-product compares of a / u with b / v whose products pass 2^63 and 2^64 "
                "(aTimesV and bTimesU exact, sign of aTimesV - bTimesU); above u = 2^20 a port must compare in 128 bits."
            ),
            "source": (
                "scripts/rules-format/curated_passes_vectors.py: written from the text of docs/rules-format.md with exact "
                "fractions; the author had read the Kotlin walk first, so the independence is partial."
            ),
            "tag": {"string": TAG_TEXT, "fnv1a64": u64(TAG)},
            "origin": ORIGIN,
            "ladder": ladder_rows(),
            "inputErrors": [
                {"name": "2^24 items", "itemCount": ITEM_LIMIT},
                {"name": "2^24 + 1 items", "itemCount": ITEM_LIMIT + 1},
                {"name": "2^26 items", "itemCount": 1 << 26},
            ],
            "compare": compare_vectors(),
            "cases": cases,
        }
    return {
        "description": (
            "Version 6 whole days: curated passes (docs/rules-format.md, Curated passes, version 6; "
            "docs/adr/0034-curated-passes-format-6.md). The case shape is lineup-v5.json's, with a plan object "
            "and settings.formatVersion 6 (every case is a rules file that says 6, so it spreads the end of the day "
            "as version 5 does). settings may hold weights, keeps (the trim window's caps, ms; they also give the "
            "capped series their cap in the period) and franchises (film ID to collection ID). A block is "
            "{startMs, endMs, itemId} for a program, {startMs, endMs, slate: true} for a slate or {startMs, endMs, "
            "break: true} for a break. " + DAYS_NOTE + " ladder: the period P for a rung Lr and an epoch length, "
            "with m = ceil(Lr / epochMs) and step = max(1, highestOneBit(m) / 4). tag: the pass-seed tag, its string "
            "and fnv1a64. inputErrors: a curated day in a file that says 6 given this many items (a list of that "
            "length) is rejected before any item is read. Every case has errorTimes S - 1 and E."
        ),
        "source": (
            "scripts/rules-format/curated_passes_vectors.py: written from the text of docs/rules-format.md, not "
            "from the code that is tested. The author had read the PR 2 scheduler first, so the independence is "
            "partial; the format's readings are asserted, and each pinned case differs under the alternatives."
        ),
        "tag": {"string": TAG_TEXT, "fnv1a64": u64(TAG)},
        "origin": ORIGIN,
        "ladder": ladder_rows(),
        "inputErrors": [
            {"name": "2^24 items", "itemCount": ITEM_LIMIT},
            {"name": "2^24 + 1 items", "itemCount": ITEM_LIMIT + 1},
            {"name": "2^26 items", "itemCount": 1 << 26},
        ],
        "cases": cases,
    }


def key_order_json(version=6):
    items, franchises, weights, names = base_pool()
    vectors = []
    mh = []
    samples = [
        (M64, M64), (0x8000000000000000, 2), (M64, 1), (0, M64), (1, 1), (0x123456789ABCDEF0, 0xFEDCBA9876543210),
        (0x9E3779B97F4A7C15, 3), (0xE220A8397B1DCDAF, 1000), (0xE220A8397B1DCDAF, 1 << 20), (0x0123456789ABCDEF, 7),
    ]
    for a, b in samples:
        mh.append({"a": u64(a), "b": u64(b), "high": u64(mul_high(a, b))})
    st = Settings(seed=20791, aligned=True, version=version)
    odd, O = series_items(7, 7, 20 * MS_MIN, 0x77)

    def vec(name, note, st, items, n, franchises, weights, keeps):
        pool = trim(epoch_pool(st, items, n), n, keeps)
        plan = plan_of(st, pool, n, franchises, weights, keeps)
        assert plan.passes, name
        return {
            "name": name,
            "note": note,
            "seed": u64(st.seed),
            "n": str(n),
            "alignToGrid": str(st.aligned).lower(),
            "gridMinutes": str(st.grid_min),
            "epochHours": str(st.epoch_hours),
            "repeatGapMs": str(st.gap_ms),
            "pairUpToMs": str(st.pair_ms),
            "weights": dict(sorted(weights.items())),
            "franchises": dict(sorted(franchises.items())),
            "keeps": {k: str(v) for k, v in sorted(keeps.items())},
            "items": [item_json(i, False) for i in pool],
            "pass": {
                "k": str(plan.k),
                "p": str(plan.p),
                "day": str(plan.d),
                "periodEpochs": str(plan.P),
                "length": str(plan.length),
                "rung": str(plan.rung),
                "pos": str(plan.pos),
                "startRun": plan.start_run,
                "passSeed": u64(plan.pass_seed),
            },
            "groups": [
                {
                    "groupId": g["id"],
                    "kind": g["kind"],
                    "weight": g["weight"],
                    "key": u64(g["key"]),
                    "runCount": len(g["runs"]),
                    "start": str(g["start"]),
                    "runs": [[i.id for i in r] for r in g["runs"]],
                    "rotated": [[i.id for i in r] for r in g["rotated"]],
                    **(
                        {
                            "jitter": str(g["key"] % JIT),
                            "units": len(g["rotated"]),
                            "gapMs": str(fair_gap(len(g["rotated"]), plan.length, st.gap_ms)),
                        }
                        if version >= 7
                        else {}
                    ),
                }
                for g in plan.groups
            ],
            "cycle": [[i.id for i in r] for r in plan.cycle],
            "walk": [
                {
                    "clock": str(s["clock"]),
                    "ready": s["ready"],
                    "relaxed": s["relaxed"],
                    "chosen": s["chosen"],
                    "run": s["run"],
                    "slot": str(s["slot"]),
                    "passBefore": str(s["passBefore"]),
                    "passAfter": str(s["passAfter"]),
                    **({"wakeFirst": s["wakeFirst"]} if version >= 7 and s["relaxed"] else {}),
                }
                for s in plan.trace
            ],
        }

    vectors.append(vec("aligned, weights 1 to 3, a franchise and an odd tail", "Weights 2 and 3 repeat a group's run list; each rotation starts at mulHigh(key, runCount).", st, items, 20791, franchises, weights, {}))
    vectors.append(vec("off the grid, the same pool one pass on", "p changes, so every key and rotation changes; runs do not.", Settings(seed=20791, aligned=False, version=version), items, 20791 + 5, franchises, weights, {}))
    filler = films(0x78, [95, 101, 87, 110, 93, 118, 99, 104, 91, 120, 85, 97, 106, 112, 89, 100, 94, 108, 96, 103, 111, 98])
    vectors.append(vec("a weight-2 odd series: the single run is not paired across the copy boundary", "Runs [e1 e2] [e3 e4] [e5 e6] [e7]; the list is repeated twice, so e7 is followed by [e1 e2] (rotated), never paired with it.", Settings(seed=9, aligned=False, version=version), odd + filler, 20800, {}, {O: 2}, {}))
    vectors.append(vec("forty one-hour films: every group has one run", "A group with one run: mulHigh(key, 1) is 0 for every key, so a rotation never moves it; the order is the walk's alone.", Settings(seed=1, aligned=False, version=version), films(0x30, [60] * 40), 20800, {}, {}, {}))
    if version >= 7:
        # A deep series (60 half-hour episodes) among a few films, in a pass of about 4 days: its 60 turns need 180 hours
        # of gap in a pass of about 100, so it is saturated and its gap is 0.6 * L / u. Two weight-2 films sit half a pass
        # apart. A second case keeps every gap at 3 hours (nothing saturated) so a vector sees both sides of the rule.
        deep, D7 = series_items(9, 60, 30 * MS_MIN, 0x99)
        pool7 = deep + films(0x70, [95, 105, 88, 112, 99, 101, 93, 107, 90, 115, 97, 103])
        vectors.append(vec("a saturated deep series: its gap is 0.6 * L / u", "u * 3h is above 0.75 L for the series, so its gap is floorDiv(3 L, 5 u); the films keep 3 hours.", Settings(seed=7, aligned=False, version=version), pool7, 20800, {}, {pool7[-1].id: 2, pool7[-2].id: 2}, {}))
        loose7 = films(0x71, [92, 101, 87, 110, 95, 104, 98, 113, 89, 106, 94, 100, 91, 108, 96, 102, 99, 111, 86, 105, 97, 103, 93, 109, 88, 107, 90, 112])
        vectors.append(vec("nothing saturated: every gap is the tuning's", "Every group has few turns, so no group needs more than 0.75 L between its turns and every gap is 3 hours.", Settings(seed=8, aligned=True, version=version), loose7, 20801, {}, {loose7[0].id: 2}, {}))
    if version >= 7:
        # Two saturated series with different gaps and a few unsaturated films: at a relaxed step no group is ready and
        # two wait, and the group that aired longest ago is not the one whose gap ends first (wakeFirst), so a walk that
        # picks the relaxed group by last + gap, not by last, fails this case.
        sa, SA = series_items(11, 80, 20 * MS_MIN, 0xA9)
        sb, SB = series_items(12, 20, 41 * MS_MIN, 0xAA)
        pool_w = sa + sb + films(0x72, [95, 98, 101, 104])
        vectors.append(vec("two saturated series: the relaxed step goes to the one that aired longest ago", "Both series are saturated with gaps 3L/(5u) of different length; at a relaxed step the group with the smallest last is not the group with the smallest last + gap.", Settings(seed=14, aligned=False, version=version), pool_w, 20800, {}, {}, {}))
    desc7 = (
        "Version 7 curated passes, the fair walk: the groups and walk of a pass (docs/rules-format.md, The fair walk, version 7). "
        "The geometry, keys, runs and rotations are those of key-order-v6.json (a version 7 pass differs in the walk alone). "
        "mulHigh: as in key-order-v6.json. vectors: items, seed, n and the pass geometry as in key-order-v6.json, with the "
        "pass walked as a file that says 7. groups, in group ID order: kind, weight, key, runCount, start, runs, rotated, and "
        "for version 7 jitter (key mod 5400000), units (u = weight * runCount, the length of rotated) and gapMs (the effective "
        "repeat gap: the tuning's, or floorDiv(3 L, 5 u) when 4 u G > 3 L). cycle is the emitted runs without the left-out "
        "ones. walk lists every step as key-order-v6.json does, where passBefore and passAfter are the numerators "
        "j * 5400000 + jitter of the chosen group's tab before and after its turn (the tab is that numerator over units, "
        "compared exactly by cross multiplication)."
    )
    src7 = (
        "scripts/rules-format/curated_passes_vectors.py: written from the text of docs/rules-format.md with exact fractions; "
        "the author had read the Kotlin walk first, so the independence is partial."
    )
    if version >= 7:
        return {"description": desc7, "source": src7, "mulHigh": mh, "vectors": vectors}
    return {
        "description": (
            "Version 6 curated passes: the groups, runs and walk of a pass (docs/rules-format.md, Curated passes, version 6). "
            "mulHigh: pairs (a, b) with the high 64 bits of their exact product (Primitives). vectors: items are in the key-order "
            "shape with runtimeMs (decimal string); seed and n give the epoch index, and pass the pass geometry "
            "(k = n - ORIGIN, p, day, periodEpochs, length L, rung Lr, pos, startRun, passSeed = splitmix64((seed XOR TAG) + "
            "(p mod 2^64) * gamma)). groups, in group ID order: kind, weight, key = splitmix64(passSeed + fnv1a64(groupIdBytes)), "
            "runCount, start = mulHigh(key, runCount), runs (formed without the seed, in queue order), rotated (the runs rotated "
            "to start at start, repeated once per unit of weight). cycle is the emitted runs without the left-out ones. walk "
            "lists every step as key-order-v3.json does (clock, ready, relaxed, chosen, run, slot, passBefore, passAfter)."
        ),
        "source": (
            "scripts/rules-format/curated_passes_vectors.py: written from the text of docs/rules-format.md; the author had "
            "read the PR 2 scheduler first, so the independence is partial."
        ),
        "mulHigh": mh,
        "vectors": vectors,
    }


def repair_tail_json(version=6):
    items, franchises, weights, names = base_pool()
    un = Settings(seed=5, aligned=False, version=version)
    al = Settings(seed=20791, aligned=True, version=version)
    cases = []

    def tail_case(name, note, st, pool_items, n, frm_h, picker, keeps=None, wts=None, frs=None):
        keeps = keeps or {}
        wts = weights if wts is None else wts
        frs = franchises if frs is None else frs
        pool, plan, day = build_day(st, pool_items, n, frs, wts, keeps, name)
        S = st.epoch_start(n)
        E = S + st.epoch_ms
        from_ms = S + int(frm_h * MS_HOUR)
        by_id = {i.id: i for i in pool}
        past = []
        for s, e, kind, iid in day:
            if kind == "program" and e <= from_ms and picker(len(past)):
                past.append((by_id[iid], e))
        aired = sorted({it.id for it, _ in past})
        blocks = build_tail(st, pool, n, frs, wts, keeps, from_ms, set(aired), past, name)
        if blocks:
            assert blocks[0][0] == from_ms and blocks[-1][1] == E, name
            for x, y in zip(blocks, blocks[1:]):
                assert x[1] == y[0], name
        cases.append(
            {
                "name": name,
                "note": f"{note} [{summary(plan)}]",
                "settings": settings_json(st, wts, keeps, frs),
                "pool": [item_json(i, True) for i in pool],
                "n": str(n),
                "fromMs": str(from_ms),
                "aired": aired,
                "pastAirings": [{"itemId": it.id, "endMs": str(e)} for it, e in past],
                "sameAsDay": from_ms == S and not past,
                "blocks": [block_json(b) for b in blocks],
            }
        )
        return plan

    every = lambda _: True  # noqa: E731
    tail_case("from the day start, off the grid", "Nothing aired: the tail is the day.", un, items, 20791, 0, every, keeps={})
    tail_case("from the day start, aligned", "Nothing aired, on a grid.", al, items, 20791, 0, every)
    tail_case("mid-day, +6 h, off the grid", "What aired before +6 h is left out of the cycle by count, and breaks are planned over the rest.", un, items, 20791, 6, every)
    tail_case("mid-day, +12 h, off the grid", "As above from +12 h.", un, items, 20791, 12, every)
    tail_case("mid-day, +6 h, aligned", "From +6 h on a grid: the planned end with the best fit.", al, items, 20791, 6, every)
    tail_case("mid-day, +12 h, aligned", "From +12 h on a grid.", al, items, 20791, 12, every)
    tail_case("head replay day, +9 h", "The last day of a period, whose cycle wraps inside the day.", un, items, ORIGIN + 5 + 4 * 0, 9, every)
    return cases


def main(root: pathlib.Path):
    out = root / "docs" / "rules-format" / "vectors"
    kotlin = root / "core" / "scheduler" / "src" / "commonTest" / "kotlin" / "tv" / "stationbreak" / "core" / "scheduler" / "vectors"
    files = {
        "lineup-v6.json": ("LineupV6VectorFile", lineup_json()),
        "key-order-v6.json": ("KeyOrderV6VectorFile", key_order_json()),
        "key-order-v7.json": ("KeyOrderV7VectorFile", key_order_json(7)),
        "lineup-v7.json": ("LineupV7VectorFile", lineup_json(7)),
    }
    files["repair-tail-v6.json"] = ("RepairTailV6VectorFile", {
        "description": (
            "Version 6 tails: the rest of a day from fromMs, as a repair lays it out (layoutTail; docs/rules-format.md, "
            "Curated passes, version 6, Tails). pool is the day pool (the trim window already applied); settings.keeps count "
            "the capped series at their cap in the period only. aired is the set of item IDs the leave-out rule reads and "
            "pastAirings what aired before fromMs, each with its real end. sameAsDay: nothing aired and fromMs is the day "
            "start, so the tail is the day. blocks cover [fromMs, end of day)."
        ),
        "source": (
            "scripts/rules-format/curated_passes_vectors.py: written from the text of docs/rules-format.md; the author had read "
            "the PR 2 scheduler first, so the independence is partial."
        ),
        "cases": repair_tail_json(),
    })
    files["repair-tail-v7.json"] = ("RepairTailV7VectorFile", {
        "description": (
            "Version 7 tails: the cases of repair-tail-v6.json (read its description) laid out as a file that says 7, "
            "so the pass behind the tail is walked by the fair walk (docs/rules-format.md, The fair walk, version 7)."
        ),
        "source": (
            "scripts/rules-format/curated_passes_vectors.py: written from the text of docs/rules-format.md with exact "
            "fractions; the author had read the Kotlin walk first, so the independence is partial."
        ),
        "cases": repair_tail_json(7),
    })
    for name, (cls, data) in files.items():
        text = json.dumps(data, indent=2, ensure_ascii=False) + "\n"
        assert "$" not in text
        (out / name).write_text(text)
        body = "\n".join(("        " + ln) if ln else "" for ln in text.rstrip("\n").split("\n"))
        stem = name.replace(".json", "")
        (kotlin / f"{cls}.kt").write_text(
            "// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore\n"
            "package tv.stationbreak.core.scheduler.vectors\n\n"
            "/**\n"
            f" * The Kotlin copy of `docs/rules-format/vectors/{name}`. `VectorFilesInSyncTest` (jvmTest) fails if it\n"
            " * differs from the published file. A test in commonTest cannot read files, because linuxX64Test cannot.\n"
            " */\n"
            '@Suppress("LargeClass") // Data only: one vector file.\n'
            f"internal object {cls} {{\n"
            "    val text: String =\n"
            '        """\n'
            f"{body}\n"
            '        """.trimIndent() + "\\n"\n'
            "}\n"
        )
        print(name, len(text))


if __name__ == "__main__":
    main(pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else pathlib.Path(__file__).resolve().parents[2])
