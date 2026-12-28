"""Names on doors and entrances. The table of labels has their texts, with a dot between two lines."""

from .labels import labels, names

DOT = "\N{KATAKANA MIDDLE DOT}"


def plate(a, x, y, z, side, *keys, **values):
    """A sign with the texts of these labels, one below the other."""
    a.sign(x, y, z, side, *(line for key in keys for line in labels[key].format(**values).split(DOT)))


def entrance(a, x, z, side, y=3):
    """The name of a building beside its door."""
    a.sign(x, y, z, side, labels["sign.school"], names[a.name])


def room(a, x, y, z, side, kind, upstairs=False):
    """The name of a room beside its door. Upstairs the door leads to the balcony of a high hall."""
    plate(a, x, y, z, side, "room." + kind, *["sign.balcony"] * upstairs)


def storey(a, x, y, z, side, number):
    """Which floor of which building this is."""
    a.sign(x, y, z, side, names[a.name], labels["sign.storey"].format(number))
