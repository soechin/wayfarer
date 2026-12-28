"""Furniture placed in room coordinates, shared by every kind of room."""

from components.blocks import DIR, LIGHT, PITCH, between, facing

from .model import TRIM, WOOD, P

AWAY = {"north": "south", "south": "north", "east": "west", "west": "east"}
# No leaves of the game are red, so wool stands for the foliage of a maple.
MAPLE = ("orange_wool", "red_wool", "yellow_wool", "orange_wool")
# The letters of a picture.
WOOLS = {
    "w": "white_wool",
    "a": "gray_wool",
    "k": "black_wool",
    "r": "red_wool",
    "n": "brown_wool",
    "o": "orange_wool",
    "y": "yellow_wool",
    "l": "lime_wool",
    "g": "green_wool",
    "s": "light_blue_wool",
    "b": "blue_wool",
    "v": "purple_wool",
    "m": "magenta_wool",
    "p": "pink_wool",
}


def crown(radius, layers):
    """Offsets and wool of a round maple crown, widest at the bottom."""
    for h in range(layers):
        reach = (radius - h) ** 2 + 1
        for i in between(-radius, radius):
            for j in between(-radius, radius):
                if i * i + j * j <= reach:
                    yield i, j, h, MAPLE[(i * 3 + j * 5 + h) % 4]


def dome(radius):
    """Offsets of a hollow half sphere, a little flatter than a true one."""
    top = {}
    for i in between(-radius, radius):
        for j in between(-radius, radius):
            room = radius * radius + 1 - i * i - j * j
            if room >= 0:
                top[i, j] = int((room / 1.6) ** 0.5)
    for (i, j), high in top.items():
        # Each column reaches down to the top of its lowest neighbour, so the shell holds together.
        low = min(top.get((i + di, j + dj), 0) for di, dj in DIR.values())
        for h in between(min(low, high), high):
            yield i, j, h


class Room:
    """U runs east along the windows and V runs from the windows to the corridor doors.

    A reversed room lies south of its corridor, so V then runs north.
    """

    def __init__(self, a, x, floor, z, color, reverse=False):
        self.a, self.x, self.y, self.z = a, x, floor, z
        self.sign = -1 if reverse else 1
        self.front = "north" if reverse else "south"
        self.back = AWAY[self.front]
        self.accent = color + "_concrete"

    def line(self, u, v, U, V, block, low=1, high=1):
        k, K = sorted((self.z + self.sign * v, self.z + self.sign * V))
        self.a.box(self.x + u, self.y + low, k, self.x + U, self.y + high, K, block)

    def item(self, u, v, block, h=1):
        self.line(u, v, u, v, block, h, h)

    def items(self, points, block, h=1):
        for u, v in points:
            self.item(u, v, block, h)

    def bench(self, u, v, length, block=WOOD):
        self.line(u, v, u + length - 1, v, block)

    def seat(self, u, v, back=None, block=None, h=1):
        """A chair with its backrest on the given side."""
        self.item(u, v, facing(block or P["seat"], back or self.front), h)

    def books(self, u, v, length, high=3):
        self.line(u, v, u + length - 1, v, "bookshelf", 1, high)

    def desk(self, u, v, toward="east", top=None):
        """A pupil's desk with the chair behind it."""
        dx, dz = DIR[toward]
        self.item(u, v, P["desk"])
        self.seat(u - dx, v - dz, AWAY[toward])
        if top:
            self.item(u, v, top, 2)

    def bed(self, u, v, toward, color, h=1):
        """The foot is at this place and the head one step on."""
        self.a.bed(self.x + u, self.y + h, self.z + self.sign * v, toward, color)

    def loft(self, u, v, toward, color, climb, wood=WOOD, under=None):
        """A bed on a shelf at the wall. Drawers climb to its foot, since the AI takes no ladder."""
        dx, dz = DIR[toward]
        self.items([(u, v), (u + dx, v + dz)], wood, 3)
        self.bed(u, v, toward, color, 4)
        for high, (i, j) in enumerate(climb, 1):
            self.line(i, j, i, j, wood, 1, high)
        if under:
            self.bed(u, v, toward, under)

    def floor(self, u, v, U, V, block):
        """Recolour the floor. Lamps in it also light the storey below."""
        for i in between(u, U):
            for j in between(v, V):
                p = self.x + i, self.y, self.z + self.sign * j
                if self.a.blocks.get(p) != LIGHT:
                    self.a.put(*p, block)

    def clear(self, u, v, U, V, high=2):
        """Open a way through furniture."""
        k, K = sorted((self.z + self.sign * v, self.z + self.sign * V))
        self.a.clear(self.x + u, self.y + 1, k, self.x + U, self.y + high, K)

    def picture(self, u, v, top, rows, across="u", colors=WOOLS):
        """One letter for each block, from the top row down. A dot leaves the place empty."""
        for down, row in enumerate(rows):
            for i, letter in enumerate(row):
                if letter != ".":
                    place = (u + i, v) if across == "u" else (u, v + i)
                    self.item(*place, colors[letter], top - down)

    def gallery(self, right, rail):
        """Open the ceiling. A balcony stays in front of the doors of the next storey."""
        k, K = sorted((self.z, self.z + self.sign * 10))
        self.a.clear(self.x, self.y + PITCH, k, self.x + right, self.y + PITCH, K)
        self.line(0, 11, right, 11, TRIM, PITCH, PITCH)
        self.line(0, 11, right, 11, rail, PITCH + 1, PITCH + 1)

    def chandelier(self, u, v, h, chain):
        """Four lamps on golden arms below a chain that ends at this height."""
        self.line(u - 2, v, u + 2, v, "gold_block", h, h)
        self.line(u, v - 2, u, v + 2, "gold_block", h, h)
        self.items([(u - 2, v), (u + 2, v), (u, v - 2), (u, v + 2), (u, v)], LIGHT, h - 1)
        if chain > h:
            self.line(u, v, u, v, "iron_bars", h + 1, chain)

    def mark(self, label, u, v):
        """Name the room on the drawings and demand a way to this place."""
        self.a.marker(label, self.x + u, self.y, self.z + self.sign * v)


def tatami(r, right):
    """Straw mats with dark seams between them."""
    r.floor(0, 0, right, 11, "bamboo_planks")
    for u in range(4, right, 6):
        r.floor(u, 0, u, 11, "dark_oak_planks")
