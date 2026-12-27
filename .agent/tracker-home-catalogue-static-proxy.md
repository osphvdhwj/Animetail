# Tracker Home feed and catalogue capability static proxy

Audited tree: 5b8a4b64e23334e8fcf51bf8ee6c72aa8f668db3

Static source assertions: 24/24 passed after fetching the committed files from master.

1. In-progress feed filters normalized CURRENT status and sorts titles alphabetically.
2. Recently changed sorts by local modifiedAt, with deterministic title tie-break, not provider sync time.
3. Top rated excludes non-positive scores and sorts by score descending, then title.
4. Recently completed requires COMPLETED status and a positive finishedAt.
5. Recently completed sorts by finish time descending.
6. TrackerHomeFeedTest covers alphabetical In progress, local modification time, score tie-breaking, zero/negative scores, completed filtering, and finish-date ordering.
7. TrackerProviderStateTest covers CONNECTED, EMPTY, DISCONNECTED, CACHED_OFFLINE, SYNC_ERROR, and UNSUPPORTED states.
8. Trakt exposes catalogue search but not account add.
9. Self-hosted and unknown adapters default to no catalogue search/add.
10. Provider capabilities carry the catalogue search/add flags from the adapter capability map.
11. Catalogue UI policy gates search/add/connect actions by supportsAnime/supportsManga for the selected media type.
12. MiniDiscover's initial policy call passes the selected isManga value.
13. The selected-result dialog policy call passes the selected isManga value.
14. TrackerProviderStateTest proves an Anime-only adapter cannot expose Manga search/add/connect actions.
15. Provider catalogue search trims the query, returns early for blank input, and checks adapter search capability.
16. Search dispatches to the matching MangaTracker or AnimeTracker adapter.
17. Search results reject non-positive IDs/blank titles and deduplicate by remote ID.
18. Catalogue add validates provider capability and login before remote binding.
19. bindThenMerge invokes merge only after bind returns a confirmed provider response.
20. TrackerLibraryCoordinatorTest covers bind-before-merge and confirms failed bind never invokes local merge.
21. Discover UI detects already-linked provider remote IDs and suppresses Add.
22. Discover UI rethrows coroutine CancellationException from asynchronous search/add.
23. Provider state tests cover login-required and already-linked add suppression.
24. Provider state tests confirm self-hosted adapters do not expose catalogue operations.

## Limitations

No Gradle/JUnit execution, Compose UI test, authenticated provider request, or device validation was available through the GitHub connector. This is source-level verification only; no test/build pass is claimed. Runtime verification remains backlog item 246.


## Superseded tracker request cancellation follow-up (item 246)
Audit found that `TrackingScreenModel.refreshTracking` wrapped many suspend provider requests in Kotlin `runCatching`. That helper catches `CancellationException`, so switching tracker/search queries could turn canceled requests into empty results and allow stale refresh work to continue. Several AniList `Result.getOrElse` fallback handlers also consumed a cancellation exception returned as a failed Result.

Replaced those request wrappers with `runCatchingTrackerCall`, which returns ordinary provider failures as `Result.failure` but rethrows coroutine cancellation. Replaced suspend API Result fallbacks with `getOrElseRethrowingCancellation`. Added regression tests for cancellation propagation and ordinary provider failure fallback. CHANGELOG.md updated.

Static source proxy: 8/8 assertions passed:
- Suspend helper explicitly rethrows CancellationException.
- Ordinary provider failures remain Result failures.
- No Kotlin `runCatching { }` remains in TrackingScreenModel.
- All seven API Result fallback sites use the cancellation-safe extension.
- Tests cover cancellation, ordinary failure, and cancellation carried by Result.
- Changelog records the behavior.

Gradle/JUnit and live provider/search switching were not executed. The audit does not claim network/runtime verification.
