# Local video recent-history static proxy

## SAF-only recent visibility and permission follow-up (item 250)
The recent-history preference records content/file URIs, including SAF-picked files. The LocalVideoScreen reader reconstructed those entries, but the RECENT page then mapped them through the MediaStore-only `videoByUri` map. SAF-only entries disappeared. A second empty-library branch also replaced RECENT with the MediaStore empty state, and the MediaStore permission gate blocked RECENT/PLAYLISTS even though they are backed by persisted app preferences/SAF grants.

Added `LocalVideoRecentHistoryPolicy.mergeRecentEntries` so recent records resolve to fresh MediaStore metadata when indexed and fall back to the stored URI/title/timestamp when not indexed. The RECENT page now uses all resolved entries, preserves last-played timestamps/titles when merging metadata, and remains visible when MediaStore is empty. The empty-state policy no longer hides saved playlists. The permission gate exempts RECENT, PLAYLISTS, FILES and the RECENT folder while continuing to require media permission for MediaStore library/folder browsing.

Added `LocalVideoRecentHistoryPolicyMergeTest` coverage for indexed-vs-SAF fallback, order, empty MediaStore behavior, playlist visibility, and permission-independent stored pages.

Static source proxy: 16/16 assertions passed:
- Recent entries missing from MediaStore remain in the result.
- Stored order and recent timestamp/title are preserved.
- RECENT and PLAYLISTS are not hidden by an empty MediaStore result.
- RECENT, PLAYLISTS, FILES and the RECENT folder do not require MediaStore library permission.
- OpenDocument retains persistable read permission; PlayerActivity records local recent entries.
- Recent/playlist preferences remain persistent strings.

No Gradle/JUnit, Android permission, SAF provider, device, or process-recreation test was executed. This is source-level verification only.
