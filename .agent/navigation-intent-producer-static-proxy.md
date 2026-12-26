# Navigation intent and TabEvent producer static proxy

Inspected:
- `app/src/main/shortcuts.xml`
- `app/src/main/AndroidManifest.xml`
- `core/common/src/main/java/eu/kanade/tachiyomi/core/Constants.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/main/MainActivity.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/home/HomeScreen.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/home/NavigationTabVisibilityTest.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/notification/NotificationReceiver.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/notification/NotificationHandler.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/notification/Notifications.kt`
- `app/src/main/java/eu/kanade/tachiyomi/extension/ExtensionUpdateNotifier.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/airing/AiringNotificationJob.kt`
- Anime/Manga Glance widget components and receivers
- `app/src/main/java/eu/kanade/tachiyomi/ui/deeplink/anime/DeepLinkAnimeActivity.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/deeplink/manga/DeepLinkMangaActivity.kt`

Producer inventory:
- Static launcher shortcuts: Manga Library, Anime Library, Updates, History, Browse; all target MainActivity and map to the corresponding Constants shortcut action.
- MainActivity.handleIntentAction converts all supported shortcut actions into TabEvent values; Anime/Manga entry actions carry IDs; Downloads carries the queue destination; Anime storage routes directly to StorageRoute.
- NotificationReceiver group/entry intents target MainActivity with Manga/Anime IDs. Individual chapter/episode intents open ReaderActivity/PlayerActivity directly.
- NotificationHandler creates Downloads, Anime Downloads, and Anime Storage intents.
- ExtensionUpdateNotifier creates extension-update notifications whose content intents open the Anime or Manga extensions tab through SHORTCUT_ANIMEEXTENSIONS / SHORTCUT_EXTENSIONS.
- AiringNotificationJob opens the Anime entry with its ID.
- Anime/Manga Glance update widgets open the corresponding Anime/Manga entry with its ID; locked widgets open MainActivity without a tab action.
- Anime/Manga deep-link activities forward an explicit search type to MainActivity. MainActivity routes global search and extension-store/backup deep links directly, outside TabEvent visibility fallback.

Fixes:
- Static shortcut XML reused `show_recently_updated` for History. Changed History ID to `show_recently_read`; all five IDs are now unique.
- Manga DeepLinkActivity incorrectly declared the Anime-only `ANIMESEARCH` action. Removed that filter; AnimeDeepLinkActivity remains the sole handler for that custom action.
- Extracted `tabEventPayloadRoute` and kept its independent AnimeRoute, MangaRoute, and DownloadQueueRoute pushes after the top-level route fallback. Added tests proving hidden Anime/Manga tabs and a hidden More tab do not discard those payload destinations.

Static proxy: 14/14 assertions passed for shortcut uniqueness/action mapping, manifest action ownership, MainActivity shortcut mapping, notification/widget/deep-link producers, and payload preservation.

Known remaining gap:
- Browse extension notifications produce `TabEvent.Browse(toExtensions = true)`. HomeScreen dispatches `BrowseShowExtensionsEvent` only when Browse is visible; if the user hides Browse, the notification resolves to a visible fallback and the requested extension page is not opened. There is no standalone Anime/Manga extensions route in AppRoutes; this needs a route-safe design rather than sending an event to an unmounted tab. Tracked in backlog item 119.

Limitations:
- GitHub code search is incomplete and no local repository shell was available for a repository-wide grep of every TabEvent reference. The producer inventory is based on direct inspection of the shortcut XML, MainActivity intent handler, notification producers/handlers, airing notification job, widget click paths, deep-link activities, and HomeScreen result consumer.
- Android launcher, PendingIntent, and external deep-link behavior were not executed on a device. Static source checks only; no build or runtime pass is claimed.
