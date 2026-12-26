# Tracker Rebuild — Research & Product Architecture

Status: research baseline for the complete Tracker destination rebuild.
Scope: Nav bar → Tracker only. Shared contracts may be changed when required; unrelated Animetail destinations must not be redesigned.

## Product decision

Replace the current Tracker destination as a product experience, not as a cosmetic refresh. Tracker becomes a self-contained tracking hub inside Animetail. It owns its own navigation, onboarding, service connections, library, discovery, provider workspaces, synchronization, insights, and settings.

The global Animetail bottom navigation remains the entry point. Inside Tracker, use a dedicated navigation shell and back stack. Do not mix the old general-purpose Discover feed into the new Tracker home.

## Repository audit (master at c4307318d897bae8a97f3d635041f79b96aff874)

### Current implementation

- `TrackingTab.kt` is approximately 92 KB / 1,888 lines. It mixes the Tracker destination with the former discovery experience: anime/manga browse feeds, search, airing, swipe deck, experimental shorts, profile, and the local tracker workspace.
- `TrackingScreenModel.kt` is approximately 55 KB / 1,269 lines. It combines the Tracker library operations with discovery search, AniList profile, activity feed, airing schedule, advanced filters, and cached discovery state.
- `TrackerWorkspace.kt` is approximately 69 KB / 1,342 lines. It contains Overview, Library, Services and Sync centre UI plus a small horizontal page selector.
- `ProviderMiniApps.kt` is approximately 43 KB / 681 lines. It declares provider-specific names, accent colors and tab labels, but sends providers through the same `ProviderMiniApp` renderer and shared `MiniHome`, `MiniLibrary`, `MiniRatings`, `MiniActivity`, `MiniSync` and `MiniAccount` implementations. This creates the appearance of separate apps without genuinely separate provider functionality.
- Provider workspaces are opened from Services, but the shell is not a complete application navigation system. The current workspace page enum only declares Overview, Library, Discover, Services and Sync. Statistics and Tracker settings are not first-class destinations; account management jumps out to the general Tracking settings screen.
- The current Tracker tab still includes non-tracker discovery surfaces. The Shorts route currently passes an empty item list and a no-op playback callback; this should not be carried into the replacement Tracker product.
- The shared local store is useful and should be preserved. It stores unified local entries and provider-specific state separately, pending changes, sync history, conflicts and provider cursors in an AtomicFile-backed JSON snapshot.
- The backend coordinator currently implements full account-library imports for MyAnimeList, Kitsu, Shikimori, Bangumi, Simkl, MangaBaka and Hikka. AniList does not yet have a full account-library listing API in its adapter; it supports existing linked-entry updates. Trakt imports watched shows, watched movies and watchlist items, but not collection. Treat these as the implemented boundaries and keep capability badges aligned with adapter code and tests.
- Trakt's coordinator limitation explicitly says watched history and watchlists are imported but collection import is not included. Do not label Trakt collection as imported until implemented.
- The local model has one normalized local status/score/progress plus independent provider states. Provider status and score scales must remain provider-native at the edges; normalization is for cross-provider aggregation only.

### Existing useful contracts to preserve

- `LocalTrackingStore`, `LocalTrackerSnapshot`, `LocalTrackerEntry`, `ProviderTrackingState`, `PendingTrackerChange`, `TrackerSyncHistoryItem`, and `TrackerSyncConflict`.
- `TrackerLibraryCoordinator` as the current sync/import boundary, subject to a provider-by-provider correctness audit.
- `TrackerProviderCapabilities` as a capability declaration, not a substitute for verifying real adapter behavior.
- `TrackingScreenModel` local-first actions: load/import, add/update/remove local entries, per-provider sync enablement, pending sync, retry, and conflict resolution.
- Existing `TrackerManager` adapters and OAuth/API-key flows. UI must not own tokens or instantiate duplicate API clients.
- Existing Animetail navigation, DI, preferences, design system, image loading, persistence and localization conventions.

## External product research

Research references are used as product and interaction patterns, not as source code or permission to claim unsupported API features.

### Karasu — AniList-focused desktop and Android tracker

Useful patterns:
- Overview centered on active lists and near-term activity, including catch-up prompts.
- Dedicated anime and manga lists with filter presets, bulk edit, undo and offline queue.
- Seasonal discovery, airing calendar, franchise/relation graph and recommendations.
- Statistics, social activity, notifications and a yearly review.
- Playback/chapter detection presented with a clear match confirmation and explicit progress action.
- Android bottom navigation and phone-specific interaction patterns.

Reference: https://github.com/Suzora/Karasu
Reference: https://f-droid.org/packages/dev.kyu.karasu/

### AniSync — native Android AniList client

Useful patterns:
- Native Material 3 and responsive Android navigation.
- Privacy-conscious local credential storage and clear account state.
- Fast list editing, list filters/sorting, advanced score handling, tags and undo/redo.
- Discover, profile, forum, feed and notification surfaces as cohesive product areas.
- Data-usage controls and explicit refresh behavior.
- Rich media/person/studio detail navigation and thoughtful empty/error states.

Reference: https://github.com/Marco-9456/AniSync
Reference: https://f-droid.org/en/packages/com.anisync.android/

### Mihon / Aniyomi tracker integrations

Useful patterns:
- Provider connection management separated from per-title tracking links.
- Entry-level progress/status/score updates.
- Offline progress that syncs when connectivity returns.
- Provider capability differences and enhanced self-hosted server integrations.
- Clear explanation of one-way versus two-way synchronization.

Reference: https://mihon.app/docs/guides/tracking

## Provider research and product boundaries

Every provider workspace should be designed around that provider's own data model and actual adapter/API support. The table below is the intended product research map; exact available actions must be confirmed in Animetail's adapter and authentication code before wiring.

| Provider | Provider-native workspace focus | Product features to investigate / expose when supported |
|---|---|---|
| AniList | Full anime + manga client | Home, anime, manga, custom lists, seasonal charts, airing, recommendations, relations/franchises, staff/characters/studios, activity, notifications, profile, forum, statistics, list privacy and scoring |
| MyAnimeList | Anime + manga catalogue and list manager | Anime/manga lists, statuses, scores, tags/comments, rankings, seasonal catalogue, recommendations, profile/statistics and supported community surfaces |
| Kitsu | Anime + manga library and discovery | Library, categories, status/rating, anime/manga discovery, reviews and supported social/activity features |
| Shikimori | Anime/manga collection client | My collection, anime, manga, user rates, calendar, clubs/social/profile and supported catalogue filters |
| Bangumi | Subject/episode collection client | Subject collection, episode progress, anime/manga subjects, ratings, dates, character/person/subject relations and supported timeline surfaces |
| Simkl | Cross-media watch tracker | Anime, TV and movies, watchlist statuses, precise watch history, calendar, ratings, recommendations, lists and scrobble-oriented workflows |
| Trakt | Movies/TV/anime watch tracker | Watchlist, history, collection, custom lists, ratings, calendar, progress/on-deck and scrobble/check-in workflows; distinguish collection from watch history |
| TMDB | Metadata and account-backed lists where supported | Movie/TV discovery, watchlists/favorites/lists and metadata. Do not present it as an episode-progress tracker unless the current adapter supports that |
| MangaBaka | Manga/light-novel tracker | Manga and light-novel library, user lists, progress, ratings, notes, list membership and incremental change feed |
| MangaUpdates | Manga-focused tracker | Manga list, reading status, categories, series details and supported user-list operations |
| Hikka | Anime/manga tracker | Expose only capabilities confirmed by its adapter; keep provider-native statuses and metadata |
| Komga | Self-hosted comic/manga server | Server libraries, series, books, read progress, page progress, read lists and server account/settings |
| Kavita | Self-hosted manga/comics/novel server | Libraries, series, reading progress, collections, reading lists and server settings |
| Suwayomi | Self-hosted manga source/server | Sources, library, categories, chapter progress, update state and server connection settings |
| Jellyfin | Self-hosted media server | Libraries, continue watching, played state, watch history, favorites, playback/session state and server connection settings |

### API evidence reviewed

- AniList documents a typed GraphQL API; use query-specific data selection and mutations rather than broad duplicated REST wrappers: https://docs.anilist.co/guide/graphql/
- MyAnimeList API v2 exposes anime/manga search and details, authenticated user lists and list status fields; request only documented fields: https://myanimelist.net/apiconfig/references/api/v2
- Kitsu's public API documentation is maintained as an OpenAPI specification: https://github.com/hummingbird-me/api-docs
- Shikimori documents user-rate endpoints for reading and writing anime/manga list entries: https://shikimori.io/api/graphql/doc
- Bangumi API documents user collections and per-subject episode collection endpoints: https://bangumi.github.io/api/
- Simkl's API supports user watchlists/history and its documentation provides separate anime/TV/movie calendars; incremental sync should use activity cursors rather than repeatedly fetching all items: https://github.com/SIMKL/API
- Trakt distinguishes watch history, watchlist, collection, custom lists, scrobbling and check-ins. Its API guidance also distinguishes user activity from metadata freshness: https://developer.trakt.tv/docs/getting-started and https://trakt.docs.apiary.io/reference/sync
- MangaBaka provides a public JSON API plus authenticated personal-library endpoints and an incremental library change feed. Automated access must use its API rather than scraping the website: https://mangabaka.org/developers and https://mangabaka.org/developers/guides/sync-a-library
- Komga documents server libraries and read-progress integration; server reading progress is not equivalent to a third-party anime tracker list: https://komga.org/docs/guides/koreader/

## New Tracker information architecture

The top-level Tracker shell should have these first-class destinations:

1. **Overview** — personal dashboard, continue tracking, recent activity, next-up/airing, quick actions, provider connection health and pending sync summary.
2. **Library** — unified cross-provider collection with Anime / Manga / Movies / TV / Novels filters, status, tags, provider, score, progress, format, year and sort controls. Support grid/list layouts, multi-select, bulk edit, custom lists/collections and local-only entries.
3. **Discover** — provider-aware catalogue discovery, trending/popular/seasonal/recommendations, search, filters and title details. Discovery must route to the selected provider's catalogue and clearly label source.
4. **Services** — service directory, account state, provider-specific connection/login, import capability, sync capability, last sync, limitations, account actions and per-service settings.
5. **Sync Center** — pending queue, progress, errors, retry/backoff, conflicts, per-provider sync history, import status and sync diagnostics.
6. **Statistics** — local aggregate stats plus provider-native statistics when available; anime/manga/movie/TV splits, status distribution, score distribution, activity over time, completion, time spent where reliable, provider comparison and export/share.
7. **Settings** — Tracker-specific behavior, default provider, default list/status, auto-import/refresh, auto-sync, provider write targets, conflict policy, privacy, data usage, cache, import/export/backup, notifications, display and accessibility.

A provider workspace opens as a nested mini-application with its own identity and internal navigation. It should not be a single generic template with only different labels. Common primitives (search field, list row, cover tile, status selector, progress editor, score editor, filter sheet, loading/empty/error state) can be shared; each provider owns its page map, sections, capabilities, field semantics, and actions.

## Provider workspace design contracts

- **AniList:** Home, Anime, Manga, Seasonal, Airing, Discover, Activity, Notifications, Profile, Statistics. Only show forum/social actions if authenticated API scopes and current adapter support them.
- **MAL:** Home, Anime, Manga, Seasonal, Rankings, Recommendations, Profile, Statistics. Expose comments/tags and supported list filters without pretending MAL has AniList-style custom list features.
- **Kitsu:** Home, Anime, Manga, Library, Categories, Ratings, Reviews, Profile. Social/review surfaces only when implemented by the adapter.
- **Shikimori:** Home, Anime, Manga, My collection, Calendar, Profile, Statistics. Use native user-rate statuses and list operations.
- **Bangumi:** Home, Subjects, Anime, Manga, Episodes, My collection, Profile. Treat episode collection as a first-class capability.
- **Simkl:** Home, Anime, TV, Movies, Watchlist, History, Calendar, Ratings, Lists, Statistics.
- **Trakt:** Home, Movies, Shows, Anime, Watchlist, History, Collection, Lists, Calendar, Progress, Account. Collection and history must be separate data sets.
- **MangaBaka:** Home, Manga, Light Novels, Library, Lists, Ratings, Notes, Account. Prefer incremental library changes and batch metadata hydration.
- **MangaUpdates:** Home, Manga, Reading list, Categories, Account; do not invent unsupported stats/social pages.
- **TMDB:** Home, Movies, TV, Watchlist, Favorites, Lists, Profile; only use TMDB account actions that the current auth adapter can perform.
- **Komga / Kavita / Suwayomi / Jellyfin:** server-specific home, library, continue-reading/watching, history/progress, collections/categories, server status and connection settings. Do not force consumer tracker list semantics onto self-hosted servers.

## Architecture target

Use a Tracker-owned package boundary under the existing app feature structure, split by responsibility rather than growing one screen file:

- `ui/tracker/shell`: top-level navigation, route state, adaptive scaffold and deep links.
- `ui/tracker/overview`, `library`, `discover`, `services`, `sync`, `statistics`, `settings`: independent page UI and state holders.
- `ui/tracker/provider/<provider>/`: provider-owned navigation, screens, components and screen model. Share only stable UI primitives.
- `data/tracker/domain`: provider capability contract, provider-neutral use cases and normalized media identity.
- `data/tracker/provider/<provider>/`: adapters/mappers/importers for provider-specific features where existing tracker adapters do not already own them.
- Existing `TrackerManager` remains the authentication/client registry. Do not duplicate credentials or API clients.
- Existing local store remains the offline source of truth during UI migration. Migrate persistence only when a separately tested schema migration is designed.
- Use stable provider IDs and account identity in state keys. A future multi-account model must not silently overwrite current single-account credentials or records.
- Every provider action declares direction (read, write, import, export), media types, required auth scopes, supported fields, and whether it can be queued offline.
- Provider-native score scales and statuses are stored without lossy coercion; local normalized values are derived.
- Sync writes are explicit: users choose provider targets, and unsupported fields are not silently discarded.
- Composables render state and dispatch intents only. Network and persistence operations stay in ScreenModels/use cases.
- Keep accessibility, font scaling, dynamic/system colors, dark theme, reduced motion, and performance fallbacks.

## Required backend correctness audit before feature claims

1. Verify each `TrackerProviderCapabilities` flag against the real adapter and importer, including pagination, account scopes, status mapping, scores, dates, private flags and deletions.
2. Reconcile `TRACKER_BACKEND.md`, `SYNC_ROADMAP.md` and code. Current documentation conflicts with coordinator declarations.
3. Audit Trakt watched history, watchlist, collection and custom lists separately.
4. Verify Simkl activity cursor behavior and full-history semantics.
5. Verify Bangumi per-episode progress and MangaBaka incremental change-feed handling.
6. Verify all provider write paths for provider-only imported entries, not only entries linked to Animetail's local anime/manga database.
7. Add tests for each provider's status/score conversion, pagination, identity matching, partial failures, offline queuing and conflict behavior.
8. Ensure provider import failure is visible per service and does not masquerade as successful full import.
9. Ensure a provider workspace never shows controls that have no real backend action.

## Implementation sequence

### Phase 1 — Replace the Tracker shell
- Remove the mixed Discover feed from the Tracker destination.
- Add the seven-destination Tracker navigation and nested provider workspace routing.
- Keep the global Animetail bottom navigation unchanged.
- Preserve current local store and existing tracking actions.

### Phase 2 — Core product surfaces
- Build Overview, Library, Discover, Services, Sync Center, Statistics and Tracker Settings.
- Add entry details and a single editor that shows local values separately from each provider's values.
- Add bulk operations with undo/confirmation and provider-target selection.

### Phase 3 — Provider mini-apps
- Implement provider workspaces one by one from the provider contracts above.
- Start with AniList, MAL, Kitsu, Shikimori and Bangumi; then Simkl and Trakt; then MangaBaka/MangaUpdates/Hikka; then self-hosted services and TMDB.
- Use actual provider APIs and adapter capabilities; no fake placeholder tabs.

### Phase 4 — Data/sync completion
- Close importer and writer gaps.
- Add per-provider sync diagnostics, import/export and backup/restore.
- Add tests for offline, reconnect, duplicate matching, conflicts and process restart.

### Phase 5 — Polish and verification
- Add Compose previews and UI tests for empty, connected, disconnected, offline, partial-import, conflict and large-library states.
- Verify accessibility, adaptive layouts, navigation/back behavior and persisted page state.
- Run targeted unit/compile checks. Do not build an APK unless explicitly requested.

## Non-goals and guardrails

- Do not modify unrelated Animetail pages or global navigation design.
- Do not replace the local-first store just to make the UI rewrite easier.
- Do not claim unsupported provider capabilities.
- Do not scrape provider websites when an official API is available; follow each provider's API and rate-limit rules.
- Do not use one generic provider UI as a substitute for provider-specific product behavior.
- Do not add decorative blur, expensive visual effects, or a new design system; use Animetail's shared Material 3 design system.
- Do not remove existing persisted data or OAuth credentials.
