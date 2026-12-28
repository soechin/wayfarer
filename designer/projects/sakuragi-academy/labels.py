"""The project's Traditional Chinese tables supply the comments and drawing labels."""

from pathlib import Path


def table():
    source = Path(__file__).with_name("README.zh-TW.md")
    for line in source.read_text(encoding="utf-8").splitlines():
        if line.startswith("| `"):
            key, text = line.strip("|").split("|")
            yield key.strip().strip("`"), text.strip(" ")


labels = dict(table())
names = {key[:-4]: value.split("\N{FULLWIDTH COLON}")[0] for key, value in labels.items() if key.endswith(".txt")}
descriptions = {key[:-4]: value + "\n" + labels["shared"] for key, value in labels.items() if key.endswith(".txt")}
