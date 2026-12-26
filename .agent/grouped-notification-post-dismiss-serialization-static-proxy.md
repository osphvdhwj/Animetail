# Grouped notification post/dismiss serialization static proxy

Reviewed:
- Notifications.kt
- NotificationReceiver.kt
- AnimeLibraryUpdateNotifier.kt
- MangaLibraryUpdateNotifier.kt
- NotificationsTest.kt
- CHANGELOG.md

## Coordination behavior

- `LibraryUpdateNotificationLock` protects all app-owned Anime/Manga library-group summary posts, child-list posts, and action-driven child/summary dismissal.
- A pending-post counter is incremented before the summary is posted synchronously.
- Child notifications are built outside the lock so image loading does not hold the critical section.
- Child notifications are posted under the lock; the pending counter is decremented in a finally block.
- The receiver holds the same lock across active-notification snapshots and cancellations. If a new post for the target group is pending, it cancels the requested child but does not remove the group summary.
- Overlapping posts for one group are reference-counted, so completion of one batch cannot clear another batch's pending marker.
- Child-rendering failures still leave the summary posted, and the original exception is rethrown after the pending marker is released. Coroutine cancellation is rethrown and the marker is released in finally.

## Static assertions

1. Coordinator serializes operations on one monitor.
2. beginPost increments the pending count before posting the summary.
3. finishPost always decrements pending count when child posting throws.
4. Pending posts are counted for overlapping batches.
5. Anime summary posts synchronously inside beginPost.
6. Anime children post inside finishPost.
7. Manga summary posts synchronously inside beginPost.
8. Manga children post inside finishPost.
9. Child rendering occurs outside the lock.
10. Summary remains posted if child rendering fails.
11. Coroutine cancellation propagates while finally releases the pending marker.
12. Receiver serializes its snapshot/cancel operation with posts.
13. Receiver skips summary cancellation while a matching group post is pending.
14. Receiver takes a fresh snapshot after child cancellation.
15. Summary cancellation still requires matching summary identity and no remaining child.
16. Anime and Manga use independent group keys.
17. Pending-marker regression test covers overlapping posts.
18. Critical-section regression test uses two threads and latches.
19. Critical-section test releases its blocked operation in finally.
20. Changelog documents grouped post/dismiss serialization.

Static proxy result: 20/20 assertions passed.

## Limitations

JUnit/Gradle tests were added but not executed. No local checkout, Android runtime, or emulator was available. Android's automatic cancellation when a user taps a notification does not acquire this app-owned lock, and Android exposes no atomic compare-and-cancel operation for the final activeNotifications snapshot. That residual system-side race is tracked in backlog item 162; no fully race-free guarantee is claimed.
