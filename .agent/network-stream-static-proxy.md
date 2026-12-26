# Network Stream static proxy

## Inspected source
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/NetworkStreamScreen.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/NetworkConnections.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/network/NetworkStreamRequest.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/PlayerControls.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/components/SeekBar.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/components/ControlsButton.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/settings/PlayerPreferences.kt`

## Verified assertions
1. NetworkStreamScreen has one composable and one Scaffold.
2. Exactly one URL input and one Play action remain.
3. The local-file picker remains exactly once.
4. The saved local network connection browser remains exactly once.
5. Summary and reset actions remain.
6. Subtitle, Referer, User-Agent, and custom headers remain in the stream request.
7. URL and header validation run before playback launch.
8. Connections use EncryptedSharedPreferences with AES-GCM fallback storage.
9. Saved passwords are encrypted when saved and decrypted for browsing/playback.
10. SMB, FTP, and WebDAV listing/playback dispatch remains.
11. WebDAV XML parsing disables DOCTYPE and external entity processing.
12. PlayerControls observes persisted seekbar style.
13. PlayerControls observes persisted hide-button-background setting and provides it to child controls.
14. SeekBar renders Standard, Wavy, and Thick variants.
15. Player preferences persist Wavy as the default and hide-button-background as false.

Static proxy result: 15/15 assertions passed.

## Finding and correction
NetworkStreamScreen previously contained two nested Scaffold layouts and duplicate stream URL/subtitle/header/play forms. The first layout contained the local-file picker; the second contained summary/reset and LocalNetworkConnectionsSection. The screen was consolidated into one Scaffold and one form, retaining all unique actions and fields. CHANGELOG.md records the fix.

## Limitations
No Gradle compilation, Compose UI test, Android instrumentation, or device playback was run. Static source assertions do not establish compilation or runtime correctness.
