"""The building that the classes turn into a festival."""

from components.blocks import LIGHT, facing

from .model import P

# Hashes are cardboard. One way leads from the gap in the west to the one in the east.
MAZE = (
    ".....#.........#.......#...",
    ".#####.###.#####.#.###.#.#.",
    ".....#.#.#...#...#.#...#.#.",
    ".###.#.#.###.#.###.###.#.##",
    ".#.#.......#.....#...#.#...",
    ".#.#################.#.#.#.",
    ".#.....#.....#.....#.#.#.#.",
    ".###.###.###.#.###.#.#.###.",
    ".....#...#.#.#...#.#.#.....",
    ".#####.###.#.###.#.#.#####.",
    ".#.....#.........#...#.....",
    "##.#####################.##",
)


def haunted(r):
    # Visitors enter in the west and wind through five dark chambers to the east.
    # Dim lights in each chamber keep monsters from spawning.
    r.line(0, 0, 26, 11, "black_wool", 5, 5)
    r.line(0, 0, 26, 0, "black_wool", 1, 4)
    r.line(0, 1, 0, 11, "black_wool", 1, 4)
    r.line(0, 12, 26, 12, "black_concrete", 1, 5)
    for u in (2, 24):
        r.clear(u, 12, u, 12, 3)
        r.item(u - 1, 13, facing("jack_o_lantern", "south"))
    for n, u in enumerate((5, 10, 15, 20)):
        r.line(u, 1, u, 11, "black_concrete", 1, 4)
        v = 10 if n % 2 else 1
        r.clear(u, v, u, v + 1, 3)
    # Graves, a web-hung store, a class of pumpkins, a well with a ghost and a coffin.
    for v in (3, 6):
        r.item(3, v, "mossy_cobblestone")
        r.item(3, v, "stone_brick_wall", 2)
        r.item(3, v + 1, "moss_block")
    r.item(1, 1, facing("jack_o_lantern", "south"))
    r.items([(6, 3), (9, 6), (6, 9), (9, 11)], "cobweb", 4)
    r.items([(9, 8), (9, 9)], "bone_block")
    r.items([(9, 4), (7, 11)], "soul_lantern")
    for v in (3, 6):
        r.item(12, v, P["desk"])
        r.item(12, v + 1, facing("carved_pumpkin", "north"))
    r.item(14, 5, "soul_lantern")
    r.line(16, 5, 18, 7, "mossy_cobblestone")
    r.item(17, 6, "cauldron")
    r.line(18, 4, 18, 4, "white_wool", 1, 2)
    r.item(19, 9, "soul_lantern")
    r.line(23, 3, 23, 5, "dark_oak_planks")
    r.item(23, 3, "white_wool", 2)
    r.items([(22, 3), (24, 3)], "soul_lantern")
    r.items([(21, 1), (26, 8)], "cobweb", 4)
    r.mark("haunted", 13, 9)


def gallery(r):
    # Shoot at targets between the prizes from behind a striped counter.
    for u in range(13):
        color = "orange_wool" if u % 2 else "white_wool"
        r.item(u, 8, color, 5)
        r.item(u, 9, color, 5)
    r.line(0, 9, 11, 9, "birch_planks")
    r.items([(2, 9), (6, 9), (10, 9)], facing("dispenser", "north"), 2)
    r.line(1, 1, 11, 1, "spruce_planks", 1, 2)
    r.line(1, 2, 11, 2, "spruce_planks")
    prizes = ("red_wool", "target", "yellow_wool", "light_blue_wool", "target", "pink_wool")
    for u in range(1, 12):
        r.item(u, 1, prizes[u % 6], 3)
        if u % 2:
            r.item(u, 2, prizes[(u + 1) % 6], 2)
    r.mark("gallery", 6, 11)


def cafe(r):
    # Pink and white tiles, cakes on the counter and a table at every window.
    for u in range(27):
        for v in range(13):
            r.floor(u, v, u, v, "pink_terracotta" if (u + v) % 2 else "smooth_quartz")
    for u in (2, 7, 12, 17):
        for v in (2, 7):
            r.item(u, v, "cherry_fence")
            r.item(u, v, "white_carpet" if v == 2 else "pink_carpet", 2)
            r.seat(u - 1, v, "west", "cherry_stairs")
            r.seat(u + 1, v, "east", "cherry_stairs")
    r.line(22, 2, 22, 10, "cherry_planks")
    r.items([(22, 3), (22, 6), (22, 9)], "cake", 2)
    r.items([(22, 4), (22, 8)], "lantern", 2)
    r.line(26, 1, 26, 4, "cherry_planks")
    r.items([(26, 1), (26, 3)], "brewing_stand", 2)
    r.item(26, 6, facing("smoker", "west"))
    r.item(26, 7, "cauldron")
    r.line(26, 9, 26, 11, "black_concrete", 2, 4)
    r.item(26, 10, "pink_concrete", 3)
    for u in range(0, 27):
        r.item(u, 12, ("pink_wool", "white_wool", "magenta_wool")[u % 3], 5)
    r.mark("cafe", 14, 10)


def maze(r):
    # Cardboard walls, open to the lamps above.
    for v, row in enumerate(MAZE):
        for u, cell in enumerate(row):
            if cell == "#":
                r.line(u, v, u, v, "packed_mud", 1, 3)
    for u in (1, 23):
        r.item(u, 11, "orange_concrete", 3)
        r.item(u + 2, 11, "orange_concrete", 3)
    r.mark("maze", 12, 4)


def concert(r):
    # Bands play in the west. Loudspeakers and coloured lamps frame the stage.
    r.line(0, 1, 5, 11, "dark_oak_planks")
    for v in range(1, 12):
        r.line(0, v, 0, v, ("magenta_wool", "purple_wool", "blue_wool")[v % 3], 2, 5)
    r.item(2, 6, "note_block", 2)
    r.items([(2, 5), (2, 7)], "cauldron", 2)
    r.item(1, 6, "gold_block", 2)
    for v in (1, 10):
        r.line(4, v, 5, v + 1, "black_concrete", 2, 4)
        r.line(5, v, 5, v + 1, "note_block", 3, 3)
    for v in (4, 6, 8):
        r.item(4, v, facing("lightning_rod", "up"), 2)
    r.items([(5, 3), (5, 6), (5, 9)], LIGHT, 5)
    r.items([(5, 4), (5, 8)], "magenta_stained_glass", 5)
    r.items([(5, 5), (5, 7)], "yellow_stained_glass", 5)
    r.line(7, 1, 7, 11, "iron_bars")
    r.line(21, 0, 25, 0, "birch_planks")
    r.items([(21, 0), (23, 0)], "magenta_wool", 2)
    r.items([(22, 0), (25, 0)], "white_wool", 2)
    r.line(26, 3, 26, 9, "spruce_slab")
    r.mark("concert", 14, 6)


def fortune(r):
    # A purple tent under gold stars with a crystal on the table.
    for u in (0, 12):
        r.line(u, 0, u, 12, "purple_wool", 1, 5)
    r.line(1, 0, 11, 0, "purple_wool", 1, 1)
    r.line(1, 0, 11, 0, "purple_wool", 5, 5)
    r.items([(3, 0), (9, 0)], "purple_wool", 2)
    r.line(3, 3, 9, 8, "blue_wool", 5, 5)
    r.items([(4, 4), (7, 3), (8, 6), (5, 7)], "gold_block", 5)
    r.item(6, 5, LIGHT, 5)
    r.floor(4, 3, 8, 7, "purple_concrete")
    r.line(5, 5, 7, 5, "dark_oak_planks")
    r.item(6, 5, "amethyst_block", 2)
    r.items([(5, 5), (7, 5)], "purple_candle", 2)
    r.seat(6, 4, "north", "dark_oak_stairs")
    r.seat(6, 6, "south", "dark_oak_stairs")
    r.line(2, 1, 3, 1, "bookshelf", 1, 2)
    r.items([(1, 9), (1, 11), (11, 9)], "red_carpet")
    r.mark("fortune", 6, 10)


def backstage(r):
    # Costumes on rails, lit mirrors and crates of props.
    for v in (4, 8):
        r.line(3, v, 8, v, "spruce_fence")
        for u in range(3, 9):
            r.item(u, v, ("red_wool", "light_blue_wool", "yellow_wool", "magenta_wool")[(u + v) % 4], 2)
    r.line(0, 1, 0, 10, "birch_planks")
    r.line(0, 1, 0, 10, "white_stained_glass", 2, 3)
    r.line(0, 1, 0, 10, "birch_planks", 4, 4)
    r.items([(0, 1), (0, 4), (0, 7), (0, 10)], LIGHT, 3)
    for v in (3, 6, 9):
        r.seat(1, v, "east")
    r.line(10, 0, 12, 0, facing("barrel", "south"), 1, 2)
    r.item(10, 0, facing("carved_pumpkin", "south"), 3)
    r.item(12, 7, facing("chest", "west"))
    r.line(12, 9, 12, 11, "packed_mud")
    r.mark("backstage", 6, 11)


FESTIVAL = {f.__name__: f for f in (haunted, gallery, cafe, maze, concert, fortune, backstage)}
