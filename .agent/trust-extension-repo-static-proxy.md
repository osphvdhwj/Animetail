# Trust extension repository migration static proxy

Audited commit: 1f3ffeb84c9b1227ad05028129b86028e98111f5

## Assertions

1. Anime and Manga legacy lists are migrated independently.
2. Only failed Anime URLs remain in the Anime preference.
3. Only failed Manga URLs remain in the Manga preference.
4. A legacy preference is deleted only when its failed set is empty.
5. URL normalization is applied to the DB insert while the original URL is retained for retry.
6. CancellationException is rethrown before generic exception handling.
7. Anime extension_store uses index_url as a primary key and ON CONFLICT DO UPDATE.
8. Manga extension_store uses index_url as a primary key and ON CONFLICT DO UPDATE.
9. Tests cover partial failures, retained failed URLs, and idempotent retry after an upsert.
10. Tests cover independent Anime/Manga failures and cancellation propagation.

Static proxy result: 10/10 assertions passed. JUnit and SQLDelight runtime tests were added but not executed.

## Limitations

No local shell, Gradle/JUnit runner, or Android database runtime was available. SQLDelight schema and migration control flow were read statically; no live database transaction is claimed.
