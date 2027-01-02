"""Read back what the game would load, and check the states that a design file does not mention."""

import gzip
import io
import json
import struct
import zlib
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest import TestCase
from zipfile import ZipFile

from components.blocks import Part, Stack, facing
from core.build import generate
from core.project import Project, Workspace
from export.anvil import LONG_ARRAY, NUMBERS, SECTOR, indices
from export.world import SETTLING, finished, place, release, save, settings

GAME = {"id": "9.9", "name": "9.9", "world_version": 9999, "series_id": "main", "stable": True}
WIDTH, DEPTH = 7, 21


def parts():
    """A walk with a hut on it, and a basin that the player fills."""
    deck = Part("deck")
    deck.tile(0, 0, WIDTH - 1, DEPTH - 1, "oak_planks")
    deck.box(1, 1, 1, 1, 1, 3, "oak_fence")
    deck.put(2, 1, 1, facing("chest", "south"))
    deck.put(3, 1, 1, "oak_leaves")
    deck.put(4, 1, 1, facing("oak_stairs", "north"))
    deck.box(5, 1, 14, 5, 2, 14, "red_mushroom_block")
    deck.beds[5, 1, 2] = facing("red_bed", "north")
    deck.ring(1, 5, 3, 7, "stone", 1)
    deck.box(1, 1, 10, 1, 3, 10, "stone")
    deck.box(4, 1, 10, 4, 3, 10, "stone")
    deck.box(2, 3, 10, 3, 3, 10, "stone")
    for x in (2, 3):
        deck.door(x, 0, 10, "south")
    deck.sign(1, 2, 11, "south", "Hut", "櫻")
    deck.put(5, 1, 6, facing("hopper", "down"))
    deck.fill(5, 1, 6, Stack(0, "sand", 18), Stack(1, "paper", 1, "Filter"))
    deck.put(5, 1, 8, "crafter[orientation=east_up]")
    deck.fill(5, 1, 8, Stack(2), Stack(8))
    deck.put(5, 1, 18, "redstone_torch")
    deck.put(6, 1, 18, "redstone_wire")
    deck.put(6, 1, 17, "comparator[facing=south,mode=subtract]")
    deck.extras.append(("Fill with water", "2,1,6"))
    yield deck


def load(data):
    f = io.BytesIO(data)

    def number(form):
        return struct.unpack(">" + form, f.read(struct.calcsize(">" + form)))[0]

    def text():
        return f.read(number("H")).decode()

    def payload(tag):
        if tag in NUMBERS:
            return number(NUMBERS[tag])
        if tag == 8:
            return text()
        if tag == 9:
            kind = number("b")
            return [payload(kind) for _ in range(number("i"))]
        if tag == 10:
            result = {}
            while kind := number("b"):
                name = text()
                result[name] = payload(kind)
            return result
        count = number("i")
        return [number({11: "i", 12: "Q"}[tag]) for _ in range(count)]

    kind, name = number("b"), text()
    if name:
        raise ValueError("The root has no name")
    result = payload(kind)
    if f.read():
        raise ValueError("Data behind the end")
    return result


class WorldTest(TestCase):
    @classmethod
    def setUpClass(cls):
        temp = TemporaryDirectory()
        cls.addClassCleanup(temp.cleanup)
        paths = Workspace("small-hut", Path(temp.name))
        project = Project(parts, WIDTH, DEPTH, entrance=(3, 0, DEPTH - 1))
        with ZipFile(save(project, paths, generate(project, paths), GAME)) as archive:
            cls.files = {name.removeprefix("small-hut/"): archive.read(name) for name in archive.namelist()}

    def chunk(self, x, z):
        data = self.files[f"dimensions/minecraft/overworld/region/r.{x // 32}.{z // 32}.mca"]
        self.assertEqual(len(data) % SECTOR, 0)
        at = 4 * (x % 32 + 32 * (z % 32))
        start = SECTOR * int.from_bytes(data[at : at + 3], "big")
        size, codec = struct.unpack_from(">IB", data, start)
        self.assertLessEqual(size + 4, SECTOR * data[at + 3])
        self.assertEqual(codec, 2)
        chunk = load(zlib.decompress(data[start + 5 : start + 4 + size]))
        self.assertEqual((chunk["xPos"], chunk["zPos"]), (x, z))
        return chunk

    def section(self, x, y, z):
        """The section around a position of the design, and the number of the block in it."""
        x, y, z = x - 3, y + 64, z - (DEPTH - 1)
        chunk = self.chunk(x // 16, z // 16)
        n = next(i for i, s in enumerate(chunk["sections"]) if s["Y"] == y // 16)
        return chunk, n, (x % 16, y % 16, z % 16)

    def block(self, *p):
        chunk, n, (u, h, v) = self.section(*p)
        states = chunk["sections"][n]["block_states"]
        kinds = states["palette"]
        bits = max(4, (len(kinds) - 1).bit_length())
        word, shift = divmod(h * 256 + v * 16 + u, 64 // bits)
        found = kinds[states["data"][word] >> shift * bits & (1 << bits) - 1 if "data" in states else 0]
        return found["id"].removeprefix("minecraft:"), found.get("properties", {})

    def completed(self, *p):
        chunk, n, (u, h, v) = self.section(*p)
        return u | h << 4 | v << 8 in chunk["PostProcessing"][n]

    def test_settings(self):
        level = load(gzip.decompress(self.files["level.dat"]))["Data"]
        self.assertEqual((level["LevelName"], level["DataVersion"]), ("Small Hut", 9999))
        self.assertEqual(level["Version"]["Name"], "9.9")
        self.assertEqual((level["spawn"]["pos"], level["spawn"]["yaw"]), ([0, 64, 16], 180))
        world = load(gzip.decompress(self.files["data/minecraft/world_gen_settings.dat"]))
        layers = world["data"]["dimensions"]["minecraft:overworld"]["generator"]["settings"]["layers"]
        self.assertEqual(sum(layer["height"] for layer in layers), 128)

    def test_ground_continues_below_the_design(self):
        below = [self.block(2, y, 2)[0] for y in (0, -1, -2, -3, -4, -127, -128)]
        self.assertEqual(below, ["oak_planks", "grass_block", "dirt", "dirt", "stone", "stone", "bedrock"])
        self.assertEqual(self.block(2, 20, 2)[0], "air")

    def test_states_of_furniture(self):
        self.assertEqual(self.block(5, 1, 2), ("red_bed", {"facing": "north", "part": "foot"}))
        self.assertEqual(self.block(5, 1, 1), ("red_bed", {"facing": "north", "part": "head"}))
        self.assertEqual(self.block(3, 1, 1), ("oak_leaves", {"persistent": "true"}))
        self.assertEqual(self.block(2, 1, 1), ("chest", {"facing": "south"}))
        chunk, _, _ = self.section(2, 1, 1)
        self.assertEqual(chunk["block_entities"], [{"id": "minecraft:chest", "x": -1, "y": 65, "z": -19}])

    def test_sign_has_its_text_in_the_middle(self):
        self.assertEqual(self.block(1, 2, 11), ("cherry_wall_sign", {"facing": "south"}))
        chunk, _, _ = self.section(1, 2, 11)
        sign = {"id": "minecraft:sign", "x": -2, "y": 66, "z": -9, "is_waxed": 1}
        self.assertIn({**sign, "front_text": {"messages": ["", "Hut", "櫻", ""]}}, chunk["block_entities"])

    def test_containers_hold_what_the_design_says(self):
        chunk, _, _ = self.section(5, 1, 6)
        hopper = {"id": "minecraft:hopper", "x": 2, "y": 65, "z": -14, "TransferCooldown": SETTLING}
        sand = {"Slot": 0, "id": "minecraft:sand", "count": 18}
        paper = {"Slot": 1, "id": "minecraft:paper", "count": 1, "components": {"minecraft:custom_name": "Filter"}}
        self.assertIn({**hopper, "Items": [sand, paper]}, chunk["block_entities"])
        crafter = {"id": "minecraft:crafter", "x": 2, "y": 65, "z": -12, "Items": [], "disabled_slots": [2, 8]}
        self.assertIn(crafter, chunk["block_entities"])

    def test_redstone_wakes_with_the_chunk(self):
        self.assertEqual(self.block(5, 1, 18), ("redstone_torch", {"lit": "false"}))
        self.assertEqual(self.block(6, 1, 17), ("comparator", {"facing": "south", "mode": "subtract"}))
        chunk, _, _ = self.section(5, 1, 18)
        waking = {(tick["i"], tick["x"], tick["y"], tick["z"], tick["t"]) for tick in chunk["block_ticks"]}
        self.assertEqual(
            waking, {("minecraft:redstone_torch", 2, 65, -2, 1), ("minecraft:comparator", 3, 65, -3, 1)}
        )

    def test_project_chooses_survival(self):
        for survival, expected in ((False, (1, "peaceful")), (True, (0, "normal"))):
            level = load(gzip.decompress(settings("Hut", GAME, (0, 64, 0), 0, survival)["level.dat"]))["Data"]
            self.assertEqual((level["GameType"], level["difficulty_settings"]["difficulty"]), expected)

    def test_game_completes_shapes_and_water(self):
        self.assertEqual(self.block(2, 1, 6)[0], "water")
        for p in ((1, 1, 1), (4, 1, 1), (2, 1, 6), (5, 1, 14), (6, 1, 18)):
            self.assertTrue(self.completed(*p), p)
        for p in ((2, 1, 1), (3, 1, 1), (5, 1, 2), (2, 1, 5)):
            self.assertFalse(self.completed(*p), p)

    def test_double_doors_open_from_the_middle(self):
        for x, hinge in ((2, "right"), (3, "left")):
            for y, half in ((1, "lower"), (2, "upper")):
                self.assertEqual(
                    self.block(x, y, 10), ("dark_oak_door", {"facing": "south", "half": half, "hinge": hinge})
                )
        for side, step in (("north", (1, 0)), ("east", (0, 1)), ("west", (0, -1))):
            door = facing("oak_door", side)
            pair = finished({(0, 0, 0): door, (step[0], 0, step[1]): door})
            self.assertIn("hinge=left", pair[0, 0, 0])
            self.assertIn("hinge=right", pair[step[0], 0, step[1]])

    def test_numbers_do_not_cross_words(self):
        tag, data = indices([1, 16] + [0] * 11 + [3], 17)
        self.assertEqual((tag, struct.unpack(">2Q", data)), (LONG_ARRAY, (1 | 16 << 5, 0 | 3 << 5)))

    def test_player_starts_outside_the_entrance(self):
        for entrance, origin, spawn, yaw in (
            ((5, 0, 20), (-5, 64, -20), (0, 64, 16), 180),
            ((5, 0, 0), (-5, 64, 0), (0, 64, -16), 0),
            ((0, 0, 9), (0, 64, -9), (-16, 64, 0), -90),
            ((10, 0, 9), (-10, 64, -9), (16, 64, 0), 90),
            (None, (-5, 64, -20), (0, 64, 16), 180),
        ):
            self.assertEqual(place(Project(parts, 11, 21, entrance=entrance)), (origin, spawn, yaw))

    def test_player_starts_on_the_given_floor(self):
        project = Project(parts, 11, 21, entrance=(5, 0, 15), start=(6, 0, 19))
        self.assertEqual(place(project), ((-5, 64, -15), (1, 65, 4), 180))

    def test_version_comes_from_the_checkout(self):
        with TemporaryDirectory() as folder:
            root = Path(folder)
            (root / "gradle.properties").write_text("loom_version=1\nminecraft_version=9.9\n")
            with self.assertRaisesRegex(ValueError, "gradlew build"):
                release(root)
            for version in ("9.8", "9.9"):
                jar = root / f".gradle/loom-cache/{version}/minecraft-common-ab12-{version}.jar"
                jar.parent.mkdir(parents=True)
                with ZipFile(jar, "w") as out:
                    out.writestr("version.json", json.dumps({"id": version}))
            self.assertEqual(release(root), {"id": "9.9"})
