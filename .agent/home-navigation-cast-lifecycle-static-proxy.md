# Home navigation and cast lifecycle static proxy

## Home navigation
- `TopLevelRoute.isEnabled` now receives the existing `UiPreferences` graph instance; route methods no longer resolve `context.appGraph` independently.
- The Home route uses the already collected `showHomeTab` state instead of collecting the same preference again.
- The tablet NavigationRail reuses `visibleTabs` rather than running a second `fastFilter` and recollecting each route preference.
- Other tab visibility preferences remain collected from their original persisted preference objects; route visibility semantics and ordering are unchanged.

## Cast lifecycle
- Home still defers `CastManager` construction until after the first frame.
- `DisposableEffect(castManager)` calls `cleanup()` when the manager is replaced or Home composition is disposed.
- `CastManager.cleanup()` stops direct discovery, cancels discovery/progress/quality/connection jobs, removes the MediaRouter callback, releases the multicast lock, detaches media-client callbacks, unregisters the Google Cast session listener, and clears the manager's session reference.
- `ConnectedCast` independently unregisters its SessionManagerListener in its existing `DisposableEffect`.

Static assertions: 8/8.
- Single shared UiPreferences argument used by all route visibility methods.
- Home-tab state is collected once in HomeScreen.
- NavigationRail consumes visibleTabs without a second filter.
- CastManager construction remains after `withFrameNanos`.
- DisposableEffect is keyed to the manager.
- Cleanup is invoked on disposal/replacement.
- Existing cleanup covers callback/listener/job/multicast release.
- No navigation routes, preference keys, or cast session behavior changed.

Limitations: no Compose lifecycle test, Cast SDK runtime test, or device discovery test was run. Source-level verification only.
