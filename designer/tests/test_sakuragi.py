"""Keep the buildings of the academy free of copied rooms."""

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
MAIN = import_module("projects.sakuragi-academy.honkan").PLANS


class RoomsTest(TestCase):
    def test_rooms_are_not_copies(self):
        sides = [side for floors in PLANS.values() for floor in floors for side in floor]
        kinds = Counter(kind for side in sides for kind in side)
        kinds.update(kind for floor in MAIN for side in floor for kind, _ in side)
        self.assertEqual(set(kinds.values()), {1})
        self.assertLessEqual(HOMEROOMS.keys() | BEDROOMS.keys(), kinds.keys())
        for side in sides:
            self.assertLessEqual(len(HOMEROOMS.keys() & set(side)), 1, side)

    def test_sides_of_the_main_building_are_full(self):
        for n, floor in enumerate(MAIN):
            for i, side in enumerate(floor):
                # A balcony belongs to a hall that fills the same side one floor below.
                rooms = side or MAIN[n - 1][i][:1]
                self.assertEqual(sum(bays for _, bays in rooms), 4, (n, i))
                self.assertTrue(side or n, (n, i))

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

    def test_rooms_of_the_main_building_differ_in_their_furniture(self):
        self.assert_different([kind for floor in MAIN for side in floor for kind, _ in side])

    def test_rooms_of_clubs_science_and_arts_differ_in_their_furniture(self):
        floors = PLANS["clubs"] + PLANS["sciences"] + PLANS["arts"]
        self.assert_different([kind for floor in floors for side in floor for kind in side])

    def test_empty_sides_lie_above_a_hall(self):
        for key, floors in PLANS.items():
            for n, floor in enumerate(floors):
                for i, side in enumerate(floor):
                    if not side:
                        self.assertGreater(n, 0, key)
                        self.assertEqual(len(floors[n - 1][i]), 1, (key, n))

    def test_beds_are_free_above(self):
        for kind in BEDROOMS:
            room = Part(kind)
            furnish(room, 0, 0, 0, kind, "blue")
            self.assertTrue(room.beds, kind)
            for p, bed in room.beds.items():
                for x, y, z in (p, other(p, bed)):
                    self.assertNotIn((x, y + 1, z), room.blocks | room.beds, kind)
