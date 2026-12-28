"""Generate and check Wayfarer designs, render SVGs, extract blocks strings or save a finished world."""

import argparse
import subprocess
import sys
from pathlib import Path

from core.build import generate, validate
from core.project import Workspace, available, load
from drafting.render import draw
from export.text import extract
from export.world import release, save
from validation.wayfarer import verify


def arguments():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("list", help="List installed projects")
    for name, description in [
        ("generate", "Write construction files and reports"),
        ("validate", "Check existing construction files"),
        ("draw", "Draw SVGs from validated construction files"),
        ("world", "Write a save of the game in which the validated construction files are built"),
    ]:
        command = commands.add_parser(name, help=description)
        target = command.add_mutually_exclusive_group(required=True)
        target.add_argument("project", nargs="?")
        target.add_argument("--all", action="store_true", help="Run for every installed project")
        if name == "validate":
            command.add_argument(
                "--wayfarer", action="store_true", help="Also check Java parsing and client assets"
            )
    section = commands.add_parser("section", help="Export plain build blocks with a translated origin")
    section.add_argument("project")
    section.add_argument("--origin", type=int, nargs=3, metavar=("X", "Y", "Z"), default=(0, 0, 0))
    selection = section.add_mutually_exclusive_group(required=True)
    selection.add_argument("number", type=int, nargs="?", help="Global section number starting at 1")
    selection.add_argument("--export", type=Path, help="Write all sections to a new directory")
    return parser.parse_args()


def run(args, name):
    project = load(name)
    paths = Workspace(name)
    if args.command == "generate":
        manifest = generate(project, paths)
    else:
        manifest = validate(project, paths)
        if args.command == "draw":
            draw(project, paths, manifest)
            return
        if args.command == "world":
            print(save(project, paths, manifest, release(paths.root.parent)))
            return
        if args.command == "section":
            extract(paths.designs, manifest, args.number, args.export, args.origin)
            return
        if args.wayfarer:
            verify(paths, manifest)
    print(
        f"{name}   {len(manifest['components'])} files   {len(manifest['sections'])} sections"
        f"   {manifest['placements']:,} placements"
    )


def main():
    args = arguments()
    if args.command == "list":
        print("\n".join(available()))
        return 0
    failed = False
    for name in available() if getattr(args, "all", False) else [args.project]:
        try:
            run(args, name)
        except (OSError, ValueError, KeyError, subprocess.CalledProcessError) as error:
            print(f"{name}   {error}", file=sys.stderr)
            failed = True
    return int(failed)


if __name__ == "__main__":
    sys.exit(main())
