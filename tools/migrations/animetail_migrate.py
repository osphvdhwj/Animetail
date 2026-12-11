#!/usr/bin/env python3
"""Safe, repeatable Animetail source migrations and repository-wide audits."""
from __future__ import annotations

import argparse
import re
from collections import Counter
from dataclasses import dataclass
from pathlib import Path

EXCLUDED_PARTS = {"build", "generated", "test", "tests", "androidTest", "testFixtures", ".gradle", ".idea"}
DEFAULT_APPLY_ROOTS = ("app/src/main/java",)
BOUNCY_IMPORT = "import eu.kanade.presentation.design.bouncyClickable"
CLICKABLE_IMPORT = "import androidx.compose.foundation.clickable"
SAFE_CLICK = re.compile(r"(?P<prefix>\.)(?P<name>clickable)\(onClick\s*=\s*(?P<callback>[A-Za-z_][A-Za-z0-9_.]*)\)")
RAW_CLICK = re.compile(r"\.clickable\s*\(")
RAW_DP = re.compile(r"(?<![A-Za-z0-9_])\d+(?:\.\d+)?\.dp\b")
ANIMATION = re.compile(r"\b(?:animate\w*AsState|spring|tween)\s*\(")


@dataclass
class FileResult:
    path: str
    module: str
    safe_clicks: int = 0
    applied_clicks: int = 0
    raw_clicks: int = 0
    raw_dp: int = 0
    animation_calls: int = 0
    changed: bool = False


def source_files(root: Path):
    """Yield production Kotlin sources across modules, excluding generated/test code."""
    for path in sorted(root.rglob("*.kt")):
        parts = set(path.parts)
        if parts & EXCLUDED_PARTS:
            continue
        normalized = path.as_posix()
        if "/src/main/" not in normalized:
            continue
        yield path


def module_for(path: Path, root: Path) -> str:
    relative = path.relative_to(root)
    return relative.parts[0] if len(relative.parts) > 1 else "."


def is_apply_path(path: Path, root: Path, apply_roots: tuple[str, ...]) -> bool:
    relative = path.relative_to(root).as_posix()
    return any(relative == item or relative.startswith(item.rstrip("/") + "/") for item in apply_roots)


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
    result = FileResult(path="", module="")
    updated_lines = []
    for line in source.splitlines(keepends=True):
        stripped = line.lstrip()
        if stripped.startswith("//") or stripped.startswith("*"):
            updated_lines.append(line)
            continue
        replaced, count = SAFE_CLICK.subn(
            lambda m: m.group("prefix") + "bouncyClickable(onClick = " + m.group("callback") + ")",
            line,
        )
        result.safe_clicks += count
        updated_lines.append(replaced)
    updated = "".join(updated_lines)
    if result.safe_clicks:
        updated = add_import(updated, BOUNCY_IMPORT)
        if not RAW_CLICK.search(updated):
            updated = updated.replace(CLICKABLE_IMPORT + "\n", "")
    result.raw_clicks = len(RAW_CLICK.findall(updated))
    result.raw_dp = len(RAW_DP.findall(updated))
    result.animation_calls = len(ANIMATION.findall(updated))
    return updated, result


def build_report(results: list[FileResult], mode: str, apply_roots: tuple[str, ...]) -> str:
    modules = Counter(r.module for r in results)
    safe = sum(r.safe_clicks for r in results)
    applied = sum(r.applied_clicks for r in results)
    raw = sum(r.raw_clicks for r in results)
    dp = sum(r.raw_dp for r in results)
    animations = sum(r.animation_calls for r in results)
    changed = [r for r in results if r.changed]
    lines = [
        "# Animetail repository migration audit", "",
        f"- Mode: **{mode}**",
        f"- Production Kotlin files scanned: **{len(results)}**",
        f"- Safe clickable migration candidates: **{safe}**",
        f"- Safe clickable migrations applied: **{applied}**",
        f"- Files changed: **{len(changed)}**",
        f"- Remaining clickable calls (review candidates): **{raw}**",
        f"- Raw dp literals (review candidates): **{dp}**",
        f"- Animation API calls (review candidates): **{animations}**",
        f"- Apply scope: **{', '.join(apply_roots) if apply_roots else 'audit only'}**", "",
        "## Production Kotlin files by module", "",
    ]
    lines.extend(f"- {module}: {count}" for module, count in sorted(modules.items()))
    lines += ["", "## Changed files", ""]
    lines.extend(f"- `{r.path}` ({r.applied_clicks} safe click migration(s))" for r in changed)
    if not changed:
        lines.append("- None")
    lines += [
        "", "## Review policy", "",
        "This runner audits production Kotlin sources across the repository. The current "
        "automatic clickable rewrite is intentionally limited to the configured apply roots "
        "because its import belongs to the app facade. Other modules are audit-only until "
        "their dependency-safe shared API is confirmed. Calls with custom indication, "
        "interaction source, enabled state, role, labels, long-click behavior, or other "
        "arguments are not rewritten. Raw dp and animation counts are review signals, not "
        "automatic rewrite instructions.", "",
    ]
    return "\n".join(lines)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--mode", choices=("audit", "apply"), default="audit")
    parser.add_argument("--report", default="migration-report.md")
    parser.add_argument(
        "--apply-root",
        action="append",
        default=None,
        help="Repository-relative source root allowed to receive safe rewrites (repeatable).",
    )
    args = parser.parse_args()
    root = Path.cwd()
    apply_roots = tuple(args.apply_root if args.apply_root is not None else DEFAULT_APPLY_ROOTS)
    results: list[FileResult] = []
    for path in source_files(root):
        original = path.read_text(encoding="utf-8")
        updated, result = migrate_source(original)
        result.path = path.relative_to(root).as_posix()
        result.module = module_for(path, root)
        if args.mode == "apply" and result.safe_clicks and is_apply_path(path, root, apply_roots):
            result.applied_clicks = result.safe_clicks
            result.changed = updated != original
            if result.changed:
                path.write_text(updated, encoding="utf-8")
        results.append(result)
    report = build_report(results, args.mode, apply_roots)
    Path(args.report).write_text(report, encoding="utf-8")
    print(report)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
