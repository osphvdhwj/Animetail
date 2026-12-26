Active backlog item: 35 — verify SyncDataJob cancellation propagation and cleanup.
Files in flight: SyncDataJob.kt, WorkManager worker tests, LibraryJobProgress state tests (no source edits in flight).
Last passing check: static proxy assertions passed for TorrentServerService start-job ownership, duplicate-start protection, cancelAndJoin stop sequencing, cancellation cleanup after native start, already-running server adoption, API port reset, and onDestroy cleanup at HEAD f4a3291c74920d1645c6f830affab40e7351db94.
Exact next command: fetch .agent/backlog.md and inspect SyncDataJob.kt, its callers, LibraryJobProgress, WorkManager test dependencies, and any existing SyncDataJob/worker tests; confirm the CancellationException path and finally cleanup.
