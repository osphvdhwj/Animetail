# PendingIntent identity and notification ID static proxy

Audited commit: 78c7fbbd74b9ae38aac993e285af8f6fb69a54fd

## Assertions

1. Reader PendingIntent data includes full Manga and Chapter IDs.
2. Player PendingIntent data includes full Anime and Episode IDs.
3. Grouped Manga and Anime content intents use distinct data identities.
4. Generic Manga and Anime entry intents use distinct data identities.
5. Manga mark-read and download broadcasts use distinct per-entry data.
6. Anime mark-viewed and download broadcasts use distinct per-entry data.
7. Share-image PendingIntent identity includes the URI as data and a URI-derived request code.
8. Sync cancellation PendingIntent uses notification ID as request code.
9. Restore cancellation PendingIntent uses notification ID as request code.
10. Backup share chooser identity includes URI data and URI-derived request code.
11. NotificationHandler image, URL, and APK intents already include URI data.
12. Airing PendingIntent data is distinct from the Anime library-entry content intent.
13. Airing notifications use a full-ID tag rather than a modulo-900 numeric notification ID.
14. Glance Anime widget clicks include the full Anime ID as an Intent category.
15. Glance Manga widget clicks include the full Manga ID as an Intent category.
16. The shared identity helper preserves the complete Long ID and optional child ID.
17. NotificationsTest demonstrates two distinct Long IDs with the same hash code still produce different Intent data.
18. AiringNotificationJobTest verifies two IDs that shared the previous modulo slot now have distinct tags.
19. All notification content/action PendingIntent extras have an identity dimension (data, category, or request code).
20. Existing PendingIntents remain explicit and immutable.
21. The Airing tag helper returns a stable full-ID tag.

Static proxy result: 21/21 assertions passed. Tests were added but not executed.

## Platform basis

Android documents that PendingIntent matching uses operation type, request code, and Intent identity; Intent.filterEquals compares action/data/type/identifier/component/categories and does not compare extras. Distinct data URIs and request codes prevent FLAG_UPDATE_CURRENT from replacing another entry's extras.

References:
- https://developer.android.com/reference/android/app/PendingIntent
- https://developer.android.com/reference/android/content/Intent#filterEquals(android.content.Intent)

## Limitations

The GitHub connector has no local shell, Gradle/JUnit runner, or Android emulator. No compilation, actual PendingIntent token comparison, notification manager behavior, or device tap behavior is claimed.
