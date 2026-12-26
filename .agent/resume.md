# Resume checkpoint

Active item: 99 — Inventory every appearanceSurface/glassSurface callsite and verify category coverage across the app.
Files in flight: app/src/main/java/eu/kanade/presentation/**; presentation-core/src/main/java/tachiyomi/presentation/core/design/Design.kt; AppearanceSurfaceCategory consumers; settings blur preferences. No source edits in flight.
Last passing check: item 98 static proxy passed 19/19 assertions. Added eight JVM tests for custom palette seeds/styles, light/dark palettes, neutral dark surface hierarchy, AMOLED black/white core roles, accent preservation, and disabled overrides. Static checks confirmed persisted seed/style reads, SPEC_2025 palette generation, TachiyomiTheme mode keys, CUSTOM selection, and Activity recreation wiring. Gradle JVM tests were not run because the GitHub connector has no command runner; no runtime pass is claimed.
Exact next command: GET https://api.github.com/repos/osphvdhwj/Animetail/git/trees/master?recursive=1 — enumerate all app/presentation-core appearanceSurface and glassSurface callsites, category declarations, and settings blur preference consumers; capture a complete non-truncated path inventory.
