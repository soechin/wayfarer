"""Lettering, scales and drafting conventions shared by the atlas sheets."""

from html import escape

from .blocks import paths

PAPER = "#fbf9f3"
INK = "#16383c"
MUTED = "#4f6a6d"
RULE = "#bac9c4"
PINK = "#b84861"
TEAL = "#247874"
BLUE = "#426494"
OCHRE = "#986227"
SANS = "PingFang TC, Heiti TC, Noto Sans CJK TC, Arial, sans-serif"
MONO = "Menlo, Consolas, monospace"


def num(x):
    return f"{x:.3f}".rstrip("0").rstrip(".")


class Paper:
    def __init__(self, width, title):
        self.width = width
        self.title = title
        self.items = []

    def save(self, path, height):
        content = "\n".join(self.items)
        path.write_text(
            f'<svg xmlns="http://www.w3.org/2000/svg" width="{self.width}" height="{height}" '
            f'viewBox="0 0 {self.width} {height}" font-family="{SANS}" role="img">\n'
            f'<title>{escape(self.title)}</title>\n<rect width="100%" height="100%" fill="{PAPER}"/>\n'
            f"{content}\n</svg>\n",
            encoding="utf-8",
        )

    def text(self, x, y, s, sz=18, color=INK, weight=500, anchor="start", mono=False, spacing=0):
        font = f' font-family="{MONO}"' if mono else ""
        self.items.append(
            f'<text x="{num(x)}" y="{num(y)}" font-size="{sz}" font-weight="{weight}" '
            f'text-anchor="{anchor}" fill="{color}" letter-spacing="{spacing}"{font}>{escape(str(s))}</text>'
        )

    def box(self, x, y, w, h, fill, stroke="none", sw=1, opacity=1, rx=0):
        self.items.append(
            f'<rect x="{num(x)}" y="{num(y)}" width="{num(w)}" height="{num(h)}" '
            f'rx="{rx}" fill="{fill}" opacity="{opacity}" stroke="{stroke}" stroke-width="{sw}"/>'
        )

    def line(self, x, y, X, Y, c=RULE, sw=1, dash=""):
        self.items.append(
            f'<path d="M{num(x)} {num(y)}L{num(X)} {num(Y)}" fill="none" '
            f'stroke="{c}" stroke-width="{sw}" stroke-dasharray="{dash or "none"}"/>'
        )

    def circle(self, x, y, r, c, edge="none", sw=1):
        self.items.append(
            f'<circle cx="{num(x)}" cy="{num(y)}" r="{r}" fill="{c}" stroke="{edge}" stroke-width="{sw}"/>'
        )

    def badge(self, x, y, n, c, r=14):
        self.circle(x, y, r, c, PAPER, 1.8)
        self.text(x, y + r * 0.34, f"{n:02}", r, "#ffffff", 700, "middle", True)

    def crest(self, x, y, r):
        for m in range(5):
            a = m * 72
            self.items.append(
                f'<path transform="translate({x} {y}) rotate({a}) scale({num(r / 30)})" '
                f'd="M0 -3 Q-17 -16 -4 -30 L0 -24 L4 -30 Q17 -16 0 -3Z" fill="{PINK}"/>'
            )
        self.circle(x, y, 0.13 * r, OCHRE)

    def north(self, x, y):
        self.text(x, y - 26, "N", 17, INK, 700, "middle", True)
        self.items.append(f'<path d="M{x} {y - 18}l-12 36 12 -7 12 7Z" fill="{INK}"/>')
        self.items.append(f'<path d="M{x} {y - 14}v23l9 5Z" fill="{PAPER}"/>')

    def drawing(self, tones, box, x, y, scale):
        self.items.append(
            f'<g transform="translate({num(x)} {num(y)}) scale({num(scale)})" shape-rendering="crispEdges">'
        )
        self.items.extend(paths(tones, box))
        self.items.append("</g>")

    def grid(self, x, y, w, h, scale, every=1, alpha=0.13):
        self.items.append(f'<g opacity="{alpha}">')
        for i in range(0, w + 1, every):
            self.line(x + i * scale, y, x + i * scale, y + h * scale, INK, 1.1 if i % 5 == 0 else 0.55)
        for j in range(0, h + 1, every):
            self.line(x, y + j * scale, x + w * scale, y + j * scale, INK, 1.1 if j % 5 == 0 else 0.55)
        self.items.append("</g>")

    def scale(self, x, y, units, px):
        for i in range(4):
            self.box(x + i * px / 4, y, px / 4, 7, INK if i % 2 == 0 else PAPER, INK)
        self.text(x, y + 25, 0, 14, MUTED, 500, "middle", True)
        self.text(x + px / 2, y + 25, f"{units / 2:g}", 14, MUTED, 500, "middle", True)
        self.text(x + px, y + 25, units, 14, MUTED, 500, "middle", True)

    def header(self, title, subtitle, code, metrics, brand):
        self.crest(88, 73, 33)
        self.text(141, 56, brand, 16, PINK, 700, spacing=1.4)
        self.text(139, 105, title, 38, INK, 700, spacing=1)
        self.text(58, 149, subtitle, 18, MUTED, 500)
        self.text(self.width - 58, 59, code, 22, TEAL, 700, "end", True, 1)
        self.text(self.width - 58, 104, metrics, 19, INK, 600, "end")
        self.line(58, 173, self.width - 58, 173, INK, 2)

    def footer(self, y, code, note):
        self.line(58, y, self.width - 58, y, INK, 1.5)
        self.text(58, y + 36, note, 16, MUTED)
        self.text(self.width - 58, y + 36, code, 16, INK, 600, "end", True)
        return int(y + 67)
