"""Schedule attached blocks before closing doorways. Encode disjoint cuboids."""

import heapq
import re
from collections import defaultdict

from components.blocks import DIR, MAX_BATCH

# Design choice. Finish nearby outdoor sections before walking to another
# group of trees or fences. More sections keep long paths local.
SPAN = 96


def adjacent(p):
    x, y, z = p
    return ((x, y - 1, z), (x - 1, y, z), (x + 1, y, z), (x, y, z - 1), (x, y, z + 1), (x, y + 1, z))


def other(p, block):
    x, y, z = p
    if "_door[" in block:
        return x, y + 1, z
    if "_bed[" in block:
        dx, dz = DIR[re.search(r"facing=(\w+)", block)[1]]
        return x + dx, y, z + dz


def numbered(part, world):
    # A seed touches terrain or a finished component. Prefer low neighbours
    # and nearby strips to keep the player on the working floor.
    todo = part.blocks | part.beds
    if len(todo) != len(part.blocks) + len(part.beds):
        raise ValueError("Bed overlaps furniture in " + part.name)
    frontier = []
    outdoor = part.local

    def offer(p):
        x, y, z = p
        if p in todo:
            b = todo.pop(p)
            zone = (z // 64, x // 64) if outdoor else (0, 0)
            heapq.heappush(frontier, (zone, y, z // 12, x // 16, z, x, b))

    for p in list(todo):
        if p[1] == 0 or (part.attach and any(q in world for q in adjacent(p))):
            offer(p)
    while frontier:
        _, y, _, _, z, x, b = heapq.heappop(frontier)
        p = x, y, z
        yield p, b
        for q in adjacent(p):
            offer(q)
    if todo:
        raise ValueError((part.name, "floating blocks", len(todo), list(todo.items())[:5]))


def batches(part, world, batch_size):
    limit = batch_size
    if not 1 <= limit <= MAX_BATCH:
        raise ValueError("Invalid section size")
    # Distribute the last few placements among the floors of large buildings.
    # Keep doors separate even if the entire finishing pass is small.
    if not part.blocks:
        raise ValueError(f"Empty component {part.name}")
    if not part.local:
        total = len(part.blocks) + len(part.beds)
        parts = (total + limit - 1) // limit
        limit = (total + parts - 1) // parts
    by_level = defaultdict(list)
    for p in part.doors:
        by_level[p[1]].extend([p, other(p, part.doors[p])])
    batch = {}
    openings = []
    left = right = start = end = low = high = 0
    for p, b in numbered(part, world):
        x, y, z = p
        if batch and part.local and (
            max(right, x) - min(left, x) >= SPAN
            or max(end, z) - min(start, z) >= SPAN
            or max(high, y) - min(low, y) >= SPAN
        ):
            yield batch, openings
            batch, openings = {}, []
        if not batch:
            left = right = x
            start = end = z
            low = high = y
        if part.local:
            left, right = min(left, x), max(right, x)
            start, end = min(start, z), max(end, z)
            low, high = min(low, y), max(high, y)
        for level in list(by_level):
            if p[1] >= level:
                openings.extend(by_level.pop(level))
        batch[p] = b
        if len(batch) == limit:
            yield batch, openings
            batch, openings = {}, []
    if batch:
        yield batch, openings
    if by_level:
        raise ValueError("Unreserved doors")
    # Close the highest storey first, the external threshold last.
    doors = sorted(part.doors.items(), key=lambda t: -t[0][1])
    limit = batch_size
    for i in range(0, len(doors), limit):
        yield dict(doors[i : i + limit]), []


def intervals(coords):
    start = end = None
    for n in sorted(coords):
        if start is not None and n != end + 1:
            yield start, end
            start = None
        if start is None:
            start = n
        end = n
    if start is not None:
        yield start, end


def compress(positions):
    # Merge runs across rows, then identical rectangles across floors.
    rows, planes, columns = defaultdict(list), defaultdict(list), defaultdict(list)
    for x, y, z in positions:
        rows[y, z].append(x)
    for (y, z), xs in sorted(rows.items()):
        for xr in intervals(xs):
            planes[y, xr].append(z)
    for (y, xr), zs in planes.items():
        for zr in intervals(zs):
            columns[xr, zr].append(y)
    for (xr, zr), ys in columns.items():
        for yr in intervals(ys):
            yield ",".join(str(i) if i == j else f"{i}..{j}" for i, j in (xr, yr, zr))


def encode(batch, openings):
    blocks = defaultdict(list)
    if openings:
        blocks["open"] = openings
    for p, b in batch.items():
        blocks[b].append(p)
    return "\n".join(b + " at=" + ";".join(compress(points)) for b, points in blocks.items())


def bounds(points):
    return [[min(seq), max(seq)] for seq in zip(*points)]
