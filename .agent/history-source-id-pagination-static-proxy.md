# History source-ID search and pagination static proxy

Audited tree: 5ad4743c900124c95e243ac7a424e0988ad4b669

## Static source assertions

26/26 assertions passed:
1. Manga historyPaged applies the source-ID CAST/LIKE predicate in WHERE before ORDER BY and LIMIT/OFFSET.
2. Anime historyPaged applies the source-ID CAST/LIKE predicate in WHERE before ORDER BY and LIMIT/OFFSET.
3. Manga HistoryQueryRegressionTest has a source-ID result beyond the first 200 rows.
4. Anime HistoryQueryRegressionTest has the corresponding source-ID result beyond the first 200 rows.
5. Manga fixture creates 205 records.
6. Anime fixture creates 205 records.
7. Manga fixture uses source ID 999 only for record 205.
8. Anime fixture uses source ID 999 only for record 205.
9. Manga record 205 has the oldest read timestamp, so it would fall outside the first page absent pre-limit filtering.
10. Anime record 205 has the oldest seen timestamp, with the same first-page condition.
11. Manga test asserts that history ID 205 is returned for source query 999.
12. Anime test asserts that history ID 205 is returned for source query 999.
13. Both tests use limit 200 and offset 0.
14. Both tests use JdbcSqliteDriver.IN_MEMORY and call the generated Manga/Anime Schema.create.
15. Manga fixture inserts manga parent rows before chapter/history child rows.
16. Anime fixture inserts anime parent rows before episode/history child rows.
17. Manga chapter/history foreign keys point to the inserted parent tables.
18. Anime episode/history foreign keys point to the inserted parent tables.
19. Manga source_id is a required integer without a source-table foreign key.
20. Anime source is a required integer without a source-table foreign key.
21. RecordingSqlDriver assertions check source predicates and WHERE-before-ORDER-BY-before-LIMIT ordering.
22. Data module applies the SQLDelight plugin.
23. Both Manga and Anime databases configure the SQLite 3.38 dialect and separate schema output directories.
24. Data module declares the SQLDelight SQLite JDBC test driver.
25. Data module declares kotlinx-coroutines-test.
26. Data module declares the JUnit platform launcher.

## SQLite query proxy

Executed equivalent in-memory SQLite view/pagination queries with the same 205-row fixture shape for both media:
- Manga source ID 999 returned history row 205; unfiltered first page contained 200 rows and excluded row 205.
- Anime source ID 999 returned history row 205; unfiltered first page contained 200 rows and excluded row 205.

Both proxy cases passed (2/2). This confirms the SQL fragment's source-filter-before-limit behavior in SQLite, not generated SQLDelight compilation or the JdbcSqliteDriver test itself.

## Limitations

Gradle/JUnit, SQLDelight code generation, and the repository's JdbcSqliteDriver tests were not run because this GitHub-only environment has no local command runner. The standalone SQLite proxy is an equivalent query-fragment check, not a substitute for the repository test suite. Runtime verification is tracked in backlog item 247.
