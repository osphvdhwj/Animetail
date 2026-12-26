# Resume checkpoint

Active item: 43 — Verify end-to-end MP4 byte-range relay behavior against a real or deterministic HTTP range server.
Files in flight: app/src/main/java/eu/kanade/tachiyomi/data/download/anime/DownloadStreamRelay.kt, ParallelRangeStream.kt, and app/src/test/java/eu/kanade/tachiyomi/data/download/anime/DownloadStreamRelayTest.kt; no source edits in flight.
Last passing check: item 42 static proxy passed: ParallelRangeStream.close atomically cancels active and queued Futures; nextChunk maps cancellation to IOException; DownloadReadAheadTest blocks a worker, closes the stream, asserts worker interruption, reader termination, and IOException. Gradle tests unavailable through GitHub connector.
Exact next command: GET https://api.github.com/repos/osphvdhwj/Animetail/git/trees/master?recursive=1 — confirm relay and test paths, then inspect MP4 range status/Content-Range handling and deterministic HTTP test coverage.
