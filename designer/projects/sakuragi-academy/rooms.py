"""Furniture in classroom coordinates. The board is at the far wall."""

from components.blocks import LIGHT, facing

from .model import CFG, TRIM, WOOD, P


def furnish(a, x, floor, z, kind, color, reverse=False):
    sign = -1 if reverse else 1
    front = "north" if reverse else "south"
    back = "south" if reverse else "north"

    def line(u, v, U, V, block, low=1, high=1):
        k, K = sorted((z + sign * v, z + sign * V))
        a.box(x + u, floor + low, k, x + U, floor + high, K, block)

    def item(u, v, b, h=1):
        line(u, v, u, v, b, h, h)

    def bench(u, v, length, b=WOOD):
        line(u, v, u + length - 1, v, b)

    def seat(u, v, direction=front):
        item(u, v, facing(P["seat"], direction))

    def books(u, v, length, high=3):
        line(u, v, u + length - 1, v, "bookshelf", 1, high)

    def board():
        line(2, 0, 10, 0, "dark_oak_planks", 2, 4)
        line(3, 0, 9, 0, "green_concrete", 2, 4)
        bench(5, 1, 3, "stripped_oak_wood")
        item(10, 0, LIGHT, 4)

    def conference():
        line(4, 4, 8, 8, "dark_oak_planks")
        for j in (4, 6, 8):
            seat(3, j, "west")
            seat(9, j, "east")
        seat(6, 3, back)
        seat(6, 9)

    locker = facing("barrel", front)
    marble = "polished_diorite"
    accent = color + "_concrete"
    a.marker(kind, x + 6, floor, z + sign * 11)
    if kind == "classroom":
        board()
        rows, cols = (CFG["classroom"]["rows"], CFG["classroom"]["columns"])
        if not (1 <= rows <= 4 and 1 <= cols <= 5):
            raise ValueError("Desk grid exceeds the classroom aisles")
        for j in range(rows):
            for i in range(cols):
                u, v = 6 - (cols - 1) + 2 * i, 3 + j * 2
                item(u, v, P["desk"])
                seat(u, v + 1)
        bench(4, 12, 5, facing("barrel", back))
        books(0, 1, 1)
        books(12, 1, 1)
        line(0, 8, 0, 10, accent, 2, 3)
    elif kind == "residence":
        for u in (1, 11):
            for v in (2, 8):
                a.bed(x + u, floor + 1, z + v, "north", color)
                item(u, v + 1, facing("barrel", "east" if u == 1 else "west"))
                item(u, v + 1, "lantern", 2)
            for v in (4, 10):
                item(u, v, P["desk"])
                seat(2 if u == 1 else 10, v, "east" if u == 1 else "west")
        books(4, 0, 5)
        bench(4, 12, 5, facing("barrel", back))
        bench(5, 5, 3, "cherry_planks")
        for u in (5, 7):
            seat(u, 4, back)
            seat(u, 6)
        for j in (0, 12):
            line(j, 1, j, 2, accent, 2, 3)
    elif kind in ("infirmary", "rest"):
        for u, d, v in ((1, "west", 0), (11, "east", 12)):
            for j in (2, 6, 10):
                a.bed(x + u, floor + 1, z + sign * j, d, "white")
                item(v, j - 1, facing("barrel", "east" if v == 0 else "west"))
                line(min(v, u), j + 1, max(v, u), j + 1, "light_blue_stained_glass", 1, 3)
        bench(4, 0, 5, TRIM)
        item(6, 0, "red_concrete", 2)
        line(5, 0, 7, 0, "red_concrete", 3, 3)
        item(6, 0, "red_concrete", 4)
    elif kind in ("lab", "chemistry", "cookery", "robotics", "ceramics"):
        board()
        for u in (1, 8):
            for v in (4, 8):
                bench(u, v, 4, marble)
                item(u, v, "cauldron")
                item(
                    u + 3,
                    v,
                    {
                        "cookery": facing("smoker", "east"),
                        "robotics": "crafting_table",
                        "ceramics": facing("furnace", "east"),
                    }.get(kind, facing("barrel", "east")),
                )
                if kind in ("chemistry", "lab"):
                    item(u + 2, v, "brewing_stand", 2)
                seat(u + 1, v + 1)
                seat(u + 3, v + 1)
        bench(4, 12, 5, facing("barrel", back))
    elif kind in ("music", "band", "theatre"):
        # Grand piano with a stepped lid and a row of keys.
        line(3, 0, 8, 2, "black_concrete")
        line(3, 0, 5, 1, "black_concrete", 2, 2)
        bench(3, 3, 6, "quartz_slab")
        seat(5, 4)
        for u in (0, 12):
            line(u, 0, u, 1, "note_block", 1, 3)
        for v in (6, 8, 10):
            for u in (2, 4, 8, 10):
                seat(u, v)
    elif kind in ("atelier", "photo", "manga", "textiles"):
        for u in (1, 5, 9):
            for v in (2, 7):
                bench(u, v, 3)
                line(u, v, u + 2, v, "white_wool", 2, 3)
                item(u + 1, v, accent, 3)
                item(u + 2, v, "pink_wool", 2)
                seat(u + 1, v + 2)
        bench(4, 12, 5, facing("barrel", back))
    elif kind in ("informatics", "broadcast", "editing"):
        board()
        for v in (3, 6, 9):
            for u in (1, 4, 8, 11):
                item(u, v, marble)
                item(u, v, "black_concrete", 2)
                seat(u, v + 1)
        line(0, 0, 0, 1, "polished_deepslate", 1, 4)
    elif kind in ("archive", "literature", "languages", "reading"):
        for u in (0, 3, 9, 12):
            line(u, 1, u, 9, "bookshelf", 1, 3)
        for v in (3, 7):
            bench(5, v, 3)
            seat(5, v + 1)
            seat(7, v + 1)
        books(4, 0, 5)
    elif kind in ("lockers", "equipment"):
        for u in (0, 4, 8, 12):
            for j in (1, 6):
                line(u, j, u, j + 3, facing("barrel", "east" if u < 7 else "west"), 1, 2)
        bench(5, 0, 3, accent)
    elif kind in ("lounge", "tea", "chess", "counselling"):
        for u in (1, 8):
            for v in (3, 8):
                bench(u, v, 4, "cherry_slab")
                for i in (u + 1, u + 2):
                    seat(i, v - 1, back)
                    seat(i, v + 1)
        books(4, 0, 5, 2)
        for u in (0, 12):
            item(u, 0, "stripped_cherry_wood")
            item(u, 0, "flowering_azalea_leaves", 2)
    elif kind in ("council", "conference", "debate", "alumni", "principal"):
        books(0, 0, 3)
        books(10, 0, 3)
        conference()
        line(5, 0, 7, 0, accent, 1, 4)
        item(6, 0, "gold_block", 3)
    elif kind in ("faculty", "administration", "admissions", "office"):
        books(0, 0, 5)
        books(8, 0, 5)
        for v in (3, 7):
            for u in (1, 8):
                bench(u, v, 4)
                item(u, v, locker)
                item(u + 3, v, "lantern", 2)
                seat(u + 1, v - 1, back)
                seat(u + 2, v + 1)
    else:
        raise ValueError(kind)
