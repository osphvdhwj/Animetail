#!/usr/bin/env python3
"""Fail CI when Kotlin native declarations and Rust JNI exports drift apart."""

from pathlib import Path
import re
import sys

ROOT = Path(__file__).resolve().parents[2]
KOTLIN = ROOT / "app/src/main/java/eu/kanade/tachiyomi/rust/RustCoreEngine.kt"
RUST_BRIDGE = ROOT / "rust/animetail_core/src/jni_bridge.rs"
RUST_BRIDGE_MODULES = RUST_BRIDGE.parent / "jni_bridge"

kotlin_source = KOTLIN.read_text(encoding="utf-8")
rust_sources = [RUST_BRIDGE, *sorted(RUST_BRIDGE_MODULES.rglob("*.rs"))]
rust_source = "\\n".join(path.read_text(encoding="utf-8") for path in rust_sources)

kotlin_names = re.findall(r"private\s+external\s+fun\s+(native[A-Za-z0-9_]+)", kotlin_source)
rust_names = re.findall(
    r'pub\s+extern\s+"system"\s+fn\s+Java_eu_kanade_tachiyomi_rust_RustCoreEngine_(native[A-Za-z0-9_]+)',
    rust_source,
)

def duplicates(names: list[str]) -> list[str]:
    return sorted({name for name in names if names.count(name) > 1})

kotlin_set = set(kotlin_names)
rust_set = set(rust_names)
missing = sorted(kotlin_set - rust_set)
unexpected = sorted(rust_set - kotlin_set)
duplicate_kotlin = duplicates(kotlin_names)
duplicate_rust = duplicates(rust_names)

if missing or unexpected or duplicate_kotlin or duplicate_rust:
    print("JNI declaration/export mismatch")
    if missing:
        print("Missing Rust exports:", ", ".join(missing))
    if unexpected:
        print("Undeclared Rust exports:", ", ".join(unexpected))
    if duplicate_kotlin:
        print("Duplicate Kotlin declarations:", ", ".join(duplicate_kotlin))
    if duplicate_rust:
        print("Duplicate Rust exports:", ", ".join(duplicate_rust))
    sys.exit(1)

if not kotlin_names:
    print("No Kotlin native declarations found; refusing a vacuous pass")
    sys.exit(1)

print(f"JNI contract OK: {len(kotlin_names)} Kotlin declarations match {len(rust_names)} Rust exports.")
