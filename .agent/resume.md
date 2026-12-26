# Resume checkpoint

Active item: - [ ] 108. Continue the appearanceSurface/glassSurface/glassIsland/glassBento/glassPill inventory across remaining screen-level presentation sources. Files: remaining Kotlin files under `app/src/main/java/eu/kanade/presentation/**` plus presentation-core surface consumers. Verify: read each relevant screen/component source, enumerate every direct surface helper call, assign NAVIGATION/TOP_BAR/CARD/CONTROL intentionally, and add a focused fix plus CHANGELOG entry for any misclassified interactive control. Do not rely on the incomplete GitHub code-search index.

Files in flight:
- app/src/main/java/eu/kanade/presentation/**
- presentation-core/src/main/java/tachiyomi/presentation/core/design/Design.kt
- .agent/backlog.md

Last passing checks:
- Item 105 Haze overlay static proxy: 14/14 assertions passed.
- Item 102 resource dedup static proxy: 14 formerly duplicated IDs reduced to one definition each; both base XML files have balanced string/resource tags.
- No Gradle, Android instrumentation, or APK build was run.

Exact next command:
- Fetch and inspect the remaining Kotlin files under app/src/main/java/eu/kanade/presentation/** that contain appearanceSurface/glassSurface/glassIsland/glassBento/glassPill calls; enumerate direct callsites, classify category, and add a static inventory proxy without relying on GitHub code search.
