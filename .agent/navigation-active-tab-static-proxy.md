# Active navigation visibility reconciliation static proxy

Inspected:
- `app/src/main/java/eu/kanade/tachiyomi/ui/home/HomeScreen.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/home/NavigationTabVisibilityTest.kt`
- `app/src/main/java/eu/kanade/domain/ui/model/NavStyle.kt`
- `app/src/main/java/eu/kanade/domain/ui/UiPreferences.kt`

Static proxy:
1. `visibleTabs` is derived from the selected NavStyle's tabs filtered by each route's `isEnabled()`.
2. Route visibility is driven by the corresponding preference flows collected by each `TopLevelRoute.isEnabled()`.
3. `LaunchedEffect(visibleTabs, tabNavigator.current)` is keyed by both the visible set and active route.
4. When the active route is absent from the new visible set, the effect calls `tabNavigator.replaceAll(resolveStartTab(active, visibleTabs))`.
5. `resolveStartTab` preserves an active route if visible, otherwise chooses the first visible route, and finally falls back to More.
6. Added a sequential transition test for Manga → Anime → Tracker → More as successive visibility sets change.
7. Added coverage for each hideable top-level route (Home, Anime, Manga, Updates, History, Browse) reconciling to a visible route.
8. Existing tests continue to cover a visible active route, empty-set fallback, hidden TabEvent routing, and Home-tab preference behavior.
9. TabEvent screen-specific result dispatch is gated on the resolved route matching the requested route, so hidden destinations do not receive search/extension result events.

Result: the source-level reconciliation path is present and the pure resolver now has direct active-route transition coverage. No additional logic defect was found in this scope.

Limitations:
- The environment has no Android emulator or Compose UI test runner; the added JVM resolver tests were source-inspected but not executed.
- This is a static/pure-function proxy, not proof that the LaunchedEffect is observed without a transient frame on a device.
