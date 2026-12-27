"""Coordinates and material vocabulary of the two city grids."""

from components.blocks import LIGHT, Part, facing

# Site dimensions in blocks. The bend is tangent to the plaza and the north wall.
EDGE = 240
RADIUS = 80
WALL = 2
TANGENT = WALL + RADIUS
SUMMIT = 220
AVENUE = 120
RIVER = 148
BANKS = RIVER - 5, RIVER + 5
CLOCK = 92
LEVELS = (90, 130, 170, 200)
ENTRY = (AVENUE, 0, EDGE)
GATES = (("south", AVENUE, 0, 213), ("clock", CLOCK, 130, 40), ("cloud", 207, 170, 40))

INK = "deepslate_tiles"
SLATE = "polished_deepslate"
TEAL = "dark_prismarine"
PATINA = "waxed_oxidized_cut_copper"
COPPER = "waxed_cut_copper"
CREAM = "smooth_sandstone"
IVORY = "smooth_quartz"
WINDOW = "cyan_stained_glass"
SUN = "yellow_stained_glass"
BRASS = "gold_block"
RUST = "red_terracotta"
BLUE = "cyan_terracotta"
STONE = "polished_andesite"
DECK = "spruce_planks"
TRAIL = "bamboo_planks"
RAIL = "dark_oak_fence"
BEAM = "dark_oak_planks"

PAVING = {
    INK, SLATE, TEAL, PATINA, COPPER, CREAM, IVORY, BRASS, RUST, BLUE, STONE, LIGHT,
    DECK, TRAIL, BEAM, "stone_bricks", "smooth_stone", "birch_planks",
}


def floor(block, _y):
    return block in PAVING


def attached(name):
    part = Part(name)
    part.attach = True
    return part


def workshop(a, x, y, z):
    """A counter with a usable face to the south."""
    for i, b in enumerate((facing("barrel", "south"), "crafting_table", facing("furnace", "south"))):
        a.put(x + i, y + 1, z, b)
    a.marker("workbench", x + 1, y, z + 1)


def rail(a, x, y, z):
    a.put(x, y, z, RAIL)
    if (x + z) % 11 == 0:
        a.put(x, y, z, BEAM)
        a.put(x, y + 1, z, LIGHT)
