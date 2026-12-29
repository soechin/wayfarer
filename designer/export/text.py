"""Read the comment and section syntax used by Wayfarer DesignFile."""

import re

from components.blocks import Stack

# DesignFolder.MAX_BYTES and DesignFile.HEADING in the Wayfarer reader.
MAX_BYTES = 1 << 20
HEADING = re.compile(r"#\s*build\s+(\d{1,8})\b(.*)")
# A block has no text, so a comment tells what comes on a sign. A bar separates its lines.
SIGN = re.compile(r"# sign (\d+),(\d+),(\d+): (.+)")
BAR = " | "
# Another comment tells what lies in a container. For each slot it says how many of what, and their name if they
# have one, such as 0 18 cobblestone | 1 1 paper Filter | 5 closed.
HOLDS = re.compile(r"# holds (\d+),(\d+),(\d+): (.+)")
STACK = re.compile(r"(\d+) (?:closed|(\d+) ([a-z0-9_]+)(?: (.+))?)")


def read(path):
    """Return the blocks strings, skipping file and section comments."""
    if path.is_symlink() or path.stat().st_size > MAX_BYTES:
        raise ValueError(f"Expected a regular design file up to {MAX_BYTES} bytes at {path}")
    groups = []
    current = []
    for raw in path.read_text(encoding="utf-8").splitlines():
        line = raw.strip()
        marker = HEADING.fullmatch(line)
        if marker:
            if not groups and current:
                raise ValueError(f"Blocks appear before the first heading in {path}")
            if int(marker[1]) != len(groups) + 1:
                raise ValueError(f"Expected # build {len(groups) + 1} in {path}")
            current = []
            groups.append(current)
        elif line and not line.startswith("#"):
            current.append(line)
    groups = groups or [current]
    if not all(groups):
        raise ValueError(f"Empty section in {path}")
    return ["\n".join(group) for group in groups]


def comments(path, kind):
    """What the comments of this kind in a file say, by position."""
    found = map(kind.fullmatch, path.read_text(encoding="utf-8").splitlines())
    return {tuple(map(int, line.groups()[:3])): tuple(line[4].split(BAR)) for line in found if line}


def signs(path):
    """What the comments of a file write on its signs, by position."""
    return comments(path, SIGN)


def stack(text):
    found = STACK.fullmatch(text)
    if not found:
        raise ValueError(f"Expected a slot with what lies in it instead of {text!r}")
    slot, count, item, name = found.groups()
    return Stack(int(slot), item, int(count), name or "") if item else Stack(int(slot))


def contents(path):
    """What the comments of a file put into its containers, by position."""
    return {p: tuple(map(stack, stacks)) for p, stacks in comments(path, HOLDS).items()}


def described(stack):
    return f"{stack.slot} {stack.count} {stack.item} {stack.name}".rstrip() if stack.item else f"{stack.slot} closed"


def inscribe(body, texts, stored=None):
    """The same section with the texts of its signs and what lies in its containers in front."""
    lines = [("sign", p, texts[p]) for p in texts]
    lines += [("holds", p, map(described, stacks)) for p, stacks in (stored or {}).items()]
    return "".join(f"# {kind} {','.join(map(str, p))}: {BAR.join(said)}\n" for kind, p, said in lines) + body


def render(description, bodies):
    header = "".join(f"# {line}\n" for line in description.splitlines())
    return (header + "\n" if header else "") + "".join(
        f"# build {n}\n{body}\n\n" for n, body in enumerate(bodies, 1)
    )


def move(place, origin):
    return ",".join(
        "..".join(str(int(v) + delta) for v in axis.split(".."))
        for axis, delta in zip(place.split(","), origin, strict=True)
    )


def translate(body, origin):
    for line in body.splitlines():
        block, places = line.split(" at=")
        yield block + " at=" + ";".join(move(p, origin) for p in places.split(";"))


def extract(folder, manifest, number, destination, origin):
    rows = manifest["sections"]
    if destination:
        destination.mkdir(parents=True, exist_ok=False)
    elif not 1 <= number <= len(rows):
        raise ValueError(f"Select a section between 1 and {len(rows)}")
    else:
        rows = [rows[number - 1]]
    previous = None
    for row in rows:
        path = folder / row["file"]
        if path != previous:
            bodies = read(path)
            previous = path
        body = "\n".join(translate(bodies[row["build"] - 1], origin)) + "\n"
        if destination:
            (destination / f"{row['number']:04}-{path.name}").write_text(body, encoding="utf-8")
        else:
            print(body, end="")
    if destination:
        print(f"Exported {len(rows)} sections to {destination}")
        for entry in manifest["manual"]:
            print(entry["action"], move(entry["at"], origin))
