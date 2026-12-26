# Resume checkpoint

Active item: 47 — Verify TorrentServerService lifecycle behavior on Android.
Files in flight: app/src/main/java/eu/kanade/tachiyomi/data/torrent/service/TorrentServerService.kt, TorrentServerApi.kt, torrent service/native server tests; no source edits in flight.
Last passing check: item 46 static proxy passed: DownloadPreferences default 0, settings dialog non-negative KiB/s and Off label, MangaDownloader converts KiB/s to bytes/sec and applies the shared Okio Throttler to network response streams before saveTo; cache path bypasses network. Runtime throughput tests unavailable through GitHub connector.
Exact next command: GET https://api.github.com/repos/osphvdhwj/Animetail/git/trees/master?recursive=1 — locate TorrentServerService, TorrentServerApi, native server integration, and service tests; inspect startup/stop synchronization and ownership.
