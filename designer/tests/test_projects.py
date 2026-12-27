"""Exercise the public entry point with two independent projects in an empty copy."""

import shutil
import subprocess
import sys
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest import TestCase
from xml.etree import ElementTree as ET

from core.project import ROOT

THEME = """
from components.blocks import Part
from core.project import Project

def parts():
    deck = Part("deck")
    deck.tile(0, 0, 6, 2, "{material}")
    deck.marker("platform", 4, 0, 1)
    yield deck

project = Project(parts, 7, 3, entrance=(0,0,0), batch={batch}, descriptions={{'deck': '{name}'}})
"""


class ProjectsTest(TestCase):
    def setUp(self):
        temp = TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name) / "designer"
        shutil.copytree(
            ROOT,
            self.root,
            ignore=shutil.ignore_patterns(
                "projects", "reports", "designs", "drawings", "__pycache__", ".ruff_cache"
            ),
        )
        (self.root / "projects").mkdir()
        (self.root / "projects/__init__.py").touch()
        for name, material, batch in [("pier", "oak_planks", 10), ("stone-court", "andesite", 21)]:
            directory = self.root / "projects" / name
            directory.mkdir()
            (directory / "__init__.py").write_text(THEME.format(name=name, material=material, batch=batch))

    def cli(self, *args, ok=True):
        result = subprocess.run(
            [sys.executable, "-B", str(self.root / "designer.py"), *args],
            cwd=self.root.parent,
            text=True,
            capture_output=True,
            check=False,
        )
        self.assertEqual(result.returncode == 0, ok, result.stderr)
        return result.stdout

    def test_multiple_projects(self):
        self.assertEqual(self.cli("list").splitlines(), ["pier", "stone-court"])
        self.cli("generate", "--all")
        pier = self.root / "designs/pier/01-deck.txt"
        court = self.root / "designs/stone-court/01-deck.txt"
        self.assertEqual(pier.read_text().count("# build"), 3)
        self.assertEqual(court.read_text().count("# build"), 1)
        self.assertIn("# pier\n", pier.read_text())
        self.assertNotIn("andesite", pier.read_text())
        self.assertIn("andesite", court.read_text())
        self.cli("validate", "--all")
        self.cli("draw", "--all")
        for name in ("pier", "stone-court"):
            ET.parse(self.root / "drawings" / name / "01-deck.svg")
        court.write_text("damaged")
        self.cli("validate", "--all", ok=False)
        self.cli("generate", "pier")
        self.assertEqual(court.read_text(), "damaged")
        self.cli("generate", "../pier", ok=False)
        self.cli("draw", "unknown", ok=False)

    def test_generation_failure_keeps_prior_files(self):
        self.cli("generate", "pier")
        target = self.root / "designs/pier/01-deck.txt"
        before = target.read_bytes()
        project = self.root / "projects/pier/__init__.py"
        project.write_text(project.read_text().replace("deck.tile(0, 0", "deck.tile(9, 0"))
        self.cli("generate", "pier", ok=False)
        self.assertEqual(target.read_bytes(), before)
