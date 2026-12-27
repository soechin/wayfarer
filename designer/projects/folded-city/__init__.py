"""The Folded City."""

from core.project import Project

from .fold import bend, canal, surface
from .haven import lookout, village
from .labels import descriptions
from .model import EDGE, ENTRY, GATES, LEVELS, floor
from .streets import gardens, station, traffic
from .towers import PLAIN, WALL_TOWERS, fallen, upright
from .transit import gallery, gate, river_bridges, switchbacks, viaduct


def parts():
    yield surface()
    yield canal()
    yield river_bridges()
    yield bend()
    for tower in PLAIN:
        yield upright(tower)
    yield station()
    yield gardens()
    yield traffic()
    yield viaduct()
    for y in LEVELS:
        row = [t for t in WALL_TOWERS if t.street == y]
        yield gallery(y, [(t.x - t.radius - 1, t.x + t.radius + 1) for t in row])
        for tower in row:
            yield fallen(tower)
        if y == LEVELS[0]:
            yield village()
            yield switchbacks()
        if y == 130:
            yield lookout()
    for checkpoint in GATES:
        yield from gate(*checkpoint)


def draw(folder, manifest, output):
    from .atlas import atlas

    atlas(folder, manifest, output)


project = Project(parts, EDGE + 1, EDGE + 1, entrance=ENTRY, floor=floor, descriptions=descriptions, draw=draw)
