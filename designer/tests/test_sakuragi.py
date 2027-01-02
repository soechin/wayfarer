"""Keep the buildings of the academy free of copied rooms."""

from collections import Counter
from importlib import import_module
from itertools import combinations
from unittest import TestCase

from components.blocks import PITCH, facing
from export.delivery import other

BEDROOMS = import_module("projects.sakuragi-academy.bedrooms").BEDROOMS
HOMEROOMS = import_module("projects.sakuragi-academy.homerooms").HOMEROOMS
Part = import_module("projects.sakuragi-academy.model").Part
furnish = import_module("projects.sakuragi-academy.rooms").furnish
PLANS = import_module("projects.sakuragi-academy.wings").PLANS
MAIN = import_module("projects.sakuragi-academy.honkan").PLANS
LABELS = import_module("projects.sakuragi-academy.labels")
buildings = import_module("projects.sakuragi-academy.campus").buildings
MODELS = import_module("projects.sakuragi-academy.exhibition").MODELS
library = import_module("projects.sakuragi-academy.library").library
STREET = import_module("projects.sakuragi-academy.street")
project = import_module("projects.sakuragi-academy").project
# Open places without a door. The signs to the bridges hang in the buildings at their ends.
NAMELESS = {"sakura-avenue", "fountain-plaza", "blossom-quadrangle", "skybridges", "gardens", "perimeter"}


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
        self.assert_unlike(layouts)

    def assert_unlike(self, layouts):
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

    def test_floors_of_the_library_differ(self):
        floors = {n: set() for n in range(3)}
        for (x, y, z), block in library().blocks.items():
            if y < 18 and y % PITCH and 218 < x < 282 and 76 < z < 124:
                floors[y // PITCH].add(((x, y % PITCH, z), block))
        self.assert_unlike(floors)

    def test_models_in_the_exhibition_differ(self):
        models = {}
        for build in MODELS:
            model = Part("model")
            build(model, 10, 10)
            models[build.__name__] = set(model.blocks.items())
        self.assert_unlike(models)


class SignsTest(TestCase):
    @classmethod
    def setUpClass(cls):
        cls.parts = {part.name: part for part in buildings()}

    def assert_named(self, part, floor, kind):
        name = tuple(LABELS.labels["room." + kind].split("\N{KATAKANA MIDDLE DOT}"))
        found = {lines[: len(name)] for (_, y, _), lines in part.signs.items() if y // PITCH == floor}
        self.assertIn(name, found, (part.name, floor, kind))

    def test_every_room_has_a_sign_on_its_floor(self):
        for key, floors in PLANS.items():
            for n, floor in enumerate(floors):
                for side, below in zip(floor, floors[n - 1], strict=True):
                    # The upper doors of a high hall have its name, too.
                    for kind in side or below:
                        self.assert_named(self.parts[key], n, kind)
        for n, floor in enumerate(MAIN):
            for side, below in zip(floor, MAIN[n - 1], strict=True):
                for kind, _ in side or below:
                    self.assert_named(self.parts["honkan-and-clock"], n, kind)

    def test_marked_places_have_a_sign_with_their_name(self):
        for key in ("library", "exhibition-hall", "botanical-house"):
            part = self.parts[key]
            for label, (_, y, _) in part.destinations:
                if label != key:
                    self.assert_named(part, y // PITCH, label)

    def test_buildings_have_their_name_on_both_sides(self):
        for key, part in self.parts.items():
            self.assertEqual(not part.signs, key in NAMELESS, key)
            # The gate has the name of the school, and every shed says whose bicycles stand there.
            if key in NAMELESS | {"front-gate", "bicycle-sheds"}:
                continue
            names = {part.blocks[p] for p, lines in part.signs.items() if lines[-1] == LABELS.names[key]}
            wanted = {"south"} if key == "baseball" else {"north", "south"}
            self.assertEqual(names, {facing("cherry_wall_sign", side) for side in wanted}, key)


class StreetTest(TestCase):
    @classmethod
    def setUpClass(cls):
        cls.street, *cls.shops = STREET.town()

    def test_store_lies_right_across_from_the_gate(self):
        store = next(shop for shop in self.shops if shop.name == "convenience-store")
        xs = [x for x, _, _ in store.blocks]
        doors = [x for x, _, _ in store.doors]
        paint = [(x, z) for (x, _, z), block in self.street.blocks.items() if block == STREET.PAINT]
        bars = [x for x, z in paint if z == STREET.ROAD[0] + 3 and abs(x - STREET.GATE) < 10]
        for row in (xs, doors, bars):
            self.assertEqual(min(row) + max(row), 2 * project.entrance[0])

    def test_doors_of_the_store_open_by_themselves(self):
        store = next(shop for shop in self.shops if shop.name == "convenience-store")
        self.assertTrue(store.doors)
        for (x, y, z), door in store.doors.items():
            self.assertTrue(door.startswith("iron_door["))
            for way in (-1, 1):
                self.assertEqual(store.blocks[x, y, z + way], "stone_pressure_plate")

    def test_every_shop_has_its_name_toward_the_road(self):
        for shop in self.shops:
            named = {shop.blocks[p] for p, lines in shop.signs.items() if lines[0] == LABELS.names[shop.name]}
            self.assertEqual(named, {facing("cherry_wall_sign", "north")}, shop.name)

    def test_street_keeps_clear_of_the_campus(self):
        edge = project.entrance[2]
        # Only leaves reach over the wall.
        for part in (self.street, *self.shops):
            inside = {block for (_, _, z), block in part.blocks.items() if z <= edge}
            self.assertLessEqual(inside, {"cherry_leaves"}, part.name)

    def test_player_starts_between_store_and_crossing(self):
        x, y, z = project.start
        self.assertEqual((x, y), (STREET.GATE, 0))
        self.assertIn(z, range(STREET.FAR[0], STREET.FRONT))
