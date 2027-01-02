"""Materials and circulation specific to the school."""

import json
from pathlib import Path

from components.blocks import PITCH
from components.blocks import Part as BasePart

CFG = json.loads(Path(__file__).with_name("campus.json").read_text(encoding="utf-8"))
P = CFG["palette"]
TRIM = P["trim"]
WOOD = P["timber"]
ROOF = P["roof"]
# The levels of the lecture hall. No other floor uses this block.
RISER = "polished_granite"


class Part(BasePart):
    def __init__(self, name):
        super().__init__(name, timber=WOOD)


WALKABLE = {
    "smooth_stone",
    "polished_diorite",
    "polished_andesite",
    "polished_blackstone",
    "stone_bricks",
    "white_concrete",
    "oak_planks",
    "dark_oak_planks",
    "birch_planks",
    "light_blue_concrete",
    "blue_concrete",
    "brown_terracotta",
    "bamboo_planks",
    "green_concrete",
    "red_terracotta",
    "cyan_terracotta",
    "sea_lantern",
    "gold_block",
    "pink_terracotta",
    "smooth_quartz",
    "quartz_block",
    "bricks",
    "moss_block",
    "smooth_sandstone",
    "lime_terracotta",
    "green_terracotta",
    "orange_terracotta",
    "black_concrete",
    # The road.
    "blackstone_slab",
    "smooth_quartz_slab",
    "snow_block",
    *P.values(),
}


def floor(block, y):
    if block == RISER:
        return True
    return block in WALKABLE and (y % PITCH == 0 or y == 2 and block == "dark_oak_planks")
