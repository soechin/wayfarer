"""A works that makes hoppers out of raw iron and of bamboo that it grows itself."""

from core.project import Project

from .works import DEPTH, ENTRY, WIDTH, floor, parts

project = Project(parts, WIDTH, DEPTH, entrance=ENTRY, floor=floor, survival=True)
