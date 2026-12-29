"""The texts of the signs of a works come from the table in its Traditional Chinese README, with a dot between two lines."""

from pathlib import Path

DOT = "\N{KATAKANA MIDDLE DOT}"


def table(module):
    """The lines of each sign by its name, from the README beside this file of the project."""
    labels = {}
    for line in Path(module).with_name("README.zh-TW.md").read_text(encoding="utf-8").splitlines():
        if line.startswith("| `"):
            key, text = line.strip("|").split("|")
            labels[key.strip(" `")] = text.strip().split(DOT)
    return labels
