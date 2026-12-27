# Release Kotlin compilation static proxy

The failed build log for run `52081030918` identified compile errors in the following areas. Current `master` was re-read after the correction commit `d03928bc3c01e0e4bdad4df8aa1e65806944a5a0` and follow-up `221ab9b8e0962deaea709ff3d5ad8d316cf931db`.

Static checks:
- `App.kt`: `scope.launch(Dispatchers.Default) { runStartupTasks(...) }` closes before the enclosing `finally`; no parser cascade remains at this boundary.
- `MangaScreen.kt`: one `context` and one `uiPreferences` declaration in `MangaScreenLargeImpl`; later related-anime preferences reuse them.
- `TrackerLibraryCoordinator.kt`: `bindThenMerge` declares `merge: suspend (T) -> Unit`, allowing its suspend persistence callback.
- `SyncYomiSyncService.kt`: imports `kotlinx.coroutines.CancellationException`.
- `SimklApi.kt`: calls the Json-context `.parseAs<SimklSyncResult>()` extension without passing a duplicate Json argument.
- `HomeFeedScreenModel.kt`: generation helper is a plain class rather than an invalid ViewModel map binding; nullable airing is normalized with `orEmpty()`; empty candidate hashes use `LongArray(0)`.
- `MainActivity.kt`: imports `dispatchExternalPlayerResult`; graph access tracing uses the already imported Android `Trace` API rather than unresolved `traceSection`.
- `PlayerActivity.kt`: imports `createNetworkStreamRequest`.

Verification status:
- Source declarations/imports and exact error sites rechecked after the correction commit.
- Follow-up run `52087386919` was cancelled during Gradle setup when a newer push superseded it.
- Current master code commit `b3ea1a59c441e475c266fd2c67a26a8ba5cf4a34` has push-triggered run `52087916062` pending at checkpoint time.
- No build-verified claim is made until a CI run concludes success.
