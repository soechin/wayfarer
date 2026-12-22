#!/usr/bin/env python3
"""Tells the AI in the running game something, and writes down what it does until it ends its turn.

    say.py <world> "<words>"

The AI is Claude Code, started by bin/wayfarer-claude. For the same world it remembers what was said and done before, until the
game is started again. Every call writes its own run/claude-play/<world>/<time>.txt.
"""
import json
import os
import signal
import subprocess
import sys
import time
from pathlib import Path

PROJECT = Path(__file__).resolve().parents[3]
# Written by the game; ./gradlew runClient puts it here.
RUNTIME = PROJECT / "build/wayfarer-home/runtime.json"
MODEL = "sonnet"
# What a program needs from a terminal. Anything else could come from the Claude Code session that runs this script.
ENVIRONMENT = ("HOME", "USER", "LOGNAME", "PATH", "TMPDIR", "LANG")


def running_game():
    """The process id of the running game, or None. A game that was killed leaves its file behind."""
    try:
        pid = json.loads(RUNTIME.read_text())["pid"]
        os.kill(pid, 0)
    except OSError:
        return None
    return str(pid)


def text(content):
    """The content of a tool's answer: plain text, or a list of parts."""
    if isinstance(content, str):
        return content
    return "".join(part.get("text", "") for part in content)


def parse(line):
    """One line of Claude Code's stream-json output, or None for anything else it prints, such as an error."""
    try:
        o = json.loads(line)
    except ValueError:
        return None
    return o if isinstance(o, dict) else None


def usage(name, window):
    """How full one usage window is, as far as Claude Code says so."""
    used = window.get("utilization")
    return " ".join([name] + ([] if used is None else [f"{used:.0%}"]) + [str(window.get("status"))])


def events(line):
    """What one line of output says; most are about Claude Code itself and say nothing."""
    o = parse(line)
    if o is None:
        return ["prints: " + line.rstrip()] if line.strip() else []
    kind = o.get("type")
    if kind == "result" and o.get("is_error"):
        return ["fails: " + str(o.get("result") or o.get("subtype"))]
    if kind == "rate_limit_event":
        windows = o["rate_limit_info"].get("unifiedWindows", {})
        return ["usage: " + ", ".join(usage(name, w) for name, w in windows.items())]
    content = o["message"]["content"] if kind in ("assistant", "user") else ""
    if isinstance(content, str):
        return []
    found = []
    for part in content:
        if part["type"] == "text":
            found.append("says: " + part["text"])
        elif part["type"] == "tool_use":
            found.append("calls: " + part["name"].removeprefix("mcp__wayfarer__") + " " + json.dumps(part["input"], ensure_ascii=False))
        elif part["type"] == "tool_result":
            found.append("gets: " + text(part["content"]))
    return found


def main():
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    world, words = sys.argv[1:]
    if not (PROJECT / "run/saves" / world).is_dir():
        sys.exit(f"no world called {world} in run/saves")
    game = running_game()
    if game is None:
        sys.exit("the game is not running")
    folder = PROJECT / "run/claude-play" / world
    folder.mkdir(parents=True, exist_ok=True)
    session = folder / "session"

    command = [PROJECT / "bin/wayfarer-claude", "--", "-p", words, "--output-format", "stream-json", "--verbose"]
    # A game that was started again may have other tools, and the AI would go by what it remembers of the old ones.
    remembered = session.read_text().split() if session.exists() else []
    if remembered[:1] == [game]:
        command += ["--resume", remembered[1]]
    env = {name: os.environ[name] for name in ENVIRONMENT if name in os.environ} | {"WAYFARER_MODEL": MODEL}

    started = time.monotonic()
    with (folder / time.strftime("%Y-%m-%d-%H%M%S.txt")).open("w", encoding="utf-8") as log:
        def note(event):
            line = f"{time.monotonic() - started:7.1f} s  {event}"
            print(line, flush=True)
            print(line, file=log, flush=True)

        # Claude Code gets Ctrl-C as well: it stops the player and ends by itself, a few seconds later.
        signal.signal(signal.SIGINT, lambda *_: note("stopped with Ctrl-C"))
        note("told: " + words)
        with subprocess.Popen(command, env=env, stdin=subprocess.DEVNULL, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                              text=True, encoding="utf-8") as claude:
            for line in claude.stdout:
                for event in events(line):
                    note(event)
                session_id = (parse(line) or {}).get("session_id")
                if session_id:
                    session.write_text(f"{game} {session_id}")
        note(f"the turn is over, exit code {claude.returncode}")
    sys.exit(claude.returncode)


if __name__ == "__main__":
    main()
