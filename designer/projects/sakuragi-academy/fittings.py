"""Furniture placed in room coordinates, shared by every kind of room."""

from components.blocks import DIR, LIGHT, between, facing

from .model import WOOD, P

AWAY = {"north": "south", "south": "north", "east": "west", "west": "east"}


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

    def mark(self, label, u, v):
        """Name the room on the drawings and demand a way to this place."""
        self.a.marker(label, self.x + u, self.y, self.z + self.sign * v)
