"""The construction sequence. Each component owns its complete footprint."""

from .exhibition import exhibition
from .greenhouse import greenhouse
from .grounds import (
    avenue,
    boundary,
    cycle_sheds,
    forecourt,
    gardens,
    gate,
    gatehouse,
    paths,
    quadrangle,
)
from .halls import auditorium, japanese, refectory
from .honkan import main_hall
from .library import library
from .model import CFG
from .sports import baseball, stadium, swimming, training
from .street import town
from .wings import bridges, wing

LOCAL = {
    "walkways",
    "gardens",
    "skybridges",
    "bicycle-sheds",
    "track-and-field",
    "baseball",
    "sakura-avenue",
    "south-street",
}


def buildings():
    yield gate()
    yield avenue()
    yield forecourt()
    yield main_hall()
    yield quadrangle()
    for spec in CFG["wings"]:
        yield wing(*spec)
    yield bridges()
    yield library()
    yield refectory()
    yield exhibition()
    yield auditorium(True)
    yield auditorium(False)
    yield japanese("tea-house", 250, 21, 13, 18)
    yield japanese("kyudo", 61, 65, 36, 26)
    yield japanese("dojo", 439, 65, 36, 26)
    yield greenhouse()
    yield swimming()
    yield training(False)
    yield training(True)
    yield stadium()
    yield baseball()
    yield cycle_sheds()
    yield gatehouse()
    yield gardens()
    yield boundary()


def campus():
    occupied = set()
    entries = []
    for part in buildings():
        for x, y, z in part.doors:
            if y == 1 and (x, 0, z - 1) in part.steps:
                entries.append((x, z - 1, -1))
            if y == 1 and (x, 0, z + 1) in part.steps:
                entries.append((x, z + 1, 1))
        for p in part.blocks:
            if p[1] == 0:
                occupied.add(p)
        part.local = part.name in LOCAL
        part.attach = part.name == "skybridges"
        yield part
    paving = paths(occupied, entries)
    paving.local = True
    yield paving
    for part in town():
        part.local = part.name in LOCAL
        yield part
