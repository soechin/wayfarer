"""Sakuragi Academy, a project package loaded by the designer CLI."""

from core.project import Project

from .campus import campus
from .labels import descriptions
from .model import CFG, floor


def draw(folder, manifest, output):
    from .atlas import atlas

    atlas(folder, manifest, output)


project = Project(
    campus,
    CFG["size"],
    CFG["size"],
    entrance=(250, 0, 500),
    floor=floor,
    batch=CFG["batch"],
    descriptions=descriptions,
    draw=draw,
)
