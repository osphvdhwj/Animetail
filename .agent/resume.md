# Resume checkpoint

Active item: 60 — Verify TorrentServerService lifecycle against the native TorrServer runtime on Android.
Files in flight: TorrentServerService.kt, TorrentServerApi.kt, native TorrServer integration; no source edits in flight.
Last passing check: item 59 static proxy passed: MangaDownloader initializes the shared Throttler from the preference and observes live changes in app scope; all network page sources share it; tests cover configured/zero limits, aggregate concurrent throughput, and mid-transfer updates. Gradle timing tests unavailable through GitHub connector.
Exact next command: GET https://api.github.com/repos/osphvdhwj/Animetail/git/trees/master?recursive=1 — locate TorrentServerService and native server API, then re-check duplicate start, stop/cancel, invalid port, notification, and API port cleanup.
