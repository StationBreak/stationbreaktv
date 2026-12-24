# Independent reference for FillerPackerTest's golden vectors, written from ADR-0037 section 4 alone.
# Run: python3 -I reference.py   (prints the walk orders, gap packings and pickOne results the test pins)
M = (1 << 64) - 1


def splitmix64(x):
    z = (x + 0x9E3779B97F4A7C15) & M
    z = ((z ^ (z >> 30)) * 0xBF58476D1CE4E5B9) & M
    z = ((z ^ (z >> 27)) * 0x94D049BB133111EB) & M
    return z ^ (z >> 31)


def fnv1a64(text):
    h = 0xCBF29CE484222325
    for b in text.encode("ascii"):
        h = ((h ^ b) * 0x100000001B3) & M
    return h


SEED, START, MINUTE = 7, 1760000000000, 60000
POOL_A = [(1, 1), (2, 2), (3, 3), (4, 5), (5, 10)]  # (id, minutes)
POOL_B = [(2, 2), (3, 3), (4, 5), (5, 10)]


def walk(start, pool):
    base = splitmix64((SEED + start) & M)
    return sorted((splitmix64(base ^ fnv1a64("%032x" % n)), n, m) for n, m in pool)


def pack(start, end, pool):
    order, cursor, out = walk(start, pool), start, []
    while True:
        took = False
        for _, n, m in order:
            if m * MINUTE <= end - cursor:
                out.append((n, (cursor - start) // MINUTE, (cursor - start) // MINUTE + m))
                cursor += m * MINUTE
                took = True
        if not took or cursor >= end:
            return out, (end - cursor) // MINUTE


for gap in (7, 13, 29):
    print("A", gap, pack(START, START + gap * MINUTE, POOL_A))
for gap in (1, 4, 9, 17):
    print("B", gap, pack(START, START + gap * MINUTE, POOL_B))
print("walk A at start", [n for _, n, _ in walk(START, POOL_A)])
print("walk A at start+30m", [n for _, n, _ in walk(START + 30 * MINUTE, POOL_A)])
for room in (1, 2, 3, 6, 60):
    fits = [n for _, n, m in walk(START, POOL_B) if m <= room]
    print("pickOne B room", room, fits[0] if fits else None)
