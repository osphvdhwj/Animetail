# MainActivity database-ready first-content gate

## Item 305
A first-frame race existed between MainActivity's asynchronous database open and Compose's initial migration check. The database repository's `isMigrating` StateFlow starts false and is set by SQLite onConfigure. MainActivity started `awaitOpen()` undispatched but immediately composed Home; if the IO driver open/onConfigure had not run yet, the first Compose frame could see `isMigrating=false` and render Home while the database was still opening or migrating.

Added `isDatabaseReady`, set only after `databaseRepository.awaitOpen()` returns. MainActivity now observes this state and gates Home content with `shouldShowMainContent(databaseReady, migrating)`.
- On a fresh launch with no migration, Compose remains behind the system splash while the database opens. The first Home frame then follows the existing first-frame/reportFullyDrawn path.
- If an actual app or SQLDelight migration is active, AppMigratingScreen still appears and releases the splash so progress/reason is visible.
- If database open is still pending after the splash fallback or after Activity restoration (no system splash), AppMigratingScreen remains visible rather than exposing Home against a closed database.
- The existing migration minimum-display duration remains unchanged.

Added MainActivityStartupPolicyTest for the database-ready/migration gate.

Static source proxy: 12/12:
- databaseReady starts false and is set only after awaitOpen completes;
- awaitOpen starts undispatched before Compose;
- Compose observes databaseReady;
- actual migration still shows progress and releases splash;
- Home content requires ready database and no migration;
- restored Activity has a loading screen while database remains unopened;
- repository awaitOpen forces lazy driver creation;
- driver onOpen clears migration state before awaitOpen completes;
- policy tests cover the main gate states.

No Gradle/JUnit, SQLite migration instrumentation, cold-start, Activity recreation, splash fallback or device test was run. Runtime timing remains item 292.
