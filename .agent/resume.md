# Resume checkpoint

Active item: 98 — Add unit coverage for custom theme palette generation and dark/AMOLED transitions.
Files in flight: app/src/main/java/eu/kanade/presentation/theme/CustomColorScheme.kt; BaseColorScheme.kt; TachiyomiTheme.kt; theme color-scheme tests. No source edits in flight.
Last passing check: item 96 static proxy passed 23/23 assertions. Added Compose UI test dependencies and instrumented tests for nested focus restoration, pane-title semantics, topmost overlay click/Back routing, scrim flags, non-consuming Back, and dropdown pointer isolation. InWindowOverlay now uses focusRestorer groups and restores focus to the previous overlay or underlying content. CHANGELOG updated. Android UI tests were not run because the GitHub connector has no Android runner; no runtime pass is claimed. Item 105 tracks Haze pixel-sampling static audit separately.
Exact next command: GET https://api.github.com/repos/osphvdhwj/Animetail/git/trees/master?recursive=1 — locate CustomColorScheme, BaseColorScheme, TachiyomiTheme, existing theme tests, and test dependencies; inspect palette generation and AMOLED role behavior.
