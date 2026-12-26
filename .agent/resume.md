# Resume checkpoint

Active item: 91 — Audit blur policy and Haze surface coverage across screen categories with static proxies.
Files in flight: app/src/main/java/eu/kanade/presentation/theme/AppearanceBlurPolicy.kt, TachiyomiTheme.kt, AppearanceSurface.kt, LocalHazeState consumers, AppearanceBlurPolicyTest.kt; no source edits in flight.
Last passing check: item 90 static proxy passed: persisted ThemeMode applied on startup and on settings changes; app theme/AMOLED/system-dark preferences observed; color scheme recomputed on keys; custom seed/style changes recreate the Activity; custom palette generates light/dark schemes; AMOLED is ignored in light mode and applied to dark surfaces. Fourteen assertions passed. No custom color-scheme tests exist; item 98 tracks them.
Exact next command: GET https://api.github.com/repos/osphvdhwj/Animetail/git/trees/master?recursive=1 — locate AppearanceBlurPolicy.kt, AppearanceSurface.kt, all LocalHazeState/Haze consumers, AppearanceBlurPolicyTest.kt, and relevant screen roots; inspect AUTO/performance/quality policy, per-category toggles, tint alpha, Haze source ordering, and uncovered surfaces.
