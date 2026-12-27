# Home feed large-library static proxy

Checks against current `HomeFeedScreenModel`:
- Before the fix, each Manga history relation called `libraryMangaList.find { it.id == relation.mangaId }`, producing O(history × library) lookup work.
- Feed update now builds `mangaMap = indexFirstByKey(libraryMangaList) { it.id }` once, then resolves each history row with `mangaMap[relation.mangaId]`, reducing this path to O(library + history).
- `indexFirstByKey` preserves the old `find` first-match behavior when duplicate keys occur.
- Regression test covers first-match behavior and lookups for multiple IDs.
- Anime history already uses a one-time `associateBy` index.
- Remote/library cross-reference uses batched native canonical hashes and a hash map; candidate deduplication uses a pre-sized HashSet/ArrayList; top genre counts are accumulated in one pass.
- Anime/Manga cover cache directory properties are lazy; image fetchers use Coil disk cache. No evidence from inspected paths justified arbitrary batch caps or changing cache policy.

Static assertions: index created once, history lookup uses the index, old linear find removed, first-wins semantics preserved, regression test present, changelog entry present (6/6).

Limitations: no Gradle/JUnit execution, large-library benchmark, Perfetto, or device memory profile was available.
