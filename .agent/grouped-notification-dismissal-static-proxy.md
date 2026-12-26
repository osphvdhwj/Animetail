# Grouped notification dismissal static proxy

Audited commit: 79200332d95ef30d002f5ea2ea8eda8750d2e13a

## Assertions

1. Active notifications are read once for a consistent dismissal decision.
2. Group summaries are identified by Notification.FLAG_GROUP_SUMMARY.
3. The target child is matched against the summary's group key when a summary is present.
4. A child ID found only in a different group does not authorize cancellation of the supplied summary.
5. The active count is calculated from notifications sharing the resolved group key.
6. A group with summary plus one child dismisses both IDs.
7. A summary-only group after system auto-cancel still dismisses the orphan summary.
8. A group with summary plus multiple children dismisses only the selected child.
9. Missing or empty group metadata dismisses only the child.
10. Null or zero group IDs dismiss only the child.
11. A child/summary ID collision is deduplicated.
12. All Anime update actions use the Anime summary ID resolver.
13. All Manga update actions use the Manga summary ID resolver.
14. The shared resolver maps Anime to ID_NEW_EPISODES and Manga to ID_NEW_CHAPTERS.
15. NotificationsTest covers one child, multiple children, summary-only, missing/empty group, null/zero group ID, same-ID collision, and media-specific mapping.
16. CHANGELOG.md records the user-visible grouping correction.
17. The Anime download action no longer passes the Manga summary ID.

Static proxy result: 17/17 assertions passed. Regression tests were added but not executed.

## Limitations

The GitHub connector has no local shell, Gradle/JUnit runner, or Android emulator. No compilation, notification manager runtime test, or device behavior is claimed.
