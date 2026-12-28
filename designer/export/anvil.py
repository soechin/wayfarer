"""Write NBT data and region files, the formats in which the game keeps a world.

A string, a list and a dictionary stand for themselves. Numbers and arrays are pairs of a tag and a value,
the value of an array being its bytes.
"""

import gzip
import struct
import zlib

BYTE, SHORT, INT, LONG, FLOAT, DOUBLE = range(1, 7)
STRING, LIST, COMPOUND, INT_ARRAY, LONG_ARRAY = range(8, 13)
NUMBERS = dict(zip((BYTE, SHORT, INT, LONG, FLOAT, DOUBLE), "bhiqfd"))
WIDTH = {INT_ARRAY: 4, LONG_ARRAY: 8}
SECTOR = 4096
# The number that marks a zlib chunk in RegionFileVersion.
ZLIB = 2


def tag(value):
    if isinstance(value, tuple):
        return value[0]
    return {str: STRING, list: LIST, dict: COMPOUND}[type(value)]


def text(value):
    # The game writes modified UTF-8, which is the same for everything but NUL and characters beyond U+FFFF.
    data = value.encode()
    return struct.pack(">H", len(data)) + data


def payload(value):
    kind = tag(value)
    if kind == STRING:
        return text(value)
    if kind == LIST:
        # An empty list has no type of its own, which NBT writes as 0.
        return struct.pack(">Bi", tag(value[0]) if value else 0, len(value)) + b"".join(map(payload, value))
    if kind == COMPOUND:
        return b"".join(bytes([tag(v)]) + text(k) + payload(v) for k, v in value.items()) + b"\0"
    if kind in WIDTH:
        return struct.pack(">i", len(value[1]) // WIDTH[kind]) + value[1]
    return struct.pack(">" + NUMBERS[kind], value[1])


def document(value):
    return bytes([COMPOUND]) + text("") + payload(value)


def compressed(value):
    return gzip.compress(document(value))


def indices(numbers, kinds):
    """The numbers of one section, at least 4 bits each, in words of 64 bits that no number crosses."""
    bits = max(4, (kinds - 1).bit_length())
    size = 64 // bits
    words = [0] * ((len(numbers) + size - 1) // size)
    for i, n in enumerate(numbers):
        words[i // size] |= n << i % size * bits
    return LONG_ARRAY, struct.pack(f">{len(words)}Q", *words)


def region(chunks):
    """The file of 32 by 32 chunks, given by their positions. Tables of their sectors and times come first."""
    data = bytearray(2 * SECTOR)
    for (x, z), chunk in chunks.items():
        body = zlib.compress(document(chunk))
        at = 4 * (x % 32 + 32 * (z % 32))
        sectors = -(-(len(body) + 5) // SECTOR)
        data[at : at + 4] = struct.pack(">I", len(data) // SECTOR << 8 | sectors)
        data += struct.pack(">IB", len(body) + 1, ZLIB) + body
        data += bytes(-len(data) % SECTOR)
    return bytes(data)
