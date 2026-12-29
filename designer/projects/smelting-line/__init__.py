"""A small works that sorts what the player pours in, smelts it and makes stone bricks at the push of a button."""

from core.project import Project

from .works import DEPTH, ENTRY, WIDTH, floor, parts

project = Project(parts, WIDTH, DEPTH, entrance=ENTRY, floor=floor, survival=True)
