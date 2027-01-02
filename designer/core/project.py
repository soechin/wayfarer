"""Discover trusted project packages and keep their outputs separate."""

import re
from collections.abc import Callable, Iterable
from dataclasses import dataclass, field
from importlib import import_module
from pathlib import Path

from components.blocks import MAX_BATCH, Part

ROOT = Path(__file__).resolve().parents[1]
SLUG = re.compile(r"[a-z0-9]+(?:[-_][a-z0-9]+)*")


@dataclass(frozen=True)
class Project:
    parts: Callable[[], Iterable[Part]]
    width: int
    depth: int
    entrance: tuple[int, int, int] | None = None
    # The floor block on which the player of the saved world starts. Without one they start outside the entrance.
    start: tuple[int, int, int] | None = None
    floor: Callable[[str, int], bool] = lambda block, y: y == 0
    batch: int = MAX_BATCH
    descriptions: dict[str, str] = field(default_factory=dict)
    draw: Callable | None = None
    # Whether the player of the saved world lives in it, with monsters, instead of only looking at it.
    survival: bool = False

    def __post_init__(self):
        if min(self.width, self.depth, self.batch) < 1 or self.batch > MAX_BATCH:
            raise ValueError("Invalid project size or batch size")


@dataclass(frozen=True)
class Workspace:
    name: str
    root: Path = ROOT

    def __post_init__(self):
        if not SLUG.fullmatch(self.name):
            raise ValueError(f"Invalid project name {self.name!r}")

    @property
    def designs(self):
        return self.root / "designs" / self.name

    @property
    def reports(self):
        return self.root / "reports" / self.name

    @property
    def drawings(self):
        return self.root / "drawings" / self.name


def available():
    return sorted(
        p.parent.name for p in (ROOT / "projects").glob("*/__init__.py") if SLUG.fullmatch(p.parent.name)
    )


def load(name):
    if name not in available():
        raise ValueError(f"Unknown project {name!r}. Available projects include {', '.join(available())}")
    return import_module(f"projects.{name}").project
