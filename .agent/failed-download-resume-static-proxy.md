# Failed download resume eligibility — static proxy

Audited tree: beb2fad7a58ae72de3bcd737298296dbc841a2d0

Static source assertions: 11/11 passed after fetching the committed files from master.

1. Anime queue menu treats either serialized Failure details or restored `AnimeDownload.State.ERROR` as failed before offering Resume.
2. Manga queue menu treats `MangaDownload.State.ERROR` as failed before offering Resume.
3. AnimeDownloader.resumeDownload rejects an ERROR row even when the restored row has no serialized Failure object.
4. MangaDownloader.resumeDownload rejects an ERROR row even when its persisted isPaused flag is true.
5. Shared canResumeQueuedDownload policy requires a paused, non-failed item.
6. DownloadPausePolicyTest explicitly names the non-failed resume requirement.
7. DownloadPausePolicyTest asserts a failed paused row is not resumable.
8. CHANGELOG.md records that failed Anime/Manga rows cannot be resumed as if paused.
9. .agent/backlog.md records item 244 for this gap before verification.
10. Current change paths do not include CI/GitHub Actions workflows.
11. No APK build was triggered.

## Limitations

This is static source verification only. Gradle/JUnit, transfer cancellation, service lifecycle, and device/app-restart tests were not run because this GitHub-only session has no local command runner. See backlog item 243 for the broader runtime test gap.
