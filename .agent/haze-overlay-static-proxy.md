# In-window overlay Haze static proxy

Audited HEAD: 2e3275ca34c1db42a889fe30844331cd0bf9252b

Inspected:
- `app/src/main/java/eu/kanade/presentation/theme/TachiyomiTheme.kt`
- `presentation-core/src/main/java/tachiyomi/presentation/core/design/Design.kt`
- `presentation-core/src/main/java/tachiyomi/presentation/core/components/InWindowOverlay.kt`
- `app/src/androidTest/java/eu/kanade/tachiyomi/ui/more/InWindowOverlayFocusTest.kt`
- `presentation-core/build.gradle.kts`
- `gradle/libs.versions.toml`

Static assertions: 14/14 passed.
1. Theme creates one remembered HazeState with `rememberHazeState()`.
2. Theme provides that state through `LocalHazeState`.
3. Core LocalHazeState is nullable and defaults to null, allowing safe no-provider fallback.
4. InWindowOverlayRoot reads the provided state.
5. The underlying content Box registers as `hazeSource(state)`.
6. The source wraps only base content; InWindowOverlayHost is a later sibling above it.
7. Overlay entries are ordered with increasing zIndex.
8. appearanceSurface reads the same LocalHazeState and passes it to hazeEffect.
9. hazeEffect requires FROSTED_GLASS, enabled category, positive intensity, and a non-null state.
10. NAVIGATION, TOP_BAR, CARD, and CONTROL map to their separate preference locals.
11. Theme clamps tint alpha to 0..1.
12. Surface tint alpha is capped at the configured tint alpha.
13. presentation-core exports the Haze dependency as API.
14. Existing overlay instrumentation covers focus/semantics/Back/scrim/pointer behavior but contains no Haze pixel-sampling assertion.

Result: no structural defect found in the inspected Haze state/source/effect/draw-order path. The expected rendering path is base content -> Haze source -> overlay sibling/effects. This is source-level evidence only.

Limitations:
- GitHub connector provides no local Gradle runner or Android emulator; no compile, instrumentation, or pixel output was produced.
- Exact symbol search for InWindowOverlayRoot callsites is not complete through the GitHub code-search index; this proxy does not claim every root host is under the expected theme provider.
- Haze visual sampling, clipping, and actual blur output require a renderer/device assertion and remain unverified.
