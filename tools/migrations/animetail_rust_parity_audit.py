#!/usr/bin/env python3
"""Verify that every RustCoreEngine native declaration has a matching Rust JNI export."""
from __future__ import annotations

import argparse
import re
import sys
from collections import Counter
from pathlib import Path

NATIVE_DECL = re.compile(r"\bexternal\s+fun\s+(native[A-Za-z0-9_]*)\s*\(")
JNI_EXPORT = re.compile(
    r"\bfn\s+Java_eu_kanade_tachiyomi_rust_RustCoreEngine_(native[A-Za-z0-9_]*)\s*<"
    r"|\bfn\s+Java_eu_kanade_tachiyomi_rust_RustCoreEngine_(native[A-Za-z0-9_]*)\s*\("
)


def audit(root: Path) -> list[str]:
    errors: list[str] = []
    engine = root / "app/src/main/java/eu/kanade/tachiyomi/rust/RustCoreEngine.kt"
    rust_root = root / "rust/animetail_core/src"
    cargo = root / "rust/animetail_core/Cargo.toml"
    if not engine.is_file():
        return [f"Missing Kotlin JNI facade: {engine}"]
    if not rust_root.is_dir():
        return [f"Missing Rust source directory: {rust_root}"]
    if not cargo.is_file():
        return [f"Missing Rust crate manifest: {cargo}"]

    declarations = NATIVE_DECL.findall(engine.read_text(encoding="utf-8"))
    declaration_counts = Counter(declarations)
    duplicates = sorted(name for name, count in declaration_counts.items() if count != 1)
    if duplicates:
        errors.append("Duplicate Kotlin native declarations: " + ", ".join(duplicates))

    exports: list[str] = []
    for path in sorted(rust_root.rglob("*.rs")):
        source = path.read_text(encoding="utf-8")
        for match in JNI_EXPORT.finditer(source):
            exports.append(match.group(1) or match.group(2))
    export_counts = Counter(exports)
    duplicate_exports = sorted(name for name, count in export_counts.items() if count != 1)
    if duplicate_exports:
        errors.append("Duplicate Rust JNI exports: " + ", ".join(duplicate_exports))

    declared = set(declarations)
    exported = set(exports)
    missing = sorted(declared - exported)
    orphaned = sorted(exported - declared)
    if missing:
        errors.append("Kotlin declarations without Rust JNI exports: " + ", ".join(missing))
    if orphaned:
        errors.append("Rust JNI exports without Kotlin declarations: " + ", ".join(orphaned))

    manifest = cargo.read_text(encoding="utf-8")
    if not re.search(r'(?m)^name\s*=\s*"animetail_rust"\s*$', manifest):
        errors.append('Rust library name must remain "animetail_rust".')
    if not re.search(r'(?m)^crate-type\s*=\s*\[[^]]*"cdylib"', manifest):
        errors.append('Rust crate must emit a cdylib for Android JNI loading.')

    print(f"Kotlin native declarations: {len(declarations)}")
    print(f"Rust JNI exports: {len(exports)}")
    print(f"Matched JNI symbols: {len(declared & exported)}")
    if errors:
        for error in errors:
            print(f"ERROR: {error}", file=sys.stderr)
    else:
        print("JNI parity audit passed.")
    return errors


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--root", type=Path, default=Path.cwd())
    args = parser.parse_args()
    return 1 if audit(args.root.resolve()) else 0


if __name__ == "__main__":
    raise SystemExit(main())
