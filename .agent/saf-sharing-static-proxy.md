# SAF sharing static proxy

Audited tree: 4f3276ad930ada26ae6988a07ecc755dacd65e55

Static verification: 23/23 assertions passed (15 source assertions + 8 test-source assertions).

## Source assertions (15/15)

1. Resolver MIME lookup wraps each ContentResolver.getType call in runCatching.
2. Null, blank, empty and heterogeneous provider MIME values fall back to */*.
3. ClipData is constructed directly with the already-resolved MIME type and first URI.
4. ClipData.newUri is no longer used, avoiding a second provider MIME query that could throw after fallback.
5. Single-file shares use ACTION_SEND and EXTRA_STREAM.
6. Multi-file shares use ACTION_SEND_MULTIPLE and an ArrayList containing every URI.
7. ClipData includes the first and all additional selected URIs.
8. The share intent carries FLAG_GRANT_READ_URI_PERMISSION.
9. Chooser title remains overridable for localized callers.
10. MediaStore selection sharing uses LocalMediaBrowserSharing.createChooserIntent and passes its localized share title.
11. MediaStore share failures show user-visible feedback.
12. SAF tree-browser sharing uses the same helper.
13. The old inline MediaStore ACTION_SEND/ACTION_SEND_MULTIPLE implementation is removed.
14. SAF folder entries are excluded before sharing.
15. Android FileProvider declares grantUriPermissions=true.

## Test-source assertions (8/8)

1. All eight LocalMediaBrowserSharing tests import org.junit.jupiter.api.Test.
2. None retains org.junit.Test or org.junit.Assert imports.
3. Tests using assertions import org.junit.jupiter.api.Assertions.
4. Unique content URI acceptance remains covered.
5. Empty, duplicate, file-scheme and mixed-scheme inputs remain rejected.
6. Identical concrete MIME types preserve their specific type.
7. Heterogeneous, null, blank and empty MIME values use wildcard.
8. A mocked ContentResolver.getType exception is covered and must resolve to */*.

The app unit-test bundle supplies JUnit Jupiter/JUnit Platform and MockK; the eight focused tests now match that configuration.

## Finding and correction

Android's ClipData.newUri(ContentResolver, label, uri) queries the content provider for MIME information. Reusing it after a guarded resolver.getType lookup could trigger a second unguarded provider call. The helper now constructs ClipData from the MIME type already resolved under runCatching, so an exception cannot undo wildcard fallback. The MediaStore selection share action also uses the same helper as SAF browsing, preserving ClipData and URI read grants consistently.

## Limitations

Gradle/JUnit, Android Sharesheet target resolution, content-provider exception behavior on-device, and recipient URI access were not executed. These are source checks only. Runtime verification is backlog item 257.
