def hips(a, x, z, X, Z, y, rise, tile):
    """Nested eaves and a closed top. No slab rests in midair."""
    for r in range(rise):
        a.ring(x + r, z + r, X - r, Z - r, tile, y + r)
        a.ring(x + r + 1, z + r + 1, X - r - 1, Z - r - 1, tile, y + r)
    a.tile(x + rise, z + rise, X - rise, Z - rise, tile, y + rise - 1)
    a.cover(x, z, X, Z, y, y + rise - 1)
