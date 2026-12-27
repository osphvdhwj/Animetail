# Local Video resume lifecycle static proxy

## Inspected
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/LocalVideoResumePolicy.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/LocalVideoRecentHistoryPolicy.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/LocalVideoScreen.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerViewModel.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerActivity.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/settings/PlayerPreferences.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalVideoResumePlaybackPolicyTest.kt`
- `CHANGELOG.md`

## Changes
- Local resume restore now runs when a network-stream request is prepared only if the preference is enabled, the active URL is a local `content://` or `file://` URI, and a positive saved position exists. The saved seconds are safely converted to milliseconds and passed through `Event.SetVideo` to the existing player start-position path. Remote HTTP/SMB/FTP/WebDAV streams are not restored from local-video history.
- Playback progress writes are gated by the active local URI, the resume preference, and the current playback ID having actually started. Writes occur on meaningful progress deltas (five seconds), playback restart, forced pause/lifecycle save, and before a playlist item is replaced.
- Position values are clamped against the active video's duration. Zero/invalid positions and positions within one second of a known duration remove the saved resume entry; positive progress is upserted through the existing 100-entry bounded policy.
- The resume key uses the same `Uri.encode(uri.toString())` representation read by LocalVideoScreen's list/grid progress indicators.
- Added `LocalVideoResumePlaybackPolicyTest` for restore gating, local/enabled/started write gating, first-URI and forced writes, five-second throttling, backward seeks, and completion cleanup.
- Resolved the PlayerViewModel visibility mismatch: internal mutation is now `isNetworkStreamSessionInternal`; PlayerActivity consumes a read-only `isNetworkStreamSession` accessor.
- CHANGELOG.md records the new local resume behavior.

## Static verification
17/17 focused assertions passed:
- Read-only network-session accessor and private internal mutation.
- Local-only URI classification and preference-gated restore.
- Consistent encoded URI keys between player and LocalVideoScreen.
- Seconds-to-milliseconds conversion and Event.SetVideo position propagation.
- Playback-start/identity guard, five-second progress throttle, backward-seek handling, and active-duration clamping.
- Forced save on pause and playlist transition before request replacement.
- Bounded upsert, zero/completion removal, and policy test coverage.
- Changelog and preference wiring.

## Limitations
No Gradle compilation, JUnit execution, MPV integration, Compose UI test, or device playback was run. Static source assertions do not establish compilation or runtime correctness. Runtime verification is tracked separately in backlog item 212.


## Current session re-audit (2026-12-27)

23/23 additional source assertions passed for URI classification, restore gates, malformed/negative saved positions, started-playback guards, forced saves, five-second and backward-seek behavior, finite/duration clamping, completion removal, bounded upsert, playlist switching, PlayerActivity pause lifecycle, and policy test coverage. The checks also confirmed that only local content/file URIs receive a resume seek position and remote streams are excluded.

The 15 local video resume policy/progress tests were migrated from JUnit4 imports to JUnit Jupiter because the app unit-test bundle declares JUnit Jupiter plus the JUnit platform launcher, not JUnit4. Post-commit import assertions passed 15/15; details: .agent/local-video-resume-junit-import-static-proxy.md.

Gradle/JUnit/MPV/Compose/device execution remains unavailable. Runtime verification remains tracked separately in backlog item 249.
