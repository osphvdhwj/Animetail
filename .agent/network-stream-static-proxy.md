# Network Stream and local SAF picker static proxy

Audited tree: 272d19e1c2362551ed9fe368bee0f48fc3df8204

Static source assertions: 20/20 passed.

1. NetworkStreamScreen contains exactly one Scaffold.
2. Local file picker uses ActivityResultContracts.OpenDocument.
3. Picker accepts video, audio and generic binary document MIME types.
4. Selected URI is handed to PlayerActivity.newFileIntent.
5. NetworkStreamScreen's picker path contains no runtime request for READ_MEDIA, READ_EXTERNAL_STORAGE, all-files access, or broad playback permissions.
6. Network URL and subtitle URL validation gate the Play action.
7. Subtitle URL and label fields remain wired into NetworkStreamRequest.
8. Referer and User-Agent inputs remain wired into request headers.
9. Custom headers remain supported.
10. Reset clears URL, title, subtitle URL/label, Referer, User-Agent and raw custom headers.
11. LocalNetworkConnectionsSection is mounted exactly once.
12. Saved connection browser retains SMB, FTP and WebDAV protocol dispatch.
13. Saved browser exposes add/edit/delete and directory navigation.
14. Saved browser playback builds a protocol-specific URI.
15. PlayerActivity.newFileIntent creates a playlist and NetworkStreamRequest.
16. The selected content URI is passed as the stream URL.
17. PlayerActivity receives the network-stream payload and hands it to PlayerViewModel.prepareNetworkStream.
18. PlayerPermissionHelper recognizes a granted content URI read permission without requiring broad storage permission.
19. NetworkStreamRequest preserves subtitle tracks and request headers when creating a Video.
20. NetworkStreamScreen does not call runtime permission request APIs before opening the picker.

The Android manifest still declares broad media/storage permissions for other local-library features; this audit only establishes that the SAF picker path itself does not request them.

## Limitations

No Gradle compilation, Compose UI test, Android instrumentation, SMB/FTP/WebDAV server integration, or device playback was run. Source assertions do not establish MPV/content-provider runtime compatibility. Runtime verification is backlog item 248.
