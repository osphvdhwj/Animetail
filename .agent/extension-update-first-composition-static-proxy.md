# First-composition update checks static proxy

Audited `MainActivity.CheckForUpdates`, `AppUpdateChecker`, both extension managers, and the Anime/Manga extension-store repositories.

Checks:
- `CheckForUpdates` is invoked only for a launch intent and starts app/extension checks inside separate `LaunchedEffect(Unit)` coroutines, after composition has entered the effect phase.
- `AppUpdateChecker.checkForUpdate` wraps release lookup in `withIOContext`.
- Anime and Manga extension managers own `CoroutineScope(SupervisorJob() + Dispatchers.IO)`; constructor initialization launches extension APK loading and receiver registration on IO.
- Both `checkForUpdates` implementations rethrow `CancellationException`, log ordinary failures, and return without crashing the Activity.
- Store refresh and listing fetch operations are implemented with `withIOContext`; database/HTTP work therefore does not run on the Main caller.
- Each manager awaits its initial extension scan before deriving update names; this is a suspending wait inside the launched effect, not a blocking Main-thread wait.
- MainActivity invokes Anime then Manga checks sequentially; ordinary Anime failures are contained inside that manager and do not prevent the Manga call. Cancellation correctly terminates the parent effect.

Result: no first-composition network or APK-scan blocking defect was established in this scope.

Limitations: no StrictMode/network profiler/device cold-launch test was available. This is a source-level proxy.
