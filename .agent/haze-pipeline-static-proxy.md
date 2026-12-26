# In-window overlay Haze pipeline static proxy

Result: **20/20 source assertions passed** on master.

Inspected:
- presentation-core/src/main/java/tachiyomi/presentation/core/components/InWindowOverlay.kt
- presentation-core/src/main/java/tachiyomi/presentation/core/design/Design.kt
- presentation-core/build.gradle.kts
- app/src/main/java/eu/kanade/presentation/theme/TachiyomiTheme.kt
- app/src/main/java/eu/kanade/presentation/theme/AppearanceBlurPolicy.kt
- app/src/test/java/eu/kanade/presentation/theme/AppearanceBlurPolicyTest.kt
- app/src/main/java/eu/kanade/presentation/design/Design.kt
- app/src/main/java/eu/kanade/tachiyomi/util/view/ViewExtensions.kt
- app/src/main/java/eu/kanade/domain/ui/UiPreferences.kt
- app/src/main/java/eu/kanade/presentation/more/settings/screen/SettingsAppearanceScreen.kt
- gradle/libs.versions.toml

Verified:
1. TachiyomiTheme creates a remembered HazeState and provides it through LocalHazeState.
2. Both Activity and ComposeView setComposeContent roots wrap content in TachiyomiTheme and InWindowOverlayRoot.
3. InWindowOverlayRoot reads the same HazeState and registers hazeSource on the underlying content subtree.
4. The overlay host is a later sibling above the source subtree; entries are ordered by increasing z-index, with scrim and pane inside the host.
5. appearanceSurface reads the same HazeState and only attaches hazeEffect for FROSTED_GLASS when the category is enabled, intensity is positive, and a HazeState exists.
6. Blur radius uses configured intensity multiplied by AUTO/PERFORMANCE/QUALITY scale; noise is disabled.
7. Category flags map to NAVIGATION/TOP_BAR/CARD/CONTROL preferences; settings and persisted preference keys are present.
8. Tint alpha is clamped to 0..1 and the resulting surface alpha never exceeds the container's original alpha.
9. Disabling a category, using STANDARD style, zero intensity, or missing HazeState skips the blur modifier; frosted translucency remains as documented.
10. Existing JVM tests cover AUTO memory-class cap behavior at 191/192 MB and manual quality preservation.

Limitations:
- No Android renderer/emulator or Gradle runner is available through the GitHub connector. Actual blurred pixel sampling, GPU behavior, clipping, and frame-to-frame Haze invalidation cannot be validated here.
- Static source ordering establishes the intended sampling path but is not a visual/runtime proof.
- No production code change was indicated by this scoped audit; no build or runtime pass is claimed.
