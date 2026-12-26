# Sorting preference repair migration static proxy

Audited commit: 33e10156e9efc5396b02c3306e9aa3a49f88a168

## Assertions

1. New RepairSortingModeMigration is registered at version 147, after the previous maximum version 146.
2. Manga legacy aliases map to Manga serializer names.
3. Anime values incorrectly written with Manga aliases map to Anime serializer names.
4. RenameEnumMigration now maps old Manga aliases to Manga-specific values.
5. RenameEnumMigration now maps old Anime aliases to Anime-specific values.
6. Repair uses the current LibraryPreferences Manga and Anime keys.
7. Repair normalizes raw stored values using the legacy direction and the correct media-specific aliases.
8. Repair removes the obsolete direction key in the same SharedPreferences editor transaction.
9. Already-valid preferences return a no-op without opening an editor.
10. A failed durable commit is surfaced as an exception rather than silently treated as a no-op.
11. Tests cover old aliases, both directions, current serializer round-trip, atomic write, idempotent no-op, and commit failure.

Static proxy result: 11/11 assertions passed. New JUnit tests were added but not executed.

## Limitations

No local shell, Gradle/JUnit runner, or installed-app migration environment was available. Existing persisted values were not inspected on a device.
