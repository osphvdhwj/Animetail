# Startup preference/theme/localization static proxy

Audited `AndroidPreferenceStore`, `AndroidPreference`, `UiPreferences`, `AppGraph`/GraphProvider, `App.onCreate`, Activity context setup, theming, and LocaleHelper.

Checks:
- `AndroidPreferenceStore` is `@SingleIn(AppScope::class)` and holds one `SharedPreferences` instance. Preference reads call the same instance; they do not reconstruct or reparse the XML per key.
- `UiPreferences` is also `@SingleIn(AppScope::class)`; all typed Preference wrappers are created once for the Application graph. Its only constructor-time migration reads `appearance_style` and rewrites the legacy `LIQUID_GLASS` value when present.
- `App.graph` is lazy and Application-owned; `Context.metroGraph<AppGraph>()` returns `applicationContext as GraphProvider<AppGraph>.graph`. Activity and Application lookups reuse the same graph.
- `App.onCreate` resolves `uiPreferences` and reads `themeMode` before Activity creation to set the AppCompat night mode. `ThemingDelegate.applyAppTheme` reads app theme and AMOLED preference before `BaseActivity.onCreate` calls super, preserving the themed first frame.
- `MainActivity.attachBaseContext` and `BaseActivity.attachBaseContext` both consult the same graph/preferences for tablet configuration. This repeats inexpensive in-memory preference getters, not SharedPreferences construction or disk parsing.
- `LocaleHelper` uses Android/Java locale APIs and does not instantiate a preference store or perform file/database work.

Result: no repeated SharedPreferences XML load or redundant graph construction was established. Theme reads remain before content creation; moving them after the first frame would risk a visibly incorrect initial theme.

Limitations: no StrictMode or device cold-start trace was available; no change was justified by static evidence.
