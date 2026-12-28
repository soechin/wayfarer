"""Furniture of a room by its kind."""

from .bedrooms import BEDROOMS
from .clubs import CLUBS
from .commons import COMMONS
from .daily import DAILY
from .festival import FESTIVAL
from .fittings import Room
from .homerooms import HOMEROOMS
from .laboratories import LABORATORIES
from .museums import MUSEUMS
from .offices import OFFICES
from .salons import SALONS
from .studios import STUDIOS
from .workshops import WORKSHOPS

KINDS = HOMEROOMS | DAILY | WORKSHOPS | FESTIVAL | BEDROOMS | COMMONS
KINDS |= OFFICES | MUSEUMS | SALONS | LABORATORIES | STUDIOS | CLUBS


def furnish(a, x, floor, z, kind, color, reverse=False):
    KINDS[kind](Room(a, x, floor, z, color, reverse))
