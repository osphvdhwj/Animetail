# Browse Sources sorting, collapse, and search static proxy

## Inspected
- `app/src/main/java/eu/kanade/domain/source/service/SourcePreferences.kt`
- `app/src/main/java/eu/kanade/domain/source/service/SourceBrowsePolicy.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/browse/anime/source/AnimeSourcesViewModel.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/browse/manga/source/MangaSourcesViewModel.kt`
- `app/src/main/java/eu/kanade/presentation/browse/anime/AnimeSourcesScreen.kt`
- `app/src/main/java/eu/kanade/presentation/browse/manga/MangaSourcesScreen.kt`
- `app/src/test/java/eu/kanade/domain/source/service/SourceBrowsePolicyTest.kt`

## Findings and corrections
1. The persisted sort preference uses `pref_browse_source_sort`, defaults to NAME, and both Anime/Manga ViewModels observe preference changes. The collapsed-section preference uses `pref_browse_source_collapsed_sections`, defaults to an empty Set, and both ViewModels observe and update it.
2. The previous grouping always moved pinned sources into a PINNED section, regardless of selected sort. Consequently PINNED_FIRST was redundant; LANGUAGE and NAME also produced the same section order because TreeMap always sorted language keys. Extracted shared grouping/ordering policy:
   - NAME orders language sections by the first alphabetically sorted source name.
   - LANGUAGE orders sections by language.
   - PINNED_FIRST creates a dedicated pinned section after Last Used, then language sections.
   - Items within each section are sorted consistently and case-insensitively.
3. Anime and Manga now use the same grouping, section-ordering, item-sorting, and collapsed-set toggle policies.
4. Collapsed section keys remain persisted in the shared Set but are namespaced: Anime language, Anime category, and Manga language keys cannot collide.
5. Search previously used the raw query. A query with surrounding whitespace failed to match. Both screens now use a shared trimmed, case-insensitive matcher against source name, language code, and localized language display name.
6. Added `SourceBrowsePolicyTest` for name/language/pinned sorting, visible section ordering, last-used/pinned grouping, collapse add/remove/preservation, namespaced keys, and search trimming/case-insensitive matching.
7. CHANGELOG.md records the visible sorting/search corrections.

## Static verification
19/19 assertions passed on re-audit:
- Preference keys/defaults and both ViewModel preference flows.
- Both ViewModels use the same policy functions.
- All three sort modes produce distinct section ordering.
- Pinned section exists only for PINNED_FIRST; Last Used remains first.
- Anime/Manga/category collapse keys are namespaced, including Last Used and Pinned section keys.
- Both screens use trimmed search and shared section keys.
- Test source and changelog entry are present.

## Limitations
Gradle/JUnit and Compose UI execution were not run. Preference persistence was source-inspected (key/default/flows) rather than exercised against a live PreferenceStore. The policy tests are added but unexecuted.

## Re-audit additions
- Added a regression test proving Last Used and Pinned collapsed-section keys are media-scoped; category and language keys remain distinct.
- Re-fetched both source ViewModels, both Compose source screens, SourcePreferences, policy, tests, and changelog. Verified both ViewModels observe shared persisted sort/collapse preferences, while all collapse keys are prefixed by media kind and category kind.
- Static source assertions: 19/19. PreferenceStore persistence across recreated app instances and Compose UI execution remain unrun; see backlog item 238.


## Preference persistence follow-up (item 238)
Added two JUnit Jupiter source tests in `app/src/test/java/eu/kanade/domain/source/service/SourceBrowsePolicyTest.kt` using a persistent fake `PreferenceStore` shared across recreated `SourcePreferences` instances.

Static source proxy: 10/10 assertions found:
- PASS — `source sort default and selected value survive SourcePreferences recreation`
- PASS — `collapsed section set persists add remove and media scoped keys`
- PASS — `pref_browse_source_sort`
- PASS — `pref_browse_source_collapsed_sections`
- PASS — `BrowseSourceSort.PINNED_FIRST`
- PASS — `anime:category`
- PASS — `anime:language`
- PASS — `manga:language`
- PASS — `PersistentFakePreferenceStore`
- PASS — `getObjectSetFromStringSet`

Coverage now includes NAME as the unset default, PINNED_FIRST serialization/reload, the exact preference keys, collapsed-section set persistence, add/remove behavior, and distinct Anime language/category, Manga language, Last Used and Pinned identifiers. The test source has **not** been executed: no Gradle/JUnit runner is available through the connected GitHub workflow tools, and commits use `[skip ci]` to honor the no-build constraint. Compose behavior and actual Android PreferenceStore restart behavior remain separate verification work.
