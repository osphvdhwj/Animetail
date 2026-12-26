# Notification ID extra-presence static proxy

Audited commit: 60a39912efc411b02fff2320b908a64974afb47f

## Assertions

1. MainActivity checks hasExtra("notificationId") before dismissing an activity notification.
2. MainActivity no longer uses -1 as a missing-ID sentinel.
3. NotificationReceiver's ACTION_DISMISS_NOTIFICATION no-ops when its ID extra is absent.
4. ACTION_MARK_AS_READ uses explicit EXTRA_NOTIFICATION_ID presence.
5. ACTION_DOWNLOAD_CHAPTER uses explicit EXTRA_NOTIFICATION_ID presence.
6. ACTION_MARK_AS_VIEWED uses explicit EXTRA_NOTIFICATION_ID presence.
7. ACTION_DOWNLOAD_EPISODE uses explicit EXTRA_NOTIFICATION_ID presence.
8. The shared helper returns the stored Int unchanged when hasExtra is true and null when false.
9. NotificationsTest covers a negative hash-like ID (-42), -1 as a present ID, zero, and an absent extra.
10. CHANGELOG.md records the user-visible correction.

Static proxy result: 10/10 assertions passed. Notification grouping cancellation code was not modified.

## Limitations

The GitHub connector has no local shell, Gradle/JUnit runner, or Android emulator. Tests were added but not executed; no compilation or runtime behavior is claimed.
