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


## Item 299 — secure Activity registration ordering

Reviewed SecureActivityDelegate, SecureActivityDelegateImpl, BaseActivity and MainActivity lifecycle order.

Findings:
- MainActivity calls super.onCreate, then immediately registerSecureActivity, before graph access, database open, setContent and any sensitive Compose content.
- SecureActivityDelegateImpl adds itself as a DefaultLifecycleObserver. When registered after super.onCreate has moved the LifecycleRegistry to CREATED, LifecycleRegistry synchronously dispatches the observer's missed ON_CREATE event; setSecureScreen is therefore started before content is installed.
- The delegate injects only BasePreferences and SecurityPreferences, not the full Activity graph. Its preference flows use the Activity lifecycle scope and update Window secure flags; onResume still enforces the app lock.
- Moving registration after super does not miss ON_CREATE and leaves no content-rendering window before registration. No code change was needed.

Static source proxy: 6/6:
- super.onCreate precedes secure registration.
- secure registration precedes graph access and Compose content.
- delegate adds a DefaultLifecycleObserver.
- registration injects only the two preference dependencies.
- onCreate observer applies secure-screen preference flow.
- onResume observer preserves app-lock enforcement.

No Android LifecycleRegistry instrumentation, secure-window screenshot test, authentication flow or device verification was run.
