# Startup preference, theme and locale reads

## Item 302
Inspected AndroidPreferenceStore, AndroidPreference, Preference, UiPreferences, AppGraph, App startup preference access, BaseActivity.attachBaseContext/onCreate and LocaleHelper.

Findings:
- AndroidPreferenceStore wraps PreferenceManager.getDefaultSharedPreferences once per AppGraph. AndroidPreference.get() reads the already-created SharedPreferences in-memory map; it does not reopen or parse the XML file on every get.
- UiPreferences is an AppScope singleton. It constructs typed Preference wrappers and performs one compatibility migration for the old LIQUID_GLASS appearance value. Subsequent BaseActivity theme/tablet reads reuse the same wrappers and SharedPreferences instance.
- BaseActivity.attachBaseContext reads only tabletUiMode and passes the preference to tablet-context preparation. BaseActivity.onCreate reads the small set of theme preferences. The Application graph is already established before Activity attachment.
- Application network/sync preferences and MainActivity's base/library preferences are now lazy graph accessors; MainActivity does not create a second graph or field-inject the entire dependency set.
- LocaleHelper uses Locale/LocaleListCompat and localized string resources; it does not read SharedPreferences or perform disk/network work.
- No repeated XML parse, duplicate graph construction, or expensive localization I/O was proven. No code change was justified.

Static source proxy: 6/6:
- PreferenceStore holds one SharedPreferences instance.
- Preference.get uses typed SharedPreferences getters.
- UiPreferences is AppScope singleton and compatibility migration is one-time.
- Activity theme/tablet paths use the shared UiPreferences instance.
- Application and MainActivity use lazy graph properties.
- LocaleHelper uses platform Locale APIs/resources only.

No StrictMode disk-read trace, cold-start timing, OEM locale switch, theme recreation or device verification was run.
