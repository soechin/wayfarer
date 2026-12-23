#!/usr/bin/env python3
"""Tells the AI in the running game something, and writes down what it does until it ends its turn.

    say.py <world> "<words>"

The AI is Claude Code, started by bin/wayfarer-claude. For the same world it remembers what was said and done before, until the
game is started again. Every call writes its own run/claude-play/<world>/<time>.txt; the screen shows the same in short.
"""
import json
import os
import re
import shutil
import signal
import subprocess
import sys
import time
from collections import Counter
from pathlib import Path

PROJECT = Path(__file__).resolve().parents[3]
# Written by the game; ./gradlew runClient puts it here.
RUNTIME = PROJECT / "build/wayfarer-home/runtime.json"
MODEL = "sonnet"
# What a program needs from a terminal. Anything else could come from the Claude Code session that runs this script.
ENVIRONMENT = ("HOME", "USER", "LOGNAME", "PATH", "TMPDIR", "LANG")
# The tools that the AI uses all the time. When they succeed, the screen only counts the calls, and for those in NAMED also
# what they were about, which is the first value of the answer.
COUNTED = ("get_status", "get_surroundings", "goto")
NAMED = ("break_block", "craft", "place_block", "use")
# The usage windows on the screen.
SHORT = {"five_hour": "5h", "seven_day": "7d"}


def times(name, n):
    return name if n == 1 else f"{name} x{n}"


class Record:
    """What happens, written down twice: everything in the log, and in short on the screen for the user who watches."""

    def __init__(self, log):
        self.log = log
        self.tools = {}  # the tool of each call without an answer yet, by the id of the call
        self.calls = Counter()
        self.errors = 0
        # The last line on the screen, as long as calls are added to it: how many of (tool, None), and of (tool, what it was about).
        self.since = ""
        self.row = Counter()

    def write(self, words):
        """Only into the log. Returns the time, for the screen."""
        when = time.strftime("%H:%M:%S")
        print(when, words, file=self.log, flush=True)
        return when

    def note(self, words):
        self.show(self.write(words), words)

    def call(self, call_id, tool, arguments):
        self.tools[call_id] = tool
        self.calls[tool] += 1
        self.write(f"calls: {tool} {arguments}")

    def answer(self, call_id, reply):
        when = self.write("gets: " + reply)
        tool = self.tools.pop(call_id, "tool")
        first = reply.partition("\n")[0].partition(" | hint=")[0]
        succeeded = first.startswith("OK")
        about = re.match(r"OK \w+=(\S+)(?: n=(\d+))?", first)
        if not succeeded:
            self.errors += 1
        if succeeded and tool in COUNTED:
            self.add(when, Counter({(tool, None): 1}))
        elif about and tool in NAMED:
            self.add(when, Counter({(tool, None): 1, (tool, about[1]): int(about[2] or 1)}))
        else:
            self.show(when, f"{tool} {first.removeprefix('OK ')}")
        for event in reply.partition("\nevents\n")[2].splitlines():
            self.show(when, "event: " + event.removeprefix("- "))

    def total(self):
        tools = ", ".join(times(tool, n) for tool, n in self.calls.most_common())
        self.note(f"total: {self.calls.total()} calls, {self.errors} errors: {tools}")

    def show(self, when, words):
        """A line of its own on the screen."""
        self.end_line()
        print(when, words, flush=True)

    def add(self, when, call):
        """A call that succeeded, on one line with those just before it."""
        if self.row and len(self.line(self.row + call)) >= shutil.get_terminal_size().columns:
            self.end_line()
        if not self.row:
            self.since = when
        self.row += call
        # The line never gets shorter, so writing over it leaves nothing behind.
        if sys.stdout.isatty():
            print("\r" + self.line(self.row), end="", flush=True)

    def line(self, row):
        parts = []
        for tool in [tool for tool, about in row if about is None]:
            abouts = ", ".join(times(about, n) for (of, about), n in row.items() if of == tool and about is not None)
            parts.append(times(tool, row[tool, None]) + (f" ({abouts})" if abouts else ""))
        return f"{self.since} " + ", ".join(parts)

    def end_line(self):
        if self.row:
            print("" if sys.stdout.isatty() else self.line(self.row), flush=True)
        self.row.clear()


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


def write_down(line, record):
    """Records what one line of output says; most are about Claude Code itself and say nothing."""
    o = parse(line)
    if o is None:
        if line.strip():
            record.note("prints: " + line.rstrip())
        return
    kind = o.get("type")
    if kind == "result" and o.get("is_error"):
        record.note("fails: " + str(o.get("result") or o.get("subtype")))
    if kind == "rate_limit_event":
        windows = o["rate_limit_info"].get("unifiedWindows", {})
        when = record.write("usage: " + ", ".join(usage(name, w) for name, w in windows.items()))
        used = [f"{SHORT.get(name, name)} {w['utilization']:.0%}" for name, w in windows.items() if w.get("utilization") is not None]
        if used:
            record.show(when, "usage: " + ", ".join(used))
    content = o["message"]["content"] if kind in ("assistant", "user") else ""
    if isinstance(content, str):
        return
    for part in content:
        if part["type"] == "text":
            record.note("says: " + part["text"])
        elif part["type"] == "tool_use":
            tool = part["name"].removeprefix("mcp__wayfarer__")
            record.call(part["id"], tool, json.dumps(part["input"], ensure_ascii=False))
        elif part["type"] == "tool_result":
            record.answer(part["tool_use_id"], text(part["content"]))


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

    with (folder / time.strftime("%Y-%m-%d-%H%M%S.txt")).open("w", encoding="utf-8") as log:
        record = Record(log)
        # Claude Code gets Ctrl-C as well: it stops the player and ends by itself, a few seconds later.
        signal.signal(signal.SIGINT, lambda *_: record.note("stopped with Ctrl-C"))
        record.note("told: " + words)
        with subprocess.Popen(command, env=env, stdin=subprocess.DEVNULL, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                              text=True, encoding="utf-8") as claude:
            for line in claude.stdout:
                write_down(line, record)
                session_id = (parse(line) or {}).get("session_id")
                if session_id:
                    session.write_text(f"{game} {session_id}")
        record.total()
        record.note(f"the turn is over, exit code {claude.returncode}")
    sys.exit(claude.returncode)


if __name__ == "__main__":
    main()
