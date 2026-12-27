# Resume checkpoint

Active item: - [ ] 191. Add/execute Compose or screenshot regression coverage for showEpisodeTimestamps and showChapterTimestamps enabled/disabled states.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/ui/library/AnimeLibraryScreen.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/library/MangaLibraryScreen.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/library/components/LibraryItem.kt (locate exact path)
- timestamp visibility preferences and UI tests
- .agent/timestamp-visibility-static-proxy.md
- .agent/backlog.md

Last passing checks:
- Item 173: Tracker Home/catalogue regression coverage; static proxy 12/12.
- Item 175: in-memory SQLite-backed Anime/Manga History source-ID pagination tests; static proxy 11/11.
- Item 178: NetworkStreamScreen/NetworkConnections source audit and phone fixes; static proxy 18/18.
- Item 180: local-video resume restore/save wired into player lifecycle; static proxy 17/17.
- Item 181: Anime4K retained as a documented internal-only foundation; static proxy 8/8.
- Item 184: ThumbnailPlaybackGuard serializes storyboard identity with metadata/tile/bitmap publication; static proxy 10/10.
- Item 185: synchronized access-order ThumbnailTileCache and concurrency/LRU test sources; static proxy 10/10.
- Item 187: SAF Sharesheet source audit; static proxy 7/7.
- Item 189: decoder quick-cycle source wiring, MPV property write and observer refresh; static proxy 9/9.
- Item 210: Network Stream SAF picker permission prompt removed and saved connection browser stacked full-width; static proxy 18/18.
- Item 211: read-only PlayerViewModel session-state accessor fixed PlayerActivity visibility mismatch; static proxy 17/17.
- Item 213: Anime4K manager refreshes bundled assets on first initialization; manager test source added; static proxy 8/8.
- Item 206: History cleanup changelog corrected to include expired deleted-row purge; static proxy 6/6.
- Latest audit .agent/audit-15e576b5259c6ab85b30f483a16b0bb8865821bd.md is stale after subsequent code commits. Re-audit before any DONE stop.
- No Gradle/JUnit/Compose/device checks or APK builds were run. GitHub connector has no local command runner.

Exact next command:
- Fetch the Anime/Manga library row components and timestamp preference definitions/consumers; inspect how timestamps are conditionally rendered and ensure scanlator/progress metadata remains independent; determine whether the existing static proxy is sufficient or a pure visibility policy/test can cover both media types without Compose runtime.
