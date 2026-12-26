# Resume checkpoint

Active item: 39 — Verify backup worker cancellation behavior with WorkManager tests.
Files in flight: app/src/main/java/eu/kanade/tachiyomi/data/backup/create/BackupCreateJob.kt, app/src/main/java/eu/kanade/tachiyomi/data/backup/restore/BackupRestoreJob.kt, and backup worker tests; no source edits in flight.
Last passing check: item 38 static proxy passed after re-fetching the five changed lifecycle/helper files; asserted super lifecycle calls, source-server port reset, final-lease stop isolation, and LocalHttpServerService teardown finally block. Android lifecycle/socket tests unavailable through GitHub connector.
Exact next command: GET https://api.github.com/repos/osphvdhwj/Animetail/git/trees/master?recursive=1 — locate all backup worker and WorkManager test files, then inspect BackupCreateJob and BackupRestoreJob cancellation paths.
