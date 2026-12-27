# MainActivity lazy dependency resolution

## Item 298
MainActivity previously called `graph.inject(this)` synchronously during onCreate, eagerly constructing all injected caches, extension managers, interactors, preferences and MPV configuration even when most were not needed until later screens or lifecycle events.

Replaced the 12 injected fields with lazy AppGraph-backed properties and removed field injection. DatabaseRepository remains the only dependency explicitly resolved before Compose because MainActivity must start the lazy database open/migration check before the first content frame. That graph access is traced as `Animetail.MainActivity.graphAccess`; awaitOpen still starts with CoroutineStart.UNDISPATCHED. Caches, library state, download managers, incognito interactors, extension managers and MpvConfig resolve only at their first actual use. The system splash is installed before this first graph access.

Updated Macrobenchmark's trace metric from the removed graphInjection span to graphAccess.

Static source proxy: 10/10:
- No @Inject fields or graph.inject(this) remain in MainActivity.
- All 12 former injected dependencies are lazy AppGraph accessors.
- AppGraph exposes each property.
- DatabaseRepository is the only dependency resolved before Compose.
- Database open begins undispatched before Compose.
- Splash installs before graph access.
- Graph access has a dedicated trace span and benchmark metric.
- MPV config remains lazy until onResume.
- Extension managers remain lazy until update checks.

No Gradle/Kotlin compile, DI graph generation, cold/warm launch, MainActivity recreation, or device benchmark was run. Static source verification only; Macrobenchmark execution remains item 292.
