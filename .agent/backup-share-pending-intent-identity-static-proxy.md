# Backup-share PendingIntent URI identity static proxy

Reviewed:
- NotificationReceiver.kt
- NotificationsTest.kt

## Change

The backup-share PendingIntent now obtains Intent.data from `backupSharePendingIntentData(uri.toString()).toUri()`. The request code remains `uri.hashCode()`, preserving existing behavior. The helper returns the complete URI string unchanged, so distinct URIs remain distinct in Intent.filterEquals even when their request-code hashes collide.

## Regression test

The JVM test uses:
- `content://backup-provider/export/Aa`
- `content://backup-provider/export/BB`

These suffixes produce equal Java String hash codes with the same prefix, while the complete URI strings differ. The test asserts equal request-code hash inputs and distinct data identities.

## Static assertions

1. Intent.data uses the complete URI helper.
2. Request code remains URI-derived.
3. PendingIntent remains immutable and update-current.
4. Identity helper preserves the complete URI string.
5. Test uses a known equal-hash pair.
6. Test asserts distinct data identity despite equal hash codes.
7. Activity and broadcast backup share entry points use the same helper.
8. Actual content URI remains the share URI, not a synthetic replacement.
9. Existing media-specific notification URI identity tests remain present.

Static proxy result: 9/9 assertions passed.

## Limitations

JUnit was not run. The test verifies the exact data identity string and known hash collision but does not instantiate Android Intent or execute Intent.filterEquals. No Android runtime/emulator was available.
