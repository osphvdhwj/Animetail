# Browse source Compose coverage

## Item 274 — source list controls and collapse behavior

A source test-file structural defect was found during this audit: the class was closed before its SourcePreferences persistence tests and fake PreferenceStore, leaving those declarations at file scope. Removed the premature brace so all tests/helper declarations are members of SourceBrowsePolicyTest.

Added stable Compose test tags to the shared search/sort controls and Anime/Manga section header/count nodes. Added Android Compose coverage for:
- Search input callback and controlled value.
- LANGUAGE and PINNED_FIRST sort callbacks; menu dismissal.
- Anime filtering before collapsed-section visibility and matching-count calculation.
- Independent Anime language and category collapse state.
- Independent Manga language collapse interaction.
- Saveable Anime search query restoration through StateRestorationTester.
Existing SourceBrowsePolicyTest covers default NAME sort, selected sort persistence through SourcePreferences recreation, collapsed-section preference persistence, media-scoped keys, search matching and grouping/sort policy.

Static source proxy: 19/19 assertions passed:
- Shared control tags cover query and all sort options.
- Anime/Manga query state remains rememberSaveable.
- Section and count tags include media-scoped keys.
- Both screens apply search filtering and compute counts from matching items before hiding collapsed contents.
- Anime category/language and Manga language key namespaces remain distinct.
- Unit test class structure is repaired.
- Compose tests cover search, sort, collapsed counts, independent collapse interactions and query restoration.

No Gradle/Kotlin compilation, JUnit, Android emulator, Compose test execution or actual activity/process recreation was run. Test sources were added but are not runtime-verified. Runtime execution remains backlog item 285.
