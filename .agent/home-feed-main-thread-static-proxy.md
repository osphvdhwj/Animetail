# Home feed first-composition work

## Item 300
HomeFeedScreenModel's four library/history observers used SQLDelight `subscribeToList` flows collected from viewModelScope's Main dispatcher without a flowOn boundary. The large `updateStateWithData` function also ran inline in those collectors and UI callbacks. It performs source-manager lookups, media classification, list construction, repeated Rust canonical-title JNI calls and genre-affinity ranking, so the first library/history emissions could stall MainActivity's first content frames.

Changes:
- Added `.flowOn(Dispatchers.IO)` to library Anime, library Manga, Anime history and Manga history subscriptions. Collectors and Compose state publication remain on Main.
- updateStateWithData now snapshots its cached input lists on the collector/UI thread, cancels the previous computation, and builds the derived Home state on Dispatchers.Default.
- Added an AtomicLong-backed HomeFeedUpdateGeneration; only the latest generation can publish, preserving the newest cached data when rapid initial flow emissions arrive.
- Added cooperative cancellation checkpoints before expensive list/source/Rust stages and before publication.
- Preserved the asynchronously loaded airingToday field during state replacement.
- All broad Exception catches in HomeFeedScreenModel now rethrow CancellationException; cached airing load no longer uses runCatching that swallowed cancellation.
- Added HomeFeedUpdateGenerationTest for latest-wins behavior.

Static source proxy: 15/15:
- Four database-backed subscriptions use IO.
- CPU-heavy Home state construction runs on Default.
- Cache snapshots precede background work.
- Previous calculation is cancelled; generation check blocks stale publication.
- Source lookup and Rust matching/ranking run off Main.
- Cooperative cancellation checks are present.
- Airing state is preserved.
- Broad catches rethrow cancellation.
- Latest-wins test exists.
- CHANGELOG records the behavior.

No Gradle/Kotlin compile, JUnit, Compose first-frame, Perfetto, large-library stress, native Rust concurrency or device benchmark was run. Runtime timing remains item 292.
