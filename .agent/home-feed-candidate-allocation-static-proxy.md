# Home feed candidate allocation static proxy

- The previous candidate-pool expression chained multiple `List.plus` operations, creating intermediate lists before ranking.
- `buildHomeCandidatePool` now allocates one ArrayList sized to the total input count and appends the same source lists in the same order for LIBRARY_ONLY, TRACKERS_ONLY, and BOTH.
- No source is truncated; the full candidate pool remains available for canonical-hash deduplication, affinity ranking, recommendation display, and reshuffling.
- A regression test covers all three HeroSource modes, exact ordering, and preservation of every entry.
- Existing cancellation checkpoints before ranking and before state publication remain unchanged.

Static assertions: 5/5.

Limitations: no Gradle/JUnit run, large-library benchmark, heap profile, or device test was available. This reduces transient concatenation allocations but does not impose an artificial memory cap on the recommendation pool.
