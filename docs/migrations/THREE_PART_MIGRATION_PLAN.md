# Repository migration program

This program is split into three reviewable parts. The repository source is authoritative; audit findings must be confirmed against callers and module dependencies before code is moved or rewritten.

## Part 1 — Repository-wide audit and migration map

- Inventory production Kotlin, Rust, Gradle build logic, native/JNI boundaries, tests, and module dependencies.
- Classify shared UI/design-system adoption, duplicated app/domain/data logic, persistence and networking ownership, Rust candidates, and Kotlin/JNI contracts.
- Extend audit tooling to scan production Kotlin across modules while restricting automatic rewrites to modules that can legally depend on the target API.
- Produce an evidence-backed migration map with risk, dependencies, tests, and sequencing.

## Part 2 — Core architecture and Rust migration

- Move only deterministic, performance-sensitive, or platform-independent business logic with a clear Rust ownership boundary.
- Keep Android framework, Compose, lifecycle, persistence adapters, and provider-specific integrations in Kotlin unless a concrete benefit justifies a move.
- Define and test versioned Kotlin/Rust contracts, error mapping, cancellation, memory ownership, and fallback behavior.
- Consolidate shared Kotlin domain/data contracts and remove duplicate implementations only after call-site migration.

## Part 3 — Integration, cleanup, and consistency

- Complete shared design-system adoption and appearance/motion integration through the shared presentation layer.
- Consolidate navigation, settings, persistence, networking, player/reader, and tracker integration points where audits demonstrate duplication.
- Remove obsolete paths after compatibility checks; update docs and automation.
- Run targeted tests, formatting, native checks, and module checks. APK builds remain out of scope unless explicitly requested.

## Guardrails

- Preserve existing behavior, persisted preference keys, serialized formats, navigation routes, and source/provider compatibility.
- Respect Gradle module dependency direction; never import app-only APIs into lower-level modules.
- Do not mass-replace raw dp values or animation calls without semantic review.
- Prefer large coherent commits/PRs over fragmented commits, but keep each part independently reviewable.
- Never report a build or test as passing unless it was actually executed.
