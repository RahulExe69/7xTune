#!/usr/bin/env python3
"""Generate conservative, user-facing 7xTune update notes from Git history."""
from __future__ import annotations

import re
import subprocess
import sys
from pathlib import Path

version = sys.argv[1]
previous_tag = sys.argv[2] if len(sys.argv) > 2 else ""
app_output = Path(sys.argv[3] if len(sys.argv) > 3 else "artifacts/app-notes.md")
technical_output = Path(sys.argv[4] if len(sys.argv) > 4 else "artifacts/technical-notes.md")


def git_log() -> list[tuple[str, str]]:
    if previous_tag:
        args = ["git", "log", "--no-merges", "--format=%s%x1f%b%x1e", f"{previous_tag}..HEAD"]
    else:
        args = ["git", "log", "--no-merges", "-n", "80", "--format=%s%x1f%b%x1e", "HEAD"]
    raw = subprocess.run(args, check=True, capture_output=True, text=True).stdout
    entries = []
    for record in raw.split("\x1e"):
        record = record.strip()
        if not record:
            continue
        subject, _, body = record.partition("\x1f")
        subject = subject.strip()
        if subject:
            entries.append((subject, body.strip()))
    return entries


def clean_subject(subject: str) -> str:
    value = re.sub(r"^(?:feat(?:ure)?|fix|bugfix|perf|performance|refactor|improve|enhance|ui|design|docs|doc|test|build|ci|chore|style|revert)(?:\([^)]*\))?!?:\s*", "", subject, flags=re.I)
    value = re.sub(r"^\[[^]]+\]\s*", "", value).strip()
    value = re.sub(r"\s+#\d+\s*$", "", value)
    value = value.rstrip(". ")
    if value:
        value = value[0].upper() + value[1:]
    return value


def category(subject: str) -> str | None:
    lowered = subject.lower()
    if re.search(r"\\b(release notes?|app-facing|markers?|parser|generator|workflow|github actions|build pipeline)\\b", lowered):
        return None
    prefix = re.match(r"^([a-z]+)(?:\(([^)]*)\))?!?:", subject, flags=re.I)
    kind = prefix.group(1).lower() if prefix else ""
    scope = prefix.group(2).lower() if prefix and prefix.lastindex and prefix.lastindex >= 2 else ""
    if kind in {"docs", "doc", "test", "build", "ci", "chore", "style"}:
        return None
    if scope in {"docs", "doc", "test", "build", "ci", "release", "workflow", "deps", "dependencies"}:
        return None
    if kind in {"feat", "feature"} or re.search(r"\b(add|introduc|new feature|support for)\b", lowered):
        return "What's new"
    if kind in {"fix", "bugfix"} or re.search(r"\b(fix|bug|crash|repair|resolve|prevent)\w*\b", lowered):
        return "Fixes & stability"
    if kind in {"perf", "performance", "refactor", "improve", "enhance", "ui", "design"} or re.search(r"\b(improv|optim|faster|speed|redesign|responsive|polish)\w*\b", lowered):
        return "Improvements"
    if kind == "revert":
        return "Fixes & stability"
    # Unknown commit titles are kept out of app-facing notes rather than guessed.
    return None


entries = git_log()
seen: set[str] = set()
grouped: dict[str, list[str]] = {
    "What's new": [],
    "Improvements": [],
    "Fixes & stability": [],
}
for subject, _body in entries:
    key = subject.casefold()
    if key in seen:
        continue
    seen.add(key)
    section = category(subject)
    if section is None:
        continue
    item = clean_subject(subject)
    if not item or item.casefold() in {"release", "version bump"}:
        continue
    if item not in grouped[section]:
        grouped[section].append(item)

lines: list[str] = []
for section in ("What's new", "Improvements", "Fixes & stability"):
    if grouped[section]:
        lines.append(f"### {section}")
        lines.extend(f"- {item}" for item in grouped[section][:5])
        lines.append("")
if not lines:
    lines = [
        "- No user-facing changes were confidently detected from commit titles.",
        "- See the full GitHub changelog for the complete change list.",
    ]
app_output.parent.mkdir(parents=True, exist_ok=True)
app_output.write_text("\n".join(lines).strip() + "\n", encoding="utf-8")

technical = ["## Changes since " + (previous_tag or "the latest 80 commits") + "\n"]
if entries:
    technical.extend(f"- {subject}" for subject, _body in entries[:80])
else:
    technical.append("- No commits were found in the selected comparison range.")
technical_output.parent.mkdir(parents=True, exist_ok=True)
technical_output.write_text("\n".join(technical).strip() + "\n", encoding="utf-8")
print(f"Generated app notes for 7xTune v{version} from {len(entries)} commit(s).")
