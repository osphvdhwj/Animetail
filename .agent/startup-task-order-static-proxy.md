# Application startup task ordering

## Item 297
Inspected App.onCreate's ProcessLifecycleOwner scope, runStartupTasks, Manga/Anime widget managers and update repositories, SyncDataJob scheduling, and AiringNotificationJob scheduling.

Findings:
- runStartupTasks is launched from Dispatchers.Default and isolates each task failure, rethrowing cancellation but logging ordinary task failures without preventing later tasks.
- Widget manager init previously applied `.flowOn(Dispatchers.Main)` to the entire update flow. Its upstream GetMangaUpdates/GetAnimeUpdates repositories execute SQLDelight query flows, so the first widget update could perform database work on the main thread during startup.
- Both widget managers now apply `.flowOn(Dispatchers.IO)` to database/preference observation and explicitly switch to Dispatchers.Main only around Glance updateAll calls. Cancellation propagation and error logging remain.
- Sync-on-start only schedules WorkManager work; airing notifications schedule their worker; neither performs its background database work inline in the startup task.
- Main database migration state is published by the driver callbacks, so widget/database first use before MainActivity.awaitOpen still updates the same AppScope StateFlow; MainActivity observes the current state.

Static source proxy: 12/12:
- Startup tasks launch on Dispatchers.Default.
- Per-task exceptions are isolated.
- Both Manga and Anime SQLDelight update flows run on IO.
- Glance widget updates run on Main.
- Cancellation is rethrown.
- Sync and airing jobs remain independently scheduled.
- Main/Anime update repositories remain flow-backed and use their respective DB handlers.

No Gradle/JUnit, WorkManager, widget host, StrictMode, first-frame or device startup trace was run. Runtime profiling remains item 292.
