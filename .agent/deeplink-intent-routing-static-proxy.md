# Deep-link intent routing static proxy

Audited commit: eae393e97030c23b843652a6b110e75058d04297

## Assertions

1. Generic ACTION_SEARCH is declared on exactly one activity.
2. Google SEARCH_ACTION is declared on exactly one activity.
3. text/plain ACTION_SEND has exactly one resolver in the deep-link activities.
4. DeepLinkAnimeActivity owns generic Android search, Google search, and text share.
5. DeepLinkMangaActivity retains only the Manga extension-search action among these filters.
6. DeepLinkAnimeActivity retains the Anime extension-search action.
7. android.app.searchable metadata is attached only to the generic resolver.
8. The Anime trampoline preserves an explicit type extra and normalizes missing/invalid values.
9. The Manga trampoline forwards its custom action as MANGA.
10. Both singleTask trampolines forward onNewIntent as well as onCreate.
11. The type resolver safely defaults unknown values to Anime.
12. DeepLinkScreenTypeTest covers null, blank, explicit Anime, explicit Manga, and unknown values.
13. MainActivity retains handlers for generic Android/Google actions and both extension custom actions.

Static proxy result: 13/13 assertions passed. The new unit test was added but not executed.

## Limitations

The GitHub connector has no local shell, Android package manager/resolver, Gradle/JUnit runner, or emulator. No manifest merge, compilation, chooser-resolution, or device behavior is claimed.
