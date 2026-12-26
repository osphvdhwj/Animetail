# Standalone extension navigation static proxy

Audited commit: 3ecaa9c7f5024a732425b58ddb76715b0cc3460d

## Assertions

1. Hidden Browse event maps Anime and Manga to distinct ExtensionListRoute values.
2. Standalone navigation pops the global stack to root before pushing the route.
3. Anime extension shortcut pops to root before emitting its TabEvent.
4. Manga extension shortcut pops to root before emitting its TabEvent.
5. AppNavGraph registers ExtensionListRoute to ExtensionsListScreen.
6. ExtensionsListScreen selects AnimeExtensionsViewModel and MangaExtensionsViewModel separately.
7. Anime search state and search callback bind to the Anime ViewModel.
8. Manga search state and search callback bind to the Manga ViewModel.
9. NavigatorDisplay back action pops the current route.
10. Existing tests cover hidden Anime/Manga routes and visible Browse's existing result-event path.
11. New test verifies root-pop occurs before push for both media types.
12. When all tabs are hidden, Browse event routing still falls back to a valid More tab.

Static proxy result: 12/12 assertions passed. The new MockK/JUnit test was added but not executed.

## Limitations

No local Gradle/JUnit runner or Android Compose test runtime was available. Route registration and state bindings were inspected statically; no on-device back gesture or screen rendering is claimed.
