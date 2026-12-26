# Airing notification permission retry static proxy

Reviewed:
- AiringNotificationJob.kt
- AiringNotificationJobTest.kt
- NotificationExtensions.kt
- CHANGELOG.md

## Behavior

- Posting requires POST_NOTIFICATIONS permission, app-level notifications enabled, and (on Android O+) an existing Airing channel whose importance is not IMPORTANCE_NONE.
- If permission is revoked between preflight and notify and NotificationManagerCompat throws SecurityException, notifyAiring returns false.
- doWork adds an episode key to stillInWindow only when it was already notified or notifyAiring reports a successful post.
- A denied/disabled new episode is therefore not persisted as notified; the next hourly run can retry while the episode remains within the 12-hour window.
- Already-notified keys remain in the set while still in the window, preventing duplicate posts.

## Static assertions

1. POST_NOTIFICATIONS permission is checked.
2. App-level notifications enabled state is checked.
3. Android O+ channel importance is checked; missing/disabled channel blocks posting.
4. Pure posting gate requires permission, app notifications, and channel enabled.
5. SecurityException between preflight and notify returns false.
6. Denied/disabled post does not add the key to stillInWindow.
7. Only already-notified or successfully posted keys are persisted.
8. Permission-denial then grant regression test models a later successful post.
9. App notifications disabled regression test exists.
10. Airing channel disabled regression test exists.
11. Already-notified keys remain remembered without duplicate posting.
12. NotificationExtensions uses the AndroidX manager notify API.
13. Hourly worker and 12-hour window remain unchanged.

Static proxy result: 13/13 assertions passed.

## Limitations

JUnit/Gradle tests were added but not executed. No Android runtime or emulator was available to simulate permission revocation between the preflight check and NotificationManager.notify. Source handling catches SecurityException and leaves the key eligible for a later run.
