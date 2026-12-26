# Sorting migration atomicity static proxy

Audited commit: e51579c7bf4332803439d9627831a2229abc6d3c

## Assertions

1. The migration reads the SharedPreferences all-map and avoids type-unsafe getInt/getBoolean calls.
2. Manga key is library_sorting_mode, matching LibraryPreferences.
3. Anime key is animelib_sorting_mode, matching LibraryPreferences.
4. Manga serialized value contains both sort type and direction.
5. Anime serialized value contains both sort type and direction.
6. Legacy library_sorting_ascending is removed in the same transaction.
7. Both new values are written through one SharedPreferences.Editor.
8. Exactly one synchronous commit returns success/failure.
9. The old two-edit remove-then-apply flow is gone.
10. Manga legacy integer values map to current serializer enum names.
11. Anime legacy integer values map to current serializer enum names.
12. Previously written one-field aliases LAST_CHECKED, UNREAD/UNSEEN, and DATE_FETCHED normalize to current names.
13. Already serialized values preserve their stored direction on repeat execution.
14. Missing and unknown values fall back to ALPHABETICAL with a safe direction.
15. Tests cover all known Manga integer mappings with both directions.
16. Tests cover all known Anime integer mappings with both directions.
17. Tests cover broken one-field values and repeated invocation.
18. Tests cover already-serialized idempotence and defaults.
19. Tests cover one atomic transaction and commit failure reporting.

Static proxy result: 19/19 assertions passed. The new JUnit tests were added but not executed.

## Newly identified follow-up

The original version-64 migration had already shipped malformed one-field strings (and stored direction separately), while current serializers require `TYPE,DIRECTION`. Existing installations that recorded version 64 will not rerun this migration. Item 135 tracks a new versioned repair migration for those installations.
