#!/usr/bin/env python3
"""Tells the AI in the running game something, and writes down what it does until it ends its turn.

    say.py <world> "<words>"

The AI is Claude Code, started by bin/wayfarer-claude. For the same world it remembers what was said and done before; delete
run/claude-play/<world>/session to begin a new conversation. Every call writes its own run/claude-play/<world>/<time>.txt.
"""
import json
import os
import signal
import subprocess
import sys
import time
from pathlib import Path

PROJECT = Path(__file__).resolve().parents[3]
MODEL = "sonnet"
# What a program needs from a terminal. Anything else could come from the Claude Code session that runs this script.
ENVIRONMENT = ("HOME", "USER", "LOGNAME", "PATH", "TMPDIR", "LANG")


def text(content):
    """The content of a tool's answer: plain text, or a list of parts."""
    if isinstance(content, str):
        return content
    return "".join(part.get("text", "") for part in content)


def events(line):
    """What one line of Claude Code's stream-json output says; most are about Claude Code itself and say nothing."""
    try:
        o = json.loads(line)
    except ValueError:
        return ["prints: " + line.rstrip()] if line.strip() else []
    kind = o.get("type")
    if kind == "result" and o.get("is_error"):
        return ["fails: " + str(o.get("result") or o.get("subtype"))]
    if kind == "rate_limit_event":
        windows = o["rate_limit_info"].get("unifiedWindows", {})
        return ["usage: " + ", ".join(f"{name} {w['utilization']:.0%} {w['status']}" for name, w in windows.items())]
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
    folder = PROJECT / "run/claude-play" / world
    folder.mkdir(parents=True, exist_ok=True)
    session = folder / "session"

    command = [PROJECT / "bin/wayfarer-claude", "--", "-p", words, "--output-format", "stream-json", "--verbose"]
    if session.exists():
        command += ["--resume", session.read_text()]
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
                if '"session_id"' in line:
                    session.write_text(json.loads(line)["session_id"])
        note(f"the turn is over, exit code {claude.returncode}")
    sys.exit(claude.returncode)


if __name__ == "__main__":
    main()
