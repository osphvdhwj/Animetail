# Thumbnail playback runtime request — static proxy

Rewrote the unavailable Gradle/concurrency/device runtime request as a source-level verification task.

Static source proxy: 8/8:
- every setCurrentVideo call creates a new identity token.
- selection token is captured before the readiness suspension.
- metadata and prefetched tile publication are identity-guarded.
- on-demand fetch checks identity before and after network fetch.
- bitmap publication checks both playback token and metadata object identity.
- guard serializes identity selection and publication under one lock.
- tile cache is bounded access-order LRU with synchronized operations.
- tests cover stale/ABA/clear, LRU eviction, concurrent access and late completion.

Reviewed PlayerViewModel selection-token creation/capture, metadata and tile fetch publication, cache integration, ThumbnailPlaybackGuard, ThumbnailTileCache, and both focused JUnit Jupiter test classes. Existing regression source covers A→B→A reselection tokens, stale/cleared identities, LRU eviction, six-thread mixed access, and late completion after cache clear.

No Gradle/JUnit execution, actual six-thread stress run, source network response, MPV seek, Compose UI or Android device test was executed. Runtime scheduling and rendering remain unverified; this artifact makes no runtime claim.
