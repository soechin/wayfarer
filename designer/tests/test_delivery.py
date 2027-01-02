"""Regression tests for export, implicit halves, support and reserved openings."""

import shutil
import subprocess
import sys
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest import TestCase

from components.blocks import DIR, Part, Stack
from core.build import generate, validate
from core.project import ROOT, Project, Workspace, load
from export.delivery import SPAN, batches, encode
from export.text import contents, inscribe, read, signs
from validation.geometry import Survey, decode


class DeliveryTest(TestCase):
    @classmethod
    def setUpClass(cls):
        temp = TemporaryDirectory()
        cls.addClassCleanup(temp.cleanup)
        cls.paths = Workspace("sakuragi-academy", Path(temp.name) / "designer")
        cls.paths.root.mkdir()
        for name in ("designer.py", "core", "components", "projects", "drafting", "export", "validation"):
            if name.endswith(".py"):
                shutil.copyfile(ROOT / name, cls.paths.root / name)
            else:
                shutil.copytree(ROOT / name, cls.paths.root / name)
        cls.project = load(cls.paths.name)
        cls.manifest = generate(cls.project, cls.paths)

    def test_school(self):
        self.assertEqual(len(self.manifest["components"]), 37)
        self.assertEqual(len(self.manifest["sections"]), 604)
        self.assertEqual(self.manifest["placements"], 504511)
        for file in self.paths.designs.glob("*.txt"):
            text = file.read_text(encoding="utf-8")
            key = file.stem.split("-", 1)[1]
            description = self.project.descriptions[key]
            self.assertIn("build_design", description)
            self.assertTrue(
                text.startswith("".join(f"# {s}\n" for s in description.splitlines()) + "\n# build 1\n")
            )

    def test_perimeter_follows_wall_from_gate(self):
        bodies = read(self.paths.designs / "36-perimeter.txt")
        self.assertEqual(len(bodies), 28)
        # Walk the delivered wall column by column, including the turns.
        x, z = 228, 500
        visited = set()
        corners = {}
        for body in bodies:
            blocks, _ = decode(body)
            corners.update({p: b for p, b in blocks.items() if p[0] in (0, 500) and p[1] == 4 and p[2] in (0, 500)})
            columns = {(u, v) for u, _, v in blocks}
            self.assertTrue(columns.isdisjoint(visited))
            visited.update(columns)
            while columns:
                neighbours = {(x + dx, z + dz) for dx, dz in DIR.values()} & columns
                self.assertEqual(len(neighbours), 1, (x, z))
                x, z = neighbours.pop()
                columns.remove((x, z))
        self.assertEqual((x, z), (273, 500))
        self.assertEqual(len(visited), 4 * 500 - 45)
        self.assertEqual(corners[0, 4, 0], "sea_lantern")
        for x, z in ((0, 500), (500, 0), (500, 500)):
            self.assertEqual(corners[x, 4, z], "stone_brick_slab")

    def test_route_keeps_whole_runs_within_limits(self):
        wall = Part("wall")
        for i, x in enumerate((0, 1, 2, 2 + SPAN)):
            wall.runs[x, 0] = i
        for x, z in reversed(wall.runs):
            wall.box(x, 0, z, x, 1, z, "bricks")
        # The first cut is for the item limit, the second for distance.
        self.assertEqual(
            [[x for x, _, _ in group] for group, _ in batches(wall, {}, 5)],
            [[0, 0, 1, 1], [2, 2], [2 + SPAN, 2 + SPAN]],
        )
        with self.assertRaisesRegex(ValueError, "exceeds the section limits"):
            list(batches(wall, {}, 1))
        del wall.runs[0, 0]
        with self.assertRaisesRegex(ValueError, "Missing route"):
            list(batches(wall, {}, 5))

    def test_route_includes_bed_head_in_span(self):
        deck = Part("deck")
        deck.put(0, 0, 0, "stone")
        deck.bed(SPAN - 1, 1, 0, "east", "red")
        deck.runs = {(0, 0): 0, (SPAN - 1, 0): 1}
        self.assertEqual([group for group, _ in batches(deck, {}, 5)], [deck.blocks, deck.beds])
        deck.runs[SPAN - 1, 0] = 0
        with self.assertRaisesRegex(ValueError, "exceeds the section limits"):
            list(batches(deck, {}, 5))

    def test_comment_reader(self):
        with TemporaryDirectory() as tmp:
            path = Path(tmp) / "design.txt"
            path.write_text("# Notes\n# build 1: deck\n# Extra\nstone at=1,0,1\n# build 2\nstone at=1,1,1\n")
            self.assertEqual(read(path), ["stone at=1,0,1", "stone at=1,1,1"])
            path.write_text("# Directions\nstone at=1,0,1\n")
            self.assertEqual(read(path), ["stone at=1,0,1"])
            path.write_text("# build 2\nstone at=1,0,1\n")
            with self.assertRaisesRegex(ValueError, "Expected # build"):
                read(path)

    def test_translation(self):
        manifest = self.manifest
        with TemporaryDirectory() as tmp:
            folder = Path(tmp) / "translated"
            result = subprocess.run(
                [
                    sys.executable,
                    "-B",
                    str(self.paths.root / "designer.py"),
                    "section",
                    self.paths.name,
                    "--export",
                    str(folder),
                    "--origin",
                    "-250",
                    "64",
                    "-500",
                ],
                capture_output=True,
                text=True,
                check=True,
            )
            self.assertIn("0,69,-179", result.stdout)
            self.assertIn("-126..-74,65,-434..-412", result.stdout)
            outputs = sorted(folder.glob("*.txt"))
            self.assertEqual(len(outputs), len(manifest["sections"]))
            grouped = {}
            for path, row in zip(outputs, manifest["sections"], strict=True):
                key = row["file"]
                if key not in grouped:
                    grouped[key] = read(self.paths.designs / key)
                source = grouped[key][row["build"] - 1]
                planned, holes = decode(source)
                blocks, opens = decode(path.read_text())
                self.assertEqual(len(blocks), row["count"])
                self.assertEqual({(x - 250, y + 64, z - 500): b for (x, y, z), b in planned.items()}, blocks)
                self.assertEqual({(x - 250, y + 64, z - 500) for x, y, z in holes}, opens)
            single = subprocess.check_output(
                [
                    sys.executable,
                    "-B",
                    str(self.paths.root / "designer.py"),
                    "section",
                    self.paths.name,
                    "1",
                    "--origin",
                    "-250",
                    "64",
                    "-500",
                ],
                text=True,
            )
            self.assertEqual(outputs[0].read_text(), single)

    def test_hole_survives_compression(self):
        points = {(x, y, z): "bricks" for x in range(5) for y in range(3) for z in range(2)}
        doors = [(3, 1, 0), (3, 2, 0)]
        for p in doors:
            points.pop(p)
        self.assertEqual(decode(encode(points, doors)), (points, set(doors)))

    def test_unsupported(self):
        with self.assertRaisesRegex(ValueError, "unsupported section"):
            Survey(self.project).consume("stone at=0,0,0;1,1,0", "test")

    def test_plants_need_soil(self):
        for ground, plant in (("moss_block", "poppy"), ("oak_planks", "red_candle")):
            survey = Survey(Project(list, 1, 1))
            survey.consume(f"{ground} at=0,0,0\n{plant} at=0,1,0", "test")
            survey.inspect()
        survey = Survey(Project(list, 1, 1))
        survey.consume("oak_planks at=0,0,0\npoppy at=0,1,0", "test")
        with self.assertRaisesRegex(ValueError, "soil"):
            survey.inspect()

    def test_cactus_stands_alone_on_sand(self):
        for body, problem in (
            ("sand at=1,0,1\ncactus at=1,1..2,1\ncactus_flower at=1,3,1", None),
            ("stone at=1,0,1\ncactus at=1,1,1", "soil"),
            ("sand at=0..1,0,1\ncactus at=1,1,1\nstone at=0,1,1", "beside a block"),
            ("stone at=0,0..1,1\nsand at=1,1,1", "falling"),
        ):
            survey = Survey(Project(list, 3, 3))
            survey.consume(body, "test")
            if problem:
                with self.assertRaisesRegex(ValueError, problem):
                    survey.inspect()
            else:
                survey.inspect()

    def test_lamps_stand_on_a_whole_block(self):
        for thing in ("lantern", "white_candle", "stone_pressure_plate"):
            for floor, stands in (("oak_planks", True), ("oak_slab", False)):
                survey = Survey(Project(list, 1, 1))
                survey.consume(f"{floor} at=0,0,0\n{thing} at=0,1,0", "test")
                if stands:
                    survey.inspect()
                else:
                    with self.assertRaisesRegex(ValueError, "support"):
                        survey.inspect()

    def test_hanging_lantern_needs_a_block_above(self):
        for ceiling, hangs in (("oak_slab at=0,2,0", True), ("oak_planks at=1,2,0", False)):
            survey = Survey(Project(list, 2, 1))
            survey.consume(f"oak_planks at=0..1,0,0;1,1,0\nlantern[hanging=true] at=0,1,0\n{ceiling}", "test")
            if hangs:
                survey.inspect()
            else:
                with self.assertRaisesRegex(ValueError, "support"):
                    survey.inspect()

    def test_start_has_to_be_within_reach(self):
        for start, reached in (((2, 0, 0), True), ((4, 0, 0), False)):
            survey = Survey(Project(list, 5, 1, entrance=(0, 0, 0), start=start))
            survey.consume("stone at=0..4,0,0\nstone at=3,1..3,0", "test")
            if reached:
                survey.inspect()
            else:
                with self.assertRaisesRegex(ValueError, "start"):
                    survey.inspect()

    def test_text_of_signs_travels_in_comments(self):
        texts = {(1, 2, 3): ("櫻城學園", "Library: 1 F"), (0, 1, 0): ("Gate",)}
        body = inscribe("stone at=1,0,1", texts)
        self.assertEqual(body, "# sign 1,2,3: 櫻城學園 | Library: 1 F\n# sign 0,1,0: Gate\nstone at=1,0,1")
        with TemporaryDirectory() as tmp:
            path = Path(tmp) / "design.txt"
            path.write_text("# build 1\n" + body, encoding="utf-8")
            self.assertEqual(signs(path), texts)
            self.assertEqual(read(path), ["stone at=1,0,1"])

    def test_changed_text_of_a_sign_is_stale(self):
        def parts():
            hut = Part("hut")
            hut.box(0, 0, 0, 0, 2, 0, "bricks")
            hut.sign(0, 2, 1, "south", "Hut")
            yield hut

        with TemporaryDirectory() as tmp:
            paths = Workspace("hut", Path(tmp))
            project = Project(parts, 1, 2)
            generate(project, paths)
            validate(project, paths)
            file = paths.designs / "01-hut.txt"
            file.write_text(file.read_text().replace(": Hut", ": Cave"))
            with self.assertRaisesRegex(ValueError, "Texts of the signs"):
                validate(project, paths)

    def test_signs_fit_and_hang_on_a_wall(self):
        def survey(side, *lines):
            hut = Part("hut")
            hut.box(1, 0, 1, 1, 2, 1, "bricks")
            hut.sign(1, 2, 2, side, *lines)
            result = Survey(Project(list, 3, 3))
            result.record(hut)
            result.consume(encode(hut.blocks, []), "hut")
            return result

        survey("south", "櫻" * 10, "m" * 15, "3", "4").inspect()
        for lines in (("櫻" * 11,), ("m" * 16,), ("",), (), tuple("12345")):
            with self.assertRaisesRegex(ValueError, "text of a sign"):
                survey("south", *lines)
        with self.assertRaisesRegex(ValueError, "wall of a sign"):
            survey("east", "Hut").inspect()
        hut = Part("hut")
        hut.put(1, 1, 1, "bricks")
        with self.assertRaisesRegex(ValueError, "sign in a block"):
            hut.sign(1, 1, 1, "south", "Hut")
        hut.put(1, 1, 2, "cherry_wall_sign[facing=south]")
        with self.assertRaisesRegex(ValueError, "signs without a text"):
            Survey(Project(list, 3, 3)).record(hut)

    def test_signs_are_in_nobodys_way(self):
        survey = Survey(Project(list, 3, 3, entrance=(0, 0, 1)))
        survey.consume("stone at=0..2,0,0..2\nstone at=1,1..2,0;1,1..2,2", "test")
        survey.consume("cherry_wall_sign[facing=south] at=1,1..2,1", "test")
        survey.targets.append(("test", "end", (2, 0, 1)))
        survey.inspect()

    def test_what_lies_in_containers_travels_in_comments(self):
        stored = {(1, 2, 3): (Stack(0, "sand", 18), Stack(4, "paper", 1, "Not for sale")), (0, 1, 0): (Stack(8),)}
        body = inscribe("stone at=1,0,1", {(5, 1, 5): ("Gate",)}, stored)
        lines = ["# holds 1,2,3: 0 18 sand | 4 1 paper Not for sale", "# holds 0,1,0: 8 closed", "stone at=1,0,1"]
        self.assertEqual(body.splitlines(), ["# sign 5,1,5: Gate", *lines])
        with TemporaryDirectory() as tmp:
            path = Path(tmp) / "design.txt"
            path.write_text("# build 1\n" + body, encoding="utf-8")
            self.assertEqual(contents(path), stored)
            self.assertEqual(signs(path), {(5, 1, 5): ("Gate",)})
            self.assertEqual(read(path), ["stone at=1,0,1"])
            path.write_text("# holds 1,2,3: 0 sand", encoding="utf-8")
            with self.assertRaisesRegex(ValueError, "0 sand"):
                contents(path)

    def test_changed_contents_of_a_container_are_stale(self):
        def parts():
            hut = Part("hut")
            hut.put(0, 0, 0, "barrel[facing=south]")
            hut.fill(0, 0, 0, Stack(0, "bread", 5))
            yield hut

        with TemporaryDirectory() as tmp:
            paths = Workspace("hut", Path(tmp))
            project = Project(parts, 1, 1)
            generate(project, paths)
            validate(project, paths)
            file = paths.designs / "01-hut.txt"
            file.write_text(file.read_text().replace("0 5 bread", "0 6 bread"))
            with self.assertRaisesRegex(ValueError, "What lies in the containers"):
                validate(project, paths)

    def test_contents_fit_into_the_container(self):
        def record(block, *stacks):
            hut = Part("hut")
            hut.put(0, 0, 0, block)
            hut.fill(0, 0, 0, *stacks)
            Survey(Project(list, 1, 1)).record(hut)

        record("hopper[facing=down]", Stack(0, "sand", 64), Stack(4, "sand"))
        record("crafter[orientation=east_up]", Stack(0, "sand"), Stack(8))
        with self.assertRaisesRegex(ValueError, "no container"):
            record("stone", Stack(0, "sand"))
        for stacks in ((), (Stack(5, "sand"),), (Stack(1, "sand"), Stack(1, "sand"))):
            with self.assertRaisesRegex(ValueError, "slots"):
                record("hopper[facing=down]", *stacks)
        for stack in (Stack(0, "sand", 0), Stack(0, "sand", 65), Stack(0)):
            with self.assertRaisesRegex(ValueError, "stack"):
                record("hopper[facing=down]", stack)

    def test_redstone_needs_a_floor_or_a_wall(self):
        project = Project(list, 3, 3)
        for block in ("redstone_wire", "redstone_torch", "repeater[facing=west,delay=2]", "comparator[facing=west]"):
            survey = Survey(project)
            survey.consume(f"stone at=1,0,1\n{block} at=1,1,1", "test")
            survey.inspect()
            survey = Survey(project)
            survey.consume(f"stone at=1,0,1;2,0..1,1\n{block} at=1,2,1\noak_slab at=1,1,1", "test")
            with self.assertRaisesRegex(ValueError, "support"):
                survey.inspect()
        for block in ("redstone_wall_torch[facing=east]", "stone_button[face=wall,facing=east]"):
            survey = Survey(project)
            survey.consume(f"stone at=1,0..1,1\n{block} at=2,1,1", "test")
            survey.inspect()
            survey = Survey(project)
            survey.consume(f"stone at=2,0,1\n{block} at=2,1,1", "test")
            with self.assertRaisesRegex(ValueError, "torch or button"):
                survey.inspect()

    def test_bed_head(self):
        survey = Survey(self.project)
        survey.consume("stone at=1..2,0,1\nred_bed[facing=east] at=1,1,1", "test")
        with self.assertRaisesRegex(ValueError, "collision"):
            survey.consume("stone at=2,1,1", "test")

    def test_opening(self):
        survey = Survey(self.project)
        survey.consume("stone at=1,0,1\nopen at=1,1..2,1", "test")
        with self.assertRaisesRegex(ValueError, "collision"):
            survey.consume("stone at=1,1,1", "test")

    def test_bad_directions_and_ranges(self):
        for value in ("oak_stairs at=1,0,1", "air at=1,1,1", "stone at=2..1,0,1", "stone at=1,0,1;1,0,1"):
            with self.assertRaises(ValueError):
                decode(value)
