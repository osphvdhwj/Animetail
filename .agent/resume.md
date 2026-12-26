# Resume checkpoint

Active item: 40 — Verify automatic backup rotation preserves all existing valid backups when new backup creation or validation fails.
Files in flight: app/src/main/java/eu/kanade/tachiyomi/data/backup/create/BackupCreator.kt and backup creator tests; no source edits in flight.
Last passing check: item 39 static proxy passed after re-fetching BackupCreateJob, BackupRestoreJob, and GoogleDriveSyncService; verified CancellationException rethrows through Google Drive upload/sync/delete and progress cleanup in worker finally blocks. Runtime WorkManager tests unavailable through GitHub connector.
Exact next command: GET https://api.github.com/repos/osphvdhwj/Animetail/git/trees/master?recursive=1 — locate BackupCreator tests and inspect automatic backup file creation, validation, rotation, and failure cleanup paths.
