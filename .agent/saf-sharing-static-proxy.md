# SAF sharing static proxy

## Inspected source
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/LocalMediaBrowserSharing.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/LocalVideoScreen.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalMediaBrowserSharingResolveMimeTypeTest.kt`

## Verified assertions
1. Missing/blank provider MIME values force wildcard `*/*`.
2. Heterogeneous concrete MIME values force wildcard `*/*`.
3. Matching concrete types are trimmed/deduplicated and preserve their specific MIME.
4. Sharing validates non-empty content-provider URIs and rejects duplicate sources.
5. Single selections use ACTION_SEND/EXTRA_STREAM; multiple selections use ACTION_SEND_MULTIPLE with every URI.
6. ClipData contains the first and every additional shared URI; the share intent grants temporary read permission.
7. SAF browser share selection excludes directories, uses the content resolver, and catches chooser-launch failures for user feedback.
8. Unit test source covers identical, heterogeneous, missing, blank, and empty MIME lists.

Static proxy result: 7/7 focused assertions passed.

## Finding and correction
resolveMimeType previously removed null/blank MIME values before checking whether one concrete type remained. A mixed selection such as [video/mp4, null] therefore incorrectly narrowed the Sharesheet to video/mp4. It now returns */* whenever the list is empty or any provider MIME is null/blank, and only returns a specific type when every source resolves to the same concrete MIME. Added LocalMediaBrowserSharingResolveMimeTypeTest with five cases.

## Limitations
The JUnit test source was added but not executed because no Gradle runner is available through the GitHub connector. ClipData/Intent URI grant behavior and target-app access require Android device verification; backlog item 217 tracks that runtime work.
