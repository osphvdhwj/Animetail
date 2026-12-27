# Anime4K internal integration boundary static proxy

## Inspected
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/shaders/Anime4KShaderCatalog.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/shaders/Anime4KShaderManager.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/player/shaders/Anime4KShaderCatalogTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/player/shaders/Anime4KShaderManagerTest.kt`
- All 24 paths under `app/src/main/assets/shaders/anime4k` (22 required GLSL assets, LICENSE, and the additional v2 asset)
- `PlayerControls.kt`, `PlayerDialogs.kt`, `PlayerPanels.kt`, `PlayerSheets.kt`, `PlayerActivity.kt`, `PlayerViewModel.kt`, all player settings Kotlin files, and `PlayerPreferences.kt`
- `CHANGELOG.md`

## Boundary decision
Anime4K remains an internal shader catalog/manager/assets foundation, not an exposed player feature. No preset/quality preference, player control, Activity/PlayerViewModel apply/remove callsite, or renderer/device validation exists. Wiring a user-facing GPU shader pipeline without a working MPV/GLSL renderer validation path would expose an unverified and potentially expensive playback mode. CHANGELOG.md explicitly states that the manager is not wired to player settings or playback lifecycle and that there is no user-facing preset control. Existing Anime4KShaderCatalogTest covers preset chains, quality variants, asset completeness, OFF, and unmanaged shader retention.

## Finding and correction
Anime4KShaderManager's first initialization skipped copying any non-empty file already present in filesDir, so a new APK could leave stale shader contents after an update despite the comment promising refresh. Initialization now overwrites all 22 bundled files on its first run for that manager instance; the existing initialized fast path avoids repeated copying. Added Anime4KShaderManagerTest, which pre-seeds stale non-empty files and asserts every installed file contains the current bundled bytes.

## Static verification
8/8 assertions passed:
- All 22 required catalog GLSL names exist in the recursive asset tree.
- Catalog tests cover complete/missing asset sets, preset chain order/determinism, OFF, and custom shader retention.
- No Anime4K integration callsites or preference exist in Player controls/dialogs/panels/sheets, Activity, ViewModel, or settings.
- The changelog states the internal-only boundary.
- Manager remains internal and applies to the existing MPV handle while retaining unmanaged shader paths.
- First initialization overwrites stale files and the in-memory initialized fast path remains.
- Manager test source covers stale non-empty file replacement.

## Limitations
No Gradle/JUnit execution, GLSL compiler validation, MPV runtime application, GPU compatibility, performance, or device rendering was run. Anime4K is intentionally not exposed to users; do not claim a working Anime4K playback feature.
