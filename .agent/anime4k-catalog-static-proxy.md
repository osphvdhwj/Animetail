# Anime4K catalog and asset completeness static proxy

## Inspected
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/shaders/Anime4KShaderCatalog.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/shaders/Anime4KShaderManager.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/player/shaders/Anime4KShaderCatalogTest.kt`
- Complete recursive asset tree under `app/src/main/assets/shaders/anime4k`
- Upstream `bloc97/Anime4K` shader sources and LICENSE

## Finding and correction
The catalog required 22 GLSL files, but the Animetail asset tree initially contained only 9 of those required files (plus one unrelated v2 asset). Consequently, Anime4KShaderManager.initialize() failed when it reached a missing asset, making every non-OFF preset unavailable.

Added the 13 missing required shaders from the upstream MIT-licensed `bloc97/Anime4K` repository:
- Restore CNN S and Restore CNN Soft S/M/L
- Upscale CNN x2 S/M/L
- Upscale Denoise CNN x2 S/M/L
- Thin Fast/HQ/VeryFast

Added the upstream MIT LICENSE.txt. The asset directory now contains 23 GLSL files: all 22 catalog-required files plus the pre-existing unrelated v2 asset. All 22 required files were fetched and checked for non-empty content; none contains an external `#include` dependency.

Catalog/manager corrections:
1. Added `isValidCatalog` / `isComplete` to reject duplicate required names, missing asset files, and preset chains that reference unknown files.
2. Anime4KShaderManager.initialize() now checks the actual AssetManager directory before copying files and returns false if the bundle is incomplete.
3. Extracted `mergeManagedShaderPaths`; applying a preset replaces only managed Anime4K entries and preserves third-party/user shader paths, including normalized Windows-style path comparisons.

Added `Anime4KShaderCatalogTest` covering complete/missing asset sets, duplicate names, invalid references, A and C+ CNN/denoise/downscale/upscale ordering, deterministic chains across all presets/qualities, OFF, and unmanaged shader preservation.

## Static verification
27/27 assertions passed on the re-audit:
- 22/22 required catalog assets exist; 23 GLSL assets total.
- All required assets are non-empty and self-contained.
- MIT license is present.
- Catalog rejects missing/duplicate files and unknown preset references.
- Manager validates the actual bundled asset list before installation.
- Preset chains are deterministic and ordered.
- Unmanaged shader paths are retained.
- Test source and CHANGELOG entry are present.

## Limitations
Gradle/JUnit/GLSL compilation and MPV/device rendering were not run. Anime4K remains a catalog/manager/assets foundation without player settings or playback lifecycle callsites; the boundary is documented in `.agent/anime4k-integration-boundary-static-proxy.md`; runtime renderer verification is tracked by backlog item 251.

## Re-audit additions
- Re-fetched catalog, manager, tests, changelog, and the complete recursive GLSL asset tree. All 22 required GLSL assets are present/non-empty, all 23 GLSL files are non-empty, no asset has an unresolved `#include`, and the upstream license is present.
- The manager's `mpv.getPropertyString("glsl-shaders")` call is now guarded; an unavailable/closed MPV handle returns `false` rather than propagating an exception.
- `Anime4KShaderManagerTest` now covers first-install copy, stale non-empty refresh, missing asset rejection, partial-copy retry, MPV property-read/write exceptions, OFF without asset initialization while preserving custom shaders, and preset application preserving unmanaged shaders. The manager/catalog/asset re-audit passed 21/21 static assertions; all 22 required files exist/non-empty, with 23 GLSL files total and the upstream license present.
- Gradle/JUnit, GLSL compilation, MPV runtime, and GPU rendering were not run; backlog item 251 tracks runtime verification.
- Static source assertions: 27/27. No Gradle/JUnit, GLSL compiler, MPV runtime, or GPU rendering test was run.


## 2026-12-27 catalog/manager re-audit

Re-read the catalog, manager, both test files, all player integration boundary files, CHANGELOG and the full asset tree. Correctly scoped the required list to its declaration: 22/22 required GLSL filenames are present and have nonzero blob sizes; the directory contains 23 GLSL assets plus LICENSE.txt. Static assertions 17/17 passed for quality/preset coverage, deterministic chain tests, invalid catalog rejection, OFF behavior, managed/unmanaged path preservation, AssetManager completeness checks, stale-file refresh/partial-copy retry, MPV property read/write failures, and absence of player preference/lifecycle callsites. The internal-only boundary remains intentional and is documented in `.agent/anime4k-integration-boundary-static-proxy.md` and CHANGELOG. Gradle/JUnit, GLSL compiler, MPV runtime, GPU and device rendering remain unverified; runtime item 251. Evidence: .agent/audit-2f8ceadc0a7af722fd97df304e63c8b8daa6fb30.md.
