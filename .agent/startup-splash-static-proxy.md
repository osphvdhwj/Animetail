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
