# Anime/Manga Glance widget failure-isolation static proxy

Reviewed both widget managers after extracting a per-layout guarded update helper.

Static source assertions: 11/11:
- Anime main and cover layouts each invoke updateGlanceWidget independently.
- Manga main and cover layouts each invoke updateGlanceWidget independently.
- The helper catches ordinary Exceptions and logs the specific layout name, returning normally so the sibling update still executes.
- CancellationException is caught first and rethrown; cancellation does not start a later widget update.
- Both update calls remain inside Dispatchers.Main.
- Both SQLDelight/preference update flows remain upstream of flowOn(Dispatchers.IO).
- LifecycleCoroutineScope ownership and launchIn(scope) remain unchanged.
- The presentation-widget module has no existing unit-test dependencies; this fix uses the best available source proxy instead of adding an unrelated test framework dependency.

The prior implementation wrapped both updateAll calls in one try/catch. If the first layout threw, the second layout was skipped. Each layout now has its own failure boundary for both Anime and Manga. CHANGELOG records the behavior.

No Gradle compilation, JUnit, Glance host, or Android device test was executed.
