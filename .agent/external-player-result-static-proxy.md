# External player result lifecycle

## Item 293
MainActivity's ActivityResult callback used `runBlocking` on the main thread to restore Anime/Episode state through database-backed suspend interactors before applying playback progress. This could freeze the UI while the database was opened/read after returning from an external player.

The callback now launches in lifecycleScope and uses `dispatchExternalPlayerResult` to preserve the required order: restore the Anime/Episode identity first, then apply the external player's result. Saved IDs are restored only when both keys are present. If only one key exists, the result is discarded rather than applied to a stale singleton episode. If both IDs are present but the episode no longer exists, the result is also skipped. When no saved IDs exist, the existing same-Activity singleton path is retained.

Added ExternalPlayerResultPolicyTest for restore ordering, partial state rejection, absent-state behavior and failed restore.

Static source proxy: 8/8:
- ActivityResult callback uses lifecycleScope and contains no runBlocking.
- One ExternalIntents instance is reused across restore and result application.
- Both saved-state keys are required before restore.
- Partial state is explicitly rejected.
- Restore completes before onActivityResult.
- Failed restore prevents stale result application.
- Tests cover all four branches.
- CHANGELOG records nonblocking restore.

No Gradle/JUnit, Android Activity recreation, external-player round-trip, process-death or playback progress persistence test was run. Static source verification only.
