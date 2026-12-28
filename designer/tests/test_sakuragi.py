"""Keep the class buildings and residences of the academy free of copied rooms."""

from collections import Counter
from importlib import import_module
from itertools import combinations
from unittest import TestCase

from export.delivery import other

BEDROOMS = import_module("projects.sakuragi-academy.bedrooms").BEDROOMS
HOMEROOMS = import_module("projects.sakuragi-academy.homerooms").HOMEROOMS
Part = import_module("projects.sakuragi-academy.model").Part
furnish = import_module("projects.sakuragi-academy.rooms").furnish
PLANS = import_module("projects.sakuragi-academy.wings").PLANS


class RoomsTest(TestCase):
    def test_rooms_are_not_copies(self):
        sides = [side for floors in PLANS.values() for floor in floors for side in floor]
        kinds = Counter(kind for side in sides for kind in side)
        self.assertEqual(set(kinds.values()), {1})
        self.assertLessEqual(HOMEROOMS.keys() | BEDROOMS.keys(), kinds.keys())
        for side in sides:
            self.assertLessEqual(len(HOMEROOMS.keys() & set(side)), 1, side)

    def assert_different(self, kinds):
        layouts = {}
        for kind in kinds:
            room = Part(kind)
            furnish(room, 0, 0, 0, kind, "blue")
            layouts[kind] = set((room.blocks | room.beds).items())
        for (first, a), (second, b) in combinations(layouts.items(), 2):
            # At least half of all blocks in either room are unlike the other.
            self.assertGreaterEqual(2 * len(a ^ b), len(a | b), (first, second))

    def test_homerooms_differ_in_their_furniture(self):
        self.assert_different(HOMEROOMS)

    def test_bedrooms_differ_in_their_furniture(self):
        self.assert_different(BEDROOMS)

    def test_beds_are_free_above(self):
        for kind in BEDROOMS:
            room = Part(kind)
            furnish(room, 0, 0, 0, kind, "blue")
            self.assertTrue(room.beds, kind)
            for p, bed in room.beds.items():
                for x, y, z in (p, other(p, bed)):
                    self.assertNotIn((x, y + 1, z), room.blocks | room.beds, kind)
