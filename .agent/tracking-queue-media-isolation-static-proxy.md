# Delayed tracking queue media isolation

## Item 264 — implementation audit

### Defects fixed
1. Anime and Manga delayed tracking previously used the same `tracking_queue` SharedPreferences file with raw numeric track-row IDs. Anime and Manga databases have independent ID spaces, so a collision allowed one media worker to read or delete the other media type's queued progress.
2. The old queue parser did not accept the pre-v93 `id:position` serialized form.
3. A worker could read position P, then a newer progress Q could be queued while the remote sync was running. Unconditional removal after P synced would erase Q.
4. Store max-read/write operations were not synchronized as one critical section.

### Changes
- Anime now writes to `tracking_queue_anime`; Manga writes to `tracking_queue_manga`.
- Added `DelayedTrackingQueueMigration`, serialized by an injected Mutex. It reads legacy `tracking_queue`, queries both tracking repositories, and migrates an ID only when it belongs to exactly one database. Ambiguous (both databases) and orphaned (neither database) entries remain in the legacy file.
- The legacy parser accepts numeric key/value rows and both key- and value-based `id:position` rows. It keeps the maximum duplicate progress and retains the original key so cleanup removes the exact migrated source row.
- Destination writes use synchronous `commit()` during migration. The legacy source key is removed only after destination commit succeeds, making interruption retryable.
- Both delayed workers run migration before reading their media-specific queue.
- Anime/Manga add and remove operations synchronize read-modify-write. Conditional remove takes the successfully synced/observed progress and removes only if no newer value has arrived.
- TrackEpisode/TrackChapter pass the synced position; workers pass the exact stale-row snapshot position when the linked track no longer exists.
- Added parser ownership/legacy-format tests and store tests for same numeric IDs, non-regressing import and conditional removal.

### Static source proxy
29/29 assertions passed:
- Dedicated preference names and sole legacy-file reader.
- Synchronized max writes and conditional removes for both media types.
- Durable migration imports and exact source-key deletion.
- Both repository ownership lookups and ambiguous/orphan preservation.
- Legacy pre-v93 parser formats and duplicate max behavior.
- Both worker migration callsites precede queue reads.
- Online sync and stale-row cleanup pass observed progress.
- Tests cover collisions, parser formats, owner resolution, imports and conditional deletion.
- CHANGELOG documents the change.

### Verification limitations
No Gradle/Kotlin/JUnit execution, real SharedPreferences process-restart test, WorkManager test, concurrent Android storage test, or offline/online provider sync test was run. The available GitHub connector does not provide a local Gradle runner. Runtime verification remains open in backlog items 263 and 268. Static source proxy only; no runtime claim.


## Item 265 — Anime online tracking failure retry parity

Re-audited TrackEpisode and TrackChapter failure paths. Manga queued the attempted progress and scheduled DelayedMangaTrackingUpdateJob when online refresh/update/insert failed. Anime wrapped the same online operations in runCatching but only logged the failure, losing progress when connectivity/provider errors occurred after the initial online check.

Added shared `withDelayedTrackingRetry`: ordinary exceptions enqueue the exact attempted progress, optionally schedule the media worker, then rethrow for existing logging/aggregation. CancellationException is rethrown without queueing or scheduling. Both Anime and Manga now use the same helper. Worker replays pass `setupJobOnFailure = false`, so a failed worker attempt preserves queue data without enqueueing duplicate work; WorkManager owns retry.

Added DelayedTrackingFailurePolicyTest for ordinary failure, worker retry mode, cancellation, and success.

Static source proxy: 15/15 assertions passed:
- Ordinary failures enqueue and rethrow.
- Cancellation is propagated before ordinary exception handling.
- Retry scheduling obeys setupJobOnFailure.
- Anime online refresh/update/insert uses the shared helper and queues exact progress.
- Manga uses the same helper.
- Worker mode avoids duplicate scheduling.
- Tests cover failure, cancellation, worker retry and success.
- CHANGELOG documents the behavior.

No Gradle/JUnit/provider API/WorkManager/device tests were run. Static source verification only; runtime remains in items 263 and 268.
