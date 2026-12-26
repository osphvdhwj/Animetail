# Resume checkpoint

Active item: 90 — Audit theme mode and custom palette lifecycle updates with static proxies.
Files in flight: app/src/main/java/eu/kanade/presentation/theme/TachiyomiTheme.kt, app/src/main/java/eu/kanade/presentation/more/settings/screen/SettingsAppearanceScreen.kt, AppThemePreferenceWidget.kt, AppThemeModePreferenceWidget.kt, BaseColorScheme.kt, CustomColorScheme.kt, related theme tests/resources; no source edits in flight.
Last passing check: item 89 static proxy passed: adaptive selected-only labels for 4–5 tabs, icon-only for 6+, 5 dp icon padding, 48 dp vertical touch space, empty indicator suppression, clamped indicator geometry, and 320 dp eight-item width test. Thirteen assertions passed. Remaining horizontal hit-target gap for dense tabs is tracked in item 97.
Exact next command: GET https://api.github.com/repos/osphvdhwj/Animetail/git/trees/master?recursive=1 — locate TachiyomiTheme.kt, SettingsAppearanceScreen.kt, AppThemePreferenceWidget.kt, AppThemeModePreferenceWidget.kt, BaseColorScheme.kt, CustomColorScheme.kt and theme tests; inspect app/system dark-mode changes, AMOLED gating, palette recreation, and preference observation.
