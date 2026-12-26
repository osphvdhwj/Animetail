# Resume checkpoint

Active item: - [ ] 122. Audit deep-link intent-filter resolution for ACTION_SEARCH, ACTION_SEND, Google SEARCH_ACTION, and custom SEARCH/ANIMESEARCH actions. Files: app/src/main/AndroidManifest.xml, app/src/main/java/eu/kanade/tachiyomi/ui/deeplink/anime/DeepLinkAnimeActivity.kt, app/src/main/java/eu/kanade/tachiyomi/ui/deeplink/manga/DeepLinkMangaActivity.kt, app/src/main/java/eu/kanade/tachiyomi/ui/main/MainActivity.kt, app/src/main/res/xml/searchable.xml. Verify: each action reaches exactly the intended Anime or Manga screen without chooser ambiguity, wrong media routing, or duplicate filters; preserve extension custom actions and explicit type extras.

Files in flight:
- app/src/main/AndroidManifest.xml
- app/src/main/java/eu/kanade/tachiyomi/ui/deeplink/anime/DeepLinkAnimeActivity.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/deeplink/manga/DeepLinkMangaActivity.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/main/MainActivity.kt
- app/src/main/res/xml/searchable.xml

Last passing checks:
- Item 121 grouped notification dismissal static proxy: 17/17 assertions passed; evidence in .agent/grouped-notification-dismissal-static-proxy.md.
- Item 120 notification ID extra-presence static proxy: 10/10 assertions passed; evidence in .agent/notification-id-extra-static-proxy.md.
- Item 118/119 hidden Browse extension destination static proxy: 16/16 assertions passed; evidence in .agent/hidden-browse-extension-static-proxy.md.
- Item 117 migration failure policy proxy: 21/21 assertions passed; Gradle/JUnit execution unavailable.
- No APK build was triggered; no build verification is claimed.

Exact next command:
- Read backlog item 122; map every manifest intent-filter action/data tuple to its Activity, inspect both DeepLink activities' onCreate/onNewIntent behavior, MainActivity.handleIntentAction, searchable.xml, and extension SEARCH/ANIMESEARCH producers; build an action-to-screen matrix before changing code.
