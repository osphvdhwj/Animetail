# MainActivity splash-first startup

## Item 286
MainActivity previously registered the secure delegate and injected all Activity dependencies before calling `installSplashScreen()`. This meant the system splash wasn't installed until after eager manager/cache injection; on slower devices the launch could present a blank frame during that work.

Moved splash installation to the first operation in `onCreate`, before `super.onCreate` as required by the Android SplashScreen API. Activity super initialization then runs, followed by secure-delegate registration and graph field injection. The existing bounded splash keep-condition and `ready` release logic are unchanged.

Static source proxy: 6/6:
- `installSplashScreen()` executes before `super.onCreate`.
- secure delegate registration executes after super.
- graph injection executes after secure delegate registration.
- splash installation precedes graph injection.
- existing splash keep-condition remains.
- code comment records why the ordering matters.

No startup timing trace, Macrobenchmark, cold/warm launch measurement, Android emulator/device test or process-start trace was executed. This removes the pre-splash Activity injection window; it does not claim Application.onCreate or graph construction has been optimized. Follow-up item 287 audits Application-level eager initialization.


## Item 287 — Application eager graph injection

Application.onCreate previously field-injected 16 dependencies together. Several were not needed until Coil first requested an image or lifecycle/background work started: cover/background caches, NetworkHelper, source managers and extension managers. Widget managers were also constructed on the main thread even though their subscriptions are started from the existing Dispatchers.Default startup task. An unused PrivacyPreferences field was injected solely to be registered in the existing Injekt setup method.

Replaced eager fields with lazy AppGraph-backed properties. Widget managers are now lazy-constructed from their graph interactors/preferences and first accessed inside the existing background startup task. Removed the unused PrivacyPreferences field (the Injekt type registration remains). Exposed the existing migration set through AppGraph and removed Application field injection entirely; migration execution still uses Migrator's IO scope and the required startup preferences are resolved on demand.

Static source proxy: 12/12:
- No Application field injection remains.
- Migration set is exposed from AppGraph and lazily accessed.
- Preference, cache, network, source and extension dependencies are lazy graph accessors.
- Widget managers are lazy and retain the same constructor dependencies.
- Widget initialization remains on Dispatchers.Default.
- MainActivity splash-first ordering remains intact.
- Existing Injekt registration for PrivacyPreferences is retained.
- Migration work remains on Migrator's IO scope.

No cold/warm launch benchmark, StrictMode trace, constructor timing, Android process startup, image first-use, widget update or emulator/device test was run. This change defers noncritical manager construction; it does not claim AppGraph factory creation itself is free or measured. Item 291 tracks startup Macrobenchmark.


## Item 288 — attachBaseContext and theme preference access

Inspected BaseActivity.attachBaseContext, BaseActivity.onCreate, ThemingDelegateImpl.applyAppTheme, Context.appGraph, App.graph initialization and AndroidPreferenceStore.

Findings:
- Application.onCreate has already created AppGraph before Activity attachment because the migration set and startup preferences are resolved there. BaseActivity.attachBaseContext therefore reuses the existing graph rather than triggering a second graph factory creation.
- attachBaseContext reads only UiPreferences and passes them into the tablet-context preparation helper; it does not inject MainActivity's caches, source managers, extension managers, network clients or database repositories.
- BaseActivity.onCreate applies theme resources from two UiPreferences values and then calls super. These are preference/configuration reads, not library scans or network/database work.
- No additional expensive main-thread work was proven in this path, so no code change was made.

Static source proxy: 7/7:
- Application graph is established before Activity creation.
- attachBaseContext accesses only UiPreferences.
- BaseActivity onCreate applies theme from UiPreferences and delegates to super.
- Theme selection maps preferences to resource IDs.
- No cache/source/extension/network/database field injection occurs in BaseActivity.
- MainActivity splash-first ordering remains in place.
- AndroidPreferenceStore wraps SharedPreferences and exposes lazy Preference wrappers; this path does not enumerate all preference keys.

No StrictMode trace, cold-start timing, OEM-specific context recreation, or emulator/device launch test was run. The tablet-context helper implementation was not located in the current repository tree, so no claims are made about its internal work beyond its call contract. 


## Item 289 — database startup and migration sequencing

Inspected MainActivity's app/database migration gate, DatabaseRepositoryImpl, and both database drivers in DatabaseBindings.

Findings:
- The main Manga database's migration state is not toggled by DatabaseRepositoryImpl.awaitOpen; it is reported by the driver's `onConfigure` callback from `PRAGMA user_version` and cleared by `onOpen`. A tentative repository-level "always migrating while opening" implementation was rejected and reverted because it would show the migration screen on every cold open, including databases requiring no migration.
- MainActivity now starts `awaitOpen()` with `CoroutineStart.UNDISPATCHED` before Compose content setup. This begins the lazy driver open before the first UI frame while preserving the driver's accurate schema-version signal.
- The Anime database had a concrete repeated startup cost: `onOpen` always attempted two ALTER TABLE statements (throwing/catching duplicate-column errors on already-migrated databases) and always dropped/recreated both library views in a transaction. The schema callback at version 143 already force-refreshes view definitions.
- `ensureAnimeMemoColumnsAndViews` now checks `pragma_table_info` before ALTER, retains SQLException handling for simultaneous processes racing to add the same column, and checks sqlite_master for missing views. Normal opens skip the rebuild when columns and both views already exist; schema migration forces the view refresh. Missing columns/views still trigger repair, with view recreation serialized in one transaction.
- Added DatabaseBindingsTest for no-op, force, column-change and missing-view policy.

Static source proxy: 12/12:
- Main database schema-version callback remains the source of truth for isMigrating.
- MainActivity starts lazy DB open before Compose setup.
- Anime schema migration callback force-refreshes view definitions.
- Normal open checks columns/views and skips redundant DDL when complete.
- Concurrent duplicate-column races remain caught.
- Missing view/column and schema migration still repair the database transactionally.
- Unit tests cover all four recreation policy branches.

No Gradle/JUnit, SQLite instrumentation, multi-process race, cold-start benchmark or Android device verification was run. No claim of runtime DB migration verification. Item 291 tracks startup Macrobenchmark.


## Item 290 — Coil first-request source readiness

Inspected Application.newImageLoader, AnimeImageFetcher/MangaCoverFetcher, AndroidAnimeSourceManager/AndroidMangaSourceManager and both extension managers.

Findings:
- ImageLoader construction defers the OkHttp client via `callFactoryLazy`; extension icon fetcher defers extension managers; caches and source managers are now lazy Application properties. Source/extension manager constructors start their extension/database observation on IO.
- Manga cover fetching already awaits its suspend MangaSourceManager lookup.
- Anime cover fetching previously read `AnimeSourceManager.get()` synchronously through a Lazy value. AndroidAnimeSourceManager's map starts empty and becomes authoritative only after extensionManager.loadedExtensionsFlow finishes loading. A first network cover request racing that initialization could select the generic client and omit the source's headers.
- AnimeImageFetcher now awaits `isInitialized.first { it }` in its suspend fetch path, then resolves the source once and reuses it for both source-specific client and request headers. This is on Coil's fetcher dispatcher (configured to limitedParallelism(IO)), not the main thread. If the source is absent after initialization, the existing generic-client fallback remains.
- Added AnimeImageFetcherSourceTest for wait-before-ready and resolve-after-ready behavior.

Static source proxy: 14/14:
- Lazy network client and extension icon dependencies retained.
- Anime source lookup is suspend and readiness-gated.
- Client and headers use the same resolved source.
- Source manager marks initialized only after populating its map.
- Extension manager releases waiters in finally even when extension loading fails.
- Manga's existing suspend lookup remains unchanged.
- Test covers waiting and post-initialization lookup.
- CHANGELOG records the first-request behavior.

No Gradle/JUnit, Coil integration, image request, first-frame trace, network fixture, extension APK load or device test was run. Runtime verification remains item 291 and the Compose/device suites.


## Item 291 — startup Macrobenchmark instrumentation

The repository already contained cold/warm/hot Macrobenchmark suites, but StartupBenchmark targeted the obsolete package `com.dark.animetailv2.custom.benchmark` and measured only StartupTimingMetric. Corrected the target to `com.harry.aniyomiplus.custom.benchmark` (custom flavor + benchmark build type) and added TraceSectionMetric for guaranteed startup spans.

Added named trace spans for synchronous Application.onCreate, MainActivity.onCreate, graph injection, main database onConfigure/onOpen, and the first content frame. Anime database onOpen and version-143 migration also have trace spans for Perfetto inspection when present, but optional sections are not required metrics for every run.

MainActivity now waits for a Compose frame before setting splash readiness and calling reportFullyDrawn, including restored Activity instances. This gives StartupTimingMetric a real timeToFullDisplay signal and prevents the splash from leaving before first content has been presented. The existing bounded splash fallback and migration-screen release remain.

Static source proxy: 15/15:
- App/MainActivity trace sections use try/finally.
- Graph injection has its own nested trace.
- Splash installs before Activity super and graph injection.
- First content frame precedes ready and reportFullyDrawn.
- Normal intent handling no longer releases splash early; migration screen still can.
- Main/Anime database lifecycle spans are traceable.
- Macrobenchmark targets the current custom benchmark application ID.
- StartupTimingMetric and six guaranteed trace metrics are configured.
- Existing cold/warm/hot and compilation-mode coverage is preserved.
- Target package matches the custom flavor + benchmark build type suffix.
- Trace helper closes sections in finally.

No Macrobenchmark APK build, Gradle task, emulator/device launch, baseline-profile run or cold/warm/hot timing capture was executed. No workflow was changed or build triggered. Runtime metrics and thresholds remain open in item 292.


### Crash-atomic Anime schema repair follow-up
A subsequent source audit found that conditional column/view checks must share the same serialized transaction. Otherwise a process death after ALTER TABLE but before view recreation could leave columns and old views both present; the next open would incorrectly skip repair. The final implementation now runs PRAGMA column checks, both conditional ALTERs, sqlite_master view checks, and dependent view recreation inside one SQLDelight transaction. The version-143 callback still forces the view refresh. SQL failures propagate and abort the transaction; duplicate-column races are serialized by the transaction instead of swallowed outside it.

Additional static proxy: 5/5:
- transaction begins before column inspection;
- both ALTERs execute inside the transaction;
- view existence checks execute inside the transaction;
- dependent views recreate inside the same transaction;
- SQL exceptions propagate, preserving rollback on failure.

See `.agent/anime-database-schema-atomic-static-proxy.md`. No Android SQLite or multi-process runtime test was run.


## Item 294 — duplicate native startup-plan evaluation

Inspected App.onCreate, RustCoreEngine.evaluateStartupPlan, the JNI bridge and Rust `startup::evaluate_startup_plan`.

Findings:
- The pre-graph evaluation uses only SDK, package/process identity and build type; it is intentionally executed before AppGraph/provider construction so WebView.setDataDirectorySuffix can run before any WebView provider exists.
- The post-graph evaluation supplies user preference values (verbose logging, sync enabled, sync-on-app-start) and produces log priority and sync scheduling decisions.
- The Rust function is pure deterministic branching over scalar arguments. It performs no disk, network, database or filesystem work. The duplicated JNI call is two small, distinct phase evaluations; reusing the first result would require reading graph-backed preferences before the WebView suffix is fixed or duplicating the Rust policy in Kotlin.
- No code change was justified.

Static source proxy: 6/6:
- Pre-init call precedes graph provider creation.
- Only process/build inputs are passed to the pre-init call.
- WebView suffix is set before graph-dependent work.
- Post-init call receives actual preference values.
- Rust startup evaluator is pure boolean/integer logic with no I/O.
- Log priority and sync scheduling consume the post-init result.
