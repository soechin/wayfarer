"""The texts of the signs come from the table in the Traditional Chinese README, with a dot between two lines."""

from pathlib import Path

DOT = "\N{KATAKANA MIDDLE DOT}"


def table():
    source = Path(__file__).with_name("README.zh-TW.md")
    for line in source.read_text(encoding="utf-8").splitlines():
        if line.startswith("| `"):
            key, text = line.strip("|").split("|")
            yield key.strip(" `"), text.strip().split(DOT)


labels = dict(table())
