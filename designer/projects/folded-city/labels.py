"""Keep the translated names, instructions and sheet lettering in one table."""

from pathlib import Path

from .towers import PLAIN, WALL_TOWERS


def table():
    source = Path(__file__).with_name("README.zh-TW.md")
    for line in source.read_text(encoding="utf-8").splitlines():
        if line.startswith("| `"):
            key, text = line.strip("|").split("|")
            yield key.strip(" `"), text.strip()


labels = dict(table())
descriptions = {key[:-4]: value for key, value in labels.items() if key.endswith(".txt")}
for tower in PLAIN:
    descriptions[tower.name] = labels["upright"].format(
        labels[tower.name], tower.x, tower.street, tower.floors
    )
for tower in WALL_TOWERS:
    descriptions[tower.name] = labels["fallen"].format(labels[tower.name], tower.x, tower.street)
for name in descriptions:
    descriptions[name] += "\n" + labels["shared"]
