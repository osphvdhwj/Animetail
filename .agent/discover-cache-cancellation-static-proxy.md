# Discover cache cancellation static proxy

- Added a single `rethrowCacheCancellation` helper that rethrows `CancellationException` and leaves ordinary exceptions recoverable.
- Applied the helper to every cache read/write/clear/size fallback in `DiscoverCacheStore`, including tracker and airing caches, deep media details, advanced filters, and tracker preloading.
- Replaced broad `Throwable` swallowing in tracker preload with ordinary `Exception` handling; cancellation is never converted into an empty cache or best-effort success.
- All filesystem operations remain inside their existing `Dispatchers.IO` context; the constructor remains filesystem-free.
- Added unit coverage for cancellation identity and ordinary exception fallback behavior.

Static assertions: 6/6.

Limitations: Gradle/JUnit execution and Android filesystem/runtime tests were not available in the source-editing session; the push-triggered CI run is the next compile/test verification.
