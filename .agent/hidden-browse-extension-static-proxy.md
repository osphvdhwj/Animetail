# Hidden Browse extension destination static proxy

Audited commit: 00d60cb0c6193a1993427e6964c7c453cf0d41b0

## Assertions

1. SHORTCUT_EXTENSIONS maps to the Manga Browse extension event.
2. SHORTCUT_ANIMEEXTENSIONS maps to the Anime Browse extension event.
3. NotificationReceiver creates a Manga extension PendingIntent with SHORTCUT_EXTENSIONS.
4. NotificationReceiver creates an Anime extension PendingIntent with SHORTCUT_ANIMEEXTENSIONS.
5. ExtensionUpdateNotifier selects the Manga PendingIntent for Manga updates.
6. ExtensionUpdateNotifier selects the Anime PendingIntent for Anime updates.
7. HomeScreen only creates the standalone destination for extension events when Browse is absent from visibleTabs.
8. The standalone route carries the original isAnime discriminator.
9. The existing BrowseShowExtensionsEvent delivery remains unchanged when Browse is visible.
10. ExtensionListRoute is a serializable NavKey.
11. AppNavGraph registers ExtensionListRoute.
12. The graph forwards the route discriminator to ExtensionsListScreen.
13. The Anime standalone list reuses animeExtensionsTab and AnimeExtensionsViewModel.
14. The Manga standalone list reuses mangaExtensionsTab and MangaExtensionsViewModel.
15. Anime and Manga search callbacks remain connected to their existing ViewModels.
16. NavigationTabVisibilityTest covers both media types and confirms the visible-Browse path does not create a standalone route.
17. CHANGELOG.md records the user-visible navigation behavior.

The two static-proxy runs returned 10/10 and 6/6 assertions respectively (16/16 total). The regression test source was added but not executed.

## Limitations

No local checkout, shell, Gradle/JUnit runner, or Android emulator was available through the GitHub connector. No compilation, unit-test execution, notification tap, or device navigation is claimed.
