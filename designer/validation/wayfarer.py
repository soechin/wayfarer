"""Cross-check the project build and client block assets, without launching Minecraft."""

import json
import subprocess
from pathlib import Path
from zipfile import ZipFile

from components.blocks import item, side
from export.text import read, translate


def assets(block, jar):
    name = block.split("[")[0]
    jar.getinfo("assets/minecraft/items/" + item(block) + ".json")
    variants = json.loads(jar.read("assets/minecraft/blockstates/" + name + ".json")).get("variants", {})
    if any("facing=" in variant for variant in variants) and (
        "facing=" not in block or not any("facing=" + side(block) in v.split(",") for v in variants)
    ):
        raise ValueError("Missing or unsupported direction for " + block)


def verify(paths, manifest):
    root = paths.root.parent
    classes = root / "build/classes/java/main"
    client = next((root / ".gradle/loom-cache/minecraftMaven").rglob("minecraft-clientOnly-*.jar"), None)
    if not client or not classes.exists():
        raise ValueError("Run ./gradlew build in the Wayfarer checkout first")
    kinds = set()
    stream = []
    bodies = {}
    for row in manifest["sections"]:
        name = row["file"]
        if name not in bodies:
            bodies[name] = read(paths.designs / name)
        body = bodies[name][row["build"] - 1]
        kinds.update(line.split(" ")[0] for line in body.splitlines())
        # Test extraction as well as direct decoding, including negative coordinates.
        for origin in ((0, 0, 0), (-manifest["bounds"][0][1], 64, -manifest["bounds"][2][1])):
            stream.append(str(row["count"]))
            stream.extend(translate(body, origin))
            stream.append("")
    with ZipFile(client) as jar:
        for b in sorted(kinds - {"open"}):
            assets(b, jar)
    print("Local client has items and block states for all requested materials and directions", flush=True)
    subprocess.run(
        ["java", "-cp", str(classes), str(Path(__file__).with_name("CheckBlueprint.java"))],
        input="\n".join(stream) + "\n",
        text=True,
        check=True,
    )
