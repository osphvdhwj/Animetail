# Discover screen Metro bindings static proxy

- Run 52088691464 failed during Kotlin/Metro compilation because `TrackingScreenModel` requested `Application`, while `AppGraph.Factory` provides a bound `Context` (the compiler identified the Context binding at AppGraph.kt:512).
- `TrackingScreenModel` now requests `Context` and passes `context.applicationContext` to `TrackerLibraryCoordinator`, preserving application-lifetime ownership without asking Metro for an unbound Application subtype.
- `DiscoverCacheStore` now has Metro `@Inject` and `@SingleIn(AppScope::class)` annotations; its Context and TrackerManager constructor dependencies are available in the app graph.
- `DiscoverPreferences` now has the same app-scoped binding; its PreferenceStore constructor dependency is already provided by the graph.
- No new graph, duplicate preference store, or manual service locator was added.

Static assertions: 6/6.

Limitations: this is a source-level repair of the exact MissingBinding diagnostics from CI #544. The follow-up compile result is pending; do not claim compilation success until the new run completes.
