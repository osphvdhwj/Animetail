# Legacy Airing notification cleanup static proxy

Audited commit: d92c67575050e39ed9495b7b382914ddbcf2ac60

## Legacy identity recovered from prior source

The previous AiringNotificationJob revision posted untagged notifications using:
`-5000 + (anime.id % 900)`
This produces IDs from -5000 through -4101. It used Notifications.CHANNEL_AIRING (`airing_channel`). Current notifications use a non-null `airing:<full Anime ID>` tag and the same fixed numeric ID.

## Assertions

1. Cleanup runs before the airing-enabled early return.
2. Active-notification enumeration is guarded for API 23.
3. Cleanup requires a null tag.
4. Cleanup requires the dedicated Airing channel.
5. Cleanup requires the exact legacy ID range -5000 until -4100.
6. Cancellation uses the exact observed tag and ID.
7. New notifications use a non-null full-ID tag.
8. The cleanup range matches the old modulo formula.
9. Tests include both old-range boundaries.
10. Tests exclude new tagged alerts and unrelated channels.
11. Tests exclude IDs immediately outside the old range.
12. Airing channel ID is distinct from the common channel.
13. NotificationReceiver does not post on the Airing channel.
14. Cleanup predicate explicitly excludes all tagged current Airing notifications.

Static proxy result: 14/14 assertions passed. New JUnit tests were added but not executed.

## Limitations

No Android runtime or emulator was available to inspect activeNotifications or execute cancel(tag, id). Source inspection found AiringNotificationJob as the Airing-channel producer in the audited notification paths; repository-wide code search indexing was unavailable. On Android versions without notification channels, channelId cannot discriminate the old alerts, so cleanup safely skips those notifications rather than risk canceling unrelated entries.
