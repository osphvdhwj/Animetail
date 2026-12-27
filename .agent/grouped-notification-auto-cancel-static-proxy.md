# Grouped notification auto-cancel race static proxy

## Inspected source
- `app/src/main/java/eu/kanade/tachiyomi/data/notification/NotificationReceiver.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/notification/Notifications.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/library/anime/AnimeLibraryUpdateNotifier.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/library/manga/MangaLibraryUpdateNotifier.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/notification/NotificationsTest.kt`
- Recursive repository Git tree (complete; `truncated=false`) to locate all notification-related Kotlin files.

## Verified behavior
1. Anime new-episode summary/child posting uses `GROUP_NEW_EPISODES` and brackets summary post plus asynchronous child creation/post with `LibraryUpdateNotificationLock.beginPost/finishPost`.
2. Manga new-chapter summary/child posting does the same with `GROUP_NEW_CHAPTERS`.
3. Grouped child mark-as-read/viewed/download PendingIntents carry the matching summary notification ID.
4. Grouped dismissal obtains the shared lock before reading `activeNotifications`, resolving the target, and cancelling.
5. After cancelling the target child, dismissal obtains a fresh `activeNotifications` snapshot before deciding whether to cancel the summary.
6. Summary cancellation is skipped while an app-owned post for that group is pending.
7. Summary removal requires one unique matching summary and no remaining active child in the same group.
8. Existing tests cover an already auto-cancelled child with another child remaining, removal after the last child was auto-cancelled, a new child present in the fresh snapshot, matching-group identity, and summary ID collisions.
9. Existing tests also cover mutual exclusion between grouped posts and dismissals, plus the pending-post reference count.
10. The only inspected producers of the new-episodes/new-chapters group keys are the Anime and Manga library update notifiers; other notification code does not post to those groups.

Static proxy: 11/11 assertions passed. Re-fetched the receiver, lock, Anime/Manga notifiers, and NotificationsTest; verified the current implementation against all 11 assertions.

## Race characterization
Android's automatic cancellation of a child after a user taps it is platform-owned and cannot be performed under the app's JVM monitor. The implementation handles the observable race by resolving from a current snapshot, cancelling only the matching child identity, then taking a second snapshot before summary removal. App-owned summary/child posts share the same lock and pending-post count, so a concurrent app post cannot slip between the final snapshot and summary cancellation. If Android auto-cancels a child between snapshots, the second snapshot reflects the remaining active children; if another child remains, the summary is retained.

No actionable app-controlled bypass or source defect was established in the inspected notification group producers. This item is a characterization, not a claim that Android's system-server notification lifecycle is atomically synchronized with app code.

## Limitations
JUnit and Android device/instrumentation tests were not run. The source-level tests were inspected and static assertions passed. The exact scheduling of system-server auto-cancel versus notification listener delivery can only be fully characterized with Android instrumentation/device testing.


## Current session re-audit (2026-12-27)

11/11 source/test assertions passed. Rechecked the receiver's lock-protected active-notification snapshots and fresh post-cancel snapshot, exact tag/id/group matching, pending-post counter rollback/decrement, Anime and Manga begin/finish brackets, and JUnit Jupiter coverage for remaining/final children, pending posts and lock contention. No source change was required.

Android system auto-cancel timing and NotificationManager activeNotifications behavior remain unverified without device instrumentation; runtime item 266.
