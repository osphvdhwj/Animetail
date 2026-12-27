# Resume checkpoint

Active item: - [ ] 195. Run HoldFor2xSpeedPolicyTest and verify the hold-to-2× control on Android: short tap, long-press, release, pointer cancellation, accessibility custom action, expanded/compact HUD preference, and speed-lock/unlock during and after a hold.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/HoldFor2xButton.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/BottomLeftPlayerControls.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/PlayerControls.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/components/SpeedControlSlider.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/components/PlayerUpdates.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/GestureHandler.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerViewModel.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerEnums.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/player/settings/PlayerPreferences.kt
- app/src/test/java/eu/kanade/tachiyomi/ui/player/controls/HoldFor2xSpeedPolicyTest.kt
- .agent/hold-for-2x-static-proxy.md

Last passing checks:
- Item 192: MigrationUtils helper/callsites and HorizontalSwipeGestureMigration statically audited; collision, identity mapping, malformed string-set handling and preservation of unrelated volume/brightness preferences covered by source tests. Static proxy 21/21; evidence .agent/preference-migration-static-proxy.md. No BRIGHTNESS→VOLUME migration exists among 53 migration files; item 222 tracks provenance clarification. JUnit not run.
- Item 193: delayed Anime/Manga tracking queue parser, stores, WorkManager consumers, migration and TrackEpisode/TrackChapter call paths audited. Migration and store writes now reject negative/non-finite positions; malformed neighbors remain isolated. Static proxy 25/25; evidence .agent/tracking-queue-malformed-value-static-proxy.md. JUnit/WorkManager runtime not run.
- Item 194: grouped Anime/Manga notification post/dismiss paths and summary cleanup logic re-audited. Static proxy 11/11; evidence .agent/grouped-notification-auto-cancel-static-proxy.md. JUnit/Android system-server timing not run.
- Item 221: thumbnail playback ABA race fixed with a unique token per setCurrentVideo selection; seek fetches, metadata preloads, cache writes, and UI bitmap publication all use the captured token. Static proxy 29/29; evidence .agent/thumbnail-playback-aba-static-proxy.md. JUnit/device tests not run.
- Items 173, 175, 178, 180, 181, 184, 185, 187, 189, 191, 206, 210, 211, 213 remain as previously checkpointed.
- Latest audit .agent/audit-fc983b89402f73e9f73b8cccfffed5621b0ee40d.md is stale after delayed-tracking queue code commit; re-audit before any DONE stop.
- No Gradle/JUnit/Compose/device checks or APK builds were run. GitHub connector has no local command runner.

Exact next command:
- Fetch HoldFor2xButton, BottomLeftPlayerControls, PlayerControls, SpeedControlSlider, PlayerUpdates, GestureHandler, PlayerViewModel, PlayerPreferences, HoldFor2xSpeedPolicyTest, and the static proxy. Trace pointer/accessibility press lifecycle, disposal/cancellation restoration, speed lock interaction with gesture input, and expanded/compact preference persistence. Run source assertions; keep JUnit/Compose/device playback verification as a separate runtime item.
