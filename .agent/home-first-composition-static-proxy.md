# Home first-composition static proxy

Audited the first Home composition path: `HomeScreen` -> `HomeTab` -> `HomeFeedScreenModel`, plus cast status observation and Discover cache construction.

Checks:
- `HomeTab` resolves the feed ViewModel through `metroViewModel`; its constructor starts subscriptions, remote trend fetches, and airing-cache load.
- Home feed database/history observers and remote trend requests are dispatched on `Dispatchers.IO`; expensive recommendation/classification work is dispatched to Default in the feed update pipeline.
- Home's `CastManager` is created from `produceState` only after `withFrameNanos`; Google Play Services `CastContext` lookup in `rememberGoogleCastConnected` also waits until after a frame.
- Cast manager reconnect/discovery work starts from `LaunchedEffect`, not during initial composition.
- `DiscoverCacheStore` used to create its cache directory in a property initializer, which could execute while the Home ViewModel dependency graph was created on Main. The initializer is now a pure `File` allocation; directory creation is performed by `writeCacheFile`, called only by cache save methods already wrapped in `withContext(Dispatchers.IO)`.
- Static assertions on current master: constructor has no `apply { mkdirs() }`; write helper checks/creates the directory; all four cache write sites route through the helper; no direct write remains outside the helper (4/4).

Limitations:
- No Android runtime, emulator, StrictMode trace, or Perfetto startup trace was available. This is a source-level proxy, not runtime launch verification.
