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
