#!/usr/bin/env python3
"""Read-only whole-repository architecture inventory for Animetail."""
from __future__ import annotations

import argparse
import json
import re
from collections import Counter, defaultdict
from pathlib import Path

EXCLUDED = {".git", ".gradle", ".idea", "build", "generated", "node_modules"}
TEST_SOURCE_SETS = {"test", "androidTest", "commonTest", "jvmTest", "iosTest", "testFixtures"}
JNI_EXPORT = re.compile(r"Java_[A-Za-z0-9_]+")
NATIVE_DECL = re.compile(r"\bexternal\s+fun\s+([A-Za-z_][A-Za-z0-9_]*)\s*\(")


def source_files(root: Path):
    for path in root.rglob("*"):
        if not path.is_file() or any(part in EXCLUDED for part in path.relative_to(root).parts):
            continue
        if path.suffix in {".kt", ".kts", ".rs"}:
            yield path


def module_for(path: Path, root: Path) -> str:
    rel = path.relative_to(root)
    parts = rel.parts
    if len(parts) == 1:
        return ":"
    if parts[0] == "core" and len(parts) > 1:
        return ":core:" + parts[1]
    return ":" + parts[0]


def is_test_source(path: Path) -> bool:
    return any(part in TEST_SOURCE_SETS for part in path.parts)


def audit(root: Path) -> dict:
    modules = defaultdict(Counter)
    kotlin_prod, kotlin_test, rust_files, kotlin_files = [], [], [], []
    native_declarations, jni_exports = [], []
    for path in source_files(root):
        rel = path.relative_to(root).as_posix()
        mod = module_for(path, root)
        if path.suffix == ".kt":
            kotlin_files.append(rel)
            is_test = is_test_source(path)
            (kotlin_test if is_test else kotlin_prod).append(rel)
            modules[mod]["kotlin_test" if is_test else "kotlin_production"] += 1
            try:
                content = path.read_text(encoding="utf-8")
            except UnicodeDecodeError:
                content = ""
            for name in NATIVE_DECL.findall(content):
                native_declarations.append({"file": rel, "name": name})
        elif path.suffix == ".rs":
            rust_files.append(rel)
            modules[mod]["rust"] += 1
            try:
                content = path.read_text(encoding="utf-8")
            except UnicodeDecodeError:
                content = ""
            for symbol in JNI_EXPORT.findall(content):
                jni_exports.append({"file": rel, "symbol": symbol})
        elif path.suffix == ".kts":
            modules[mod]["kotlin_scripts"] += 1

    gradle_modules = []
    for path in root.rglob("build.gradle.kts"):
        if any(part in EXCLUDED for part in path.relative_to(root).parts):
            continue
        gradle_modules.append(module_for(path.parent / "module-marker.kt", root) if path.parent != root else ":")
    gradle_modules = sorted(set(gradle_modules))
    return {
        "totals": {
            "kotlin_files": len(kotlin_files),
            "kotlin_production": len(kotlin_prod),
            "kotlin_test": len(kotlin_test),
            "rust_files": len(rust_files),
            "jni_native_declarations": len(native_declarations),
            "jni_export_symbols": len(jni_exports),
            "gradle_modules": len(gradle_modules),
        },
        "modules": {key: dict(value) for key, value in sorted(modules.items())},
        "gradle_modules": gradle_modules,
        "jni": {
            "native_declarations": native_declarations,
            "exported_symbols": jni_exports,
            "note": "JNI method-to-symbol compatibility requires signature-aware review; counts are inventory only.",
        },
        "source_files": {
            "kotlin_production": sorted(kotlin_prod),
            "kotlin_test": sorted(kotlin_test),
            "rust": sorted(rust_files),
        },
    }


def markdown_report(data: dict) -> str:
    t = data["totals"]
    lines = [
        "# Animetail full-repository architecture audit", "",
        "This is a read-only inventory. It does not rewrite source files.", "",
        "## Repository totals", "",
        f"- Kotlin files: **{t['kotlin_files']}** ({t['kotlin_production']} production, {t['kotlin_test']} test)",
        f"- Rust source files: **{t['rust_files']}**",
        f"- Gradle modules: **{t['gradle_modules']}**",
        f"- Kotlin external native declarations: **{t['jni_native_declarations']}**",
        f"- Rust JNI export symbols: **{t['jni_export_symbols']}**", "",
        "## Module inventory", "",
        "| Module | Production Kotlin | Test Kotlin | Rust | Kotlin build scripts |",
        "|---|---:|---:|---:|---:|",
    ]
    for module, counts in data["modules"].items():
        lines.append(
            f"| `{module}` | {counts.get('kotlin_production', 0)} | "
            f"{counts.get('kotlin_test', 0)} | {counts.get('rust', 0)} | "
            f"{counts.get('kotlin_scripts', 0)} |"
        )
    lines += [
        "", "## JNI inventory", "",
        "The following counts are discovery signals, not proof of one-to-one compatibility. "
        "JNI symbol names, overload signatures, package paths, and ABI behavior need a dedicated validation pass.",
        "",
        "### Kotlin native declarations", "",
    ]
    lines.extend(f"- `{item['name']}` — `{item['file']}`" for item in data["jni"]["native_declarations"])
    if not data["jni"]["native_declarations"]:
        lines.append("- None found")
    lines += ["", "### Rust JNI exports", ""]
    lines.extend(f"- `{item['symbol']}` — `{item['file']}`" for item in data["jni"]["exported_symbols"])
    if not data["jni"]["exported_symbols"]:
        lines.append("- None found")
    lines += [
        "", "## Migration boundaries", "",
        "- UI/Compose migrations must be scoped to modules that own the relevant UI facade.",
        "- Kotlin business logic should move to Rust only when it is deterministic, platform-independent, and has a stable Kotlin/JNI contract.",
        "- Android lifecycle, UI state, database adapters, permissions, and framework integration should remain Kotlin-owned unless a concrete benefit justifies a boundary change.",
        "- Do not infer migration readiness from file counts; inspect call sites, tests, and ownership first.", "",
    ]
    return "\n".join(lines)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--root", type=Path, default=Path.cwd())
    parser.add_argument("--report", default="migration-report.md")
    parser.add_argument("--json", default="migration-audit.json")
    args = parser.parse_args()
    data = audit(args.root.resolve())
    Path(args.report).write_text(markdown_report(data), encoding="utf-8")
    Path(args.json).write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
    print(markdown_report(data))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
