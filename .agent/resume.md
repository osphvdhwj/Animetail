# Resume checkpoint

Active item: 105 — Audit the in-window overlay Haze sampling pipeline with a static proxy.
Files in flight: presentation-core/src/main/java/tachiyomi/presentation/core/components/InWindowOverlay.kt; app/src/main/java/eu/kanade/presentation/theme/TachiyomiTheme.kt; app/src/main/java/eu/kanade/presentation/design/Design.kt; presentation-core/src/main/java/tachiyomi/presentation/core/design/Design.kt; AppearanceSurfaceCategory consumers; Haze dependency declarations. No source edits in flight.
Last passing check: item 102 audit recorded 0 findings within its scoped resource files; both base Moko XML files have unique string IDs (911/911 in i18n-tail and 1066/1066 in i18n), with 14/14 resource/callsite assertions passing. XML generation and Gradle tests were not run.
Exact next command: GET https://api.github.com/repos/osphvdhwj/Animetail/git/trees/master?recursive=1 — locate Haze dependencies, HazeState creation/provision, all Haze source/effect wrappers, appearance category consumers, and overlay host draw-order callsites.
