# Network Stream static proxy

## Inspected source
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/NetworkStreamScreen.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/NetworkConnections.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/network/NetworkStreamRequest.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerActivity.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerPermissionHelper.kt`

## Verified assertions
1. NetworkStreamScreen has one composable and one Scaffold.
2. Exactly one URL input, one title field, subtitle URL/language fields, Referer, User-Agent, custom-header field, and one Play action remain.
3. The local-file picker uses Android OpenDocument and passes the selected content URI to PlayerActivity.newFileIntent.
4. The SAF picker launches directly without requesting broad media/storage permissions; OpenDocument already grants access to the selected content URI.
5. The saved local network connection browser is mounted exactly once.
6. Reset clears URL, title, subtitle URL/label, Referer, User-Agent, and custom headers.
7. Reset and LocalNetworkConnectionsSection now stack vertically; the saved connection browser receives the full screen width on phones.
8. Subtitle, Referer, User-Agent, and custom headers are retained in NetworkStreamRequest.
9. URL/subtitle validity and OkHttp header validation run before playback launch.
10. Saved connection storage uses EncryptedSharedPreferences AES-256-GCM and the AndroidKeyStore AES-GCM fallback; failed fallback persistence is surfaced.
11. Saved connections expose add, edit, delete, browse, directory navigation, and file playback actions.
12. SMB, FTP, and WebDAV protocol dispatch remains present for listing and playback.
13. Remote file playback decrypts the saved password and builds a protocol-specific playback URI.
14. WebDAV XML parsing disables DOCTYPE and external entity processing.
15. PlayerActivity.newFileIntent serializes the selected content URI and playlist into the player stream request.

Static proxy result: 18/18 assertions passed.

## Findings and corrections
- NetworkStreamScreen previously contained two nested Scaffold layouts and duplicate stream URL/subtitle/header/play forms. The screen was consolidated into one Scaffold and one form, retaining all unique actions and fields.
- The local OpenDocument picker unnecessarily requested broad media/storage permissions, then launched the picker even when permission was denied. Removed the redundant permission request; SAF URI grants provide the required access.
- Reset and the saved connection browser previously shared a horizontal Row, constraining the browser beside the button on narrow screens. Changed the parent to a full-width Column with the reset action above the browser.
- CHANGELOG.md records the consolidation, SAF permission correction, and phone layout improvement.

## Limitations
No Gradle compilation, Compose UI test, Android instrumentation, SMB/FTP/WebDAV server integration, or device playback was run. Static source assertions do not establish compilation or runtime correctness. Runtime verification remains tracked separately in backlog item 209.
