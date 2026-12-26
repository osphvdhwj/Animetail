# Static launcher shortcut identity proxy

Audited commit: 8a34b676d7381f80acaa903a0ef7428f0c60dfca

## Assertions

1. All five static shortcut IDs are unique in app/src/main/shortcuts.xml.
2. Updates retains the established ID show_recently_updated.
3. History has its own ID show_recently_read.
4. The previous manifest version used show_recently_updated for both Updates and History.
5. Updates action matches Constants.SHORTCUT_UPDATES and MainActivity's TabEvent.Updates route.
6. History action matches Constants.SHORTCUT_HISTORY and MainActivity's TabEvent.History route.
7. Both shortcut labels resolve to existing base resources.
8. MainActivity manifest references @xml/shortcuts.
9. app/build.gradle.kts generates the shortcut resource from app/src/main/shortcuts.xml.
10. ReplaceShortcutsPlaceholderTask writes the generated xml/shortcuts.xml and replaces the applicationId placeholder.
11. The old duplicate ID cannot identify whether an existing pinned item represented Updates or History.

Static proxy result: 11/11 assertions passed. No code change was required in this item.

## Compatibility limitation

The former manifest assigned the same immutable static shortcut ID to Updates and History. The current manifest preserves that ID for Updates and assigns a new unique ID to History. Because the old pinned shortcut identity is only the duplicated ID, the app cannot determine which prior label/action a launcher pinned. Android documents that static shortcuts are immutable; a pinned static shortcut removed from the manifest remains visible but disabled. There is no safe app-side migration that can distinguish the old History shortcut from the valid Updates shortcut. Do not disable or rewrite the shared legacy ID, because that could disable the Updates shortcut too.

Android reference: https://developer.android.com/reference/android/content/pm/ShortcutInfo#isDeclaredInManifest()
