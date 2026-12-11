#!/usr/bin/env python3
"""Safe, repeatable Animetail source migrations.

This runner intentionally changes only syntax with a known equivalent in the
shared design facade. Everything else is reported for review instead of being
rewritten by broad regexes.
"""
from __future__ import annotations

import argparse
import re
from dataclasses import dataclass
from pathlib import Path

ROOTS = ("app/src/main/java",)
BOUNCY_IMPORT = "import eu.kanade.presentation.design.bouncyClickable"
CLICKABLE_IMPORT = "import androidx.compose.foundation.clickable"
SAFE_CLICK = re.compile(r"(?P<prefix>\.)(?P<name>clickable)\(onClick\s*=\s*(?P<callback>[A-Za-z_][A-Za-z0-9_.]*)\)")
RAW_CLICK = re.compile(r"\.clickable\s*\(")
RAW_DP = re.compile(r"(?<![A-Za-z0-9_])\d+(?:\.\d+)?\.dp\b")
ANIMATION = re.compile(r"\b(?:animate\w*AsState|spring|tween)\s*\(")


@dataclass
class FileResult:
    path: str
    safe_clicks: int = 0
    raw_clicks: int = 0
    raw_dp: int = 0
    animation_calls: int = 0
    changed: bool = False


def source_files(root: Path):
    for source_root in ROOTS:
        folder = root / source_root
        if not folder.exists():
            continue
        for path in folder.rglob("*.kt"):
            if any(part in {"build", "generated", "test", "androidTest"} for part in path.parts):
                continue
            yield path


def add_import(source: str, import_line: str) -> str:
    if import_line in source.splitlines():
        return source
    lines = source.splitlines(keepends=True)
    package_index = next((i for i, line in enumerate(lines) if line.startswith("package ")), None)
    import_indexes = [i for i, line in enumerate(lines) if line.startswith("import ")]
    if import_indexes:
        start, end = import_indexes[0], import_indexes[-1]
        existing = [lines[i].rstrip("\n") for i in range(start, end + 1)]
        insertion = next((i for i, item in enumerate(existing) if item > import_line), len(existing))
        lines.insert(start + insertion, import_line + "\n")
    elif package_index is not None:
        lines.insert(package_index + 1, "\n" + import_line + "\n")
    else:
        # Kotlin permits files in the default package. Preserve leading
        # comments and file annotations before inserting the import.
        insertion = 0
        for i, line in enumerate(lines):
            stripped = line.strip()
            if not stripped or stripped.startswith("//") or stripped.startswith("/*") or stripped.startswith("*") or stripped.startswith("@file:"):
                insertion = i + 1
                continue
            break
        lines.insert(insertion, import_line + "\n")
    return "".join(lines)


def migrate_source(source: str) -> tuple[str, FileResult]:
    result = FileResult(path="")
    updated_lines = []
    for line in source.splitlines(keepends=True):
        stripped = line.lstrip()
        if stripped.startswith("//") or stripped.startswith("*"):
            updated_lines.append(line)
            continue
        replaced, count = SAFE_CLICK.subn(lambda m: m.group("prefix") + "bouncyClickable(onClick = " + m.group("callback") + ")", line)
        result.safe_clicks += count
        updated_lines.append(replaced)
    updated = "".join(updated_lines)
    if result.safe_clicks:
        updated = add_import(updated, BOUNCY_IMPORT)
        # Remove the Foundation import only when no regular clickable call remains.
        if not RAW_CLICK.search(updated):
            updated = updated.replace(CLICKABLE_IMPORT + "\n", "")
    result.changed = updated != source
    result.raw_clicks = len(RAW_CLICK.findall(updated))
    result.raw_dp = len(RAW_DP.findall(updated))
    result.animation_calls = len(ANIMATION.findall(updated))
    return updated, result


def build_report(results: list[FileResult], mode: str) -> str:
    changed = [r for r in results if r.changed]
    safe = sum(r.safe_clicks for r in results)
    raw = sum(r.raw_clicks for r in results)
    dp = sum(r.raw_dp for r in results)
    animations = sum(r.animation_calls for r in results)
    lines = [
        "# Animetail migration report", "",
        f"- Mode: **{mode}**",
        f"- Kotlin files scanned: **{len(results)}**",
        f"- Files changed: **{len(changed)}**",
        f"- Safe clickable migrations: **{safe}**",
        f"- Remaining clickable calls (review candidates): **{raw}**",
        f"- Raw dp literals (review candidates): **{dp}**",
        f"- Animation API calls (review candidates): **{animations}**", "",
        "## Changed files",
    ]
    lines.extend(f"- `{r.path}` ({r.safe_clicks} safe click migration(s))" for r in changed)
    if not changed:
        lines.append("- None")
    lines += ["", "## Review policy", "",
        "Only a simple `.clickable(onClick = callback)` call is automatically migrated. " 
        "Calls with custom indication, interaction source, enabled state, role, labels, " 
        "long-click behavior, or other arguments are left untouched. Raw dp and animation " 
        "counts are audit signals, not automatic rewrite instructions.", ""]
    return "\n".join(lines)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--mode", choices=("audit", "apply"), default="audit")
    parser.add_argument("--report", default="migration-report.md")
    args = parser.parse_args()
    root = Path.cwd()
    results: list[FileResult] = []
    for path in source_files(root):
        original = path.read_text(encoding="utf-8")
        updated, result = migrate_source(original)
        result.path = str(path.relative_to(root))
        results.append(result)
        if args.mode == "apply" and result.changed:
            path.write_text(updated, encoding="utf-8")
    report = build_report(results, args.mode)
    Path(args.report).write_text(report, encoding="utf-8")
    print(report)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
