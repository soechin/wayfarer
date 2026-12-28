"""Read the comment and section syntax used by Wayfarer DesignFile."""

import re

# DesignFolder.MAX_BYTES and DesignFile.HEADING in the Wayfarer reader.
MAX_BYTES = 1 << 20
HEADING = re.compile(r"#\s*build\s+(\d{1,8})\b(.*)")
# A block has no text, so a comment tells what comes on a sign. A bar separates its lines.
SIGN = re.compile(r"# sign (\d+),(\d+),(\d+): (.+)")
BAR = " | "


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


def signs(path):
    """What the comments of a file write on its signs, by position."""
    found = map(SIGN.fullmatch, path.read_text(encoding="utf-8").splitlines())
    return {tuple(map(int, sign.groups()[:3])): tuple(sign[4].split(BAR)) for sign in found if sign}


def inscribe(body, texts):
    """The same section with the texts of its signs in front."""
    return "".join(f"# sign {','.join(map(str, p))}: {BAR.join(lines)}\n" for p, lines in texts.items()) + body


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
