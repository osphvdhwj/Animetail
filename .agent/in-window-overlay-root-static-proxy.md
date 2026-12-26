# InWindowOverlayRoot provider ancestry static proxy

Inspected:
- `presentation-core/src/main/java/tachiyomi/presentation/core/components/InWindowOverlay.kt`
- `presentation-core/src/main/java/tachiyomi/presentation/core/design/Design.kt`
- `app/src/main/java/eu/kanade/presentation/theme/TachiyomiTheme.kt`
- `app/src/main/java/eu/kanade/tachiyomi/util/view/ViewExtensions.kt`
- All 18 app Activity/root-installer candidate Kotlin files enumerated from the recursive tree
- `app/src/androidTest/java/eu/kanade/tachiyomi/ui/more/InWindowOverlayFocusTest.kt`

Production root installers found:
1. `ComponentActivity.setComposeContent` in ViewExtensions wraps content as TachiyomiTheme → InWindowOverlayRoot → app content. MainActivity and ReaderActivity use this extension.
2. `ComposeView.setComposeContent` in ViewExtensions wraps content as TachiyomiTheme → InWindowOverlayRoot → app content. PlayerActivity uses this extension.
3. ExpandedControlsActivity installs TachiyomiTheme → InWindowOverlayRoot directly.

Other Activity candidates inspected did not install InWindowOverlayRoot or Compose content roots. The instrumentation test is the only inspected root callsite without TachiyomiTheme; it intentionally tests focus/back/scrim behavior with LocalHazeState defaulting to null.

Static proxy: 12/12 assertions passed.
1. LocalHazeState is nullable and defaults to null only when no provider is present.
2. TachiyomiTheme creates rememberHazeState().
3. BaseTachiyomiTheme provides LocalHazeState above content.
4. ComponentActivity wrapper nests TachiyomiTheme above InWindowOverlayRoot.
5. ComposeView wrapper nests TachiyomiTheme above InWindowOverlayRoot.
6. MainActivity uses the ComponentActivity wrapper.
7. ReaderActivity uses the ComponentActivity wrapper.
8. PlayerActivity uses the ComposeView wrapper.
9. ExpandedControlsActivity directly nests theme and root.
10. InWindowOverlayRoot attaches hazeSource only to the underlying content box when HazeState is available.
11. Overlay host is a sibling rendered after and outside the sampled source content.
12. The sole unthemed root callsite in inspected candidates is the instrumentation test.

Limitations:
- GitHub code search is incomplete; the container could not resolve github.com for a full local grep/clone. The scan covered all Activity/root-installer candidate paths plus the app presentation and presentation-core scopes already fetched in item 108, but is not claimed as a complete read of every app source file.
- No Android runtime/Compose instrumentation execution was available. Production provider ancestry is source-verified only.
