# Resume checkpoint

Active item: - [ ] 123. Verify launcher shortcut ID rename compatibility for existing pinned shortcuts. Files: app/src/main/res/xml/shortcuts.xml, app/src/main/AndroidManifest.xml, shortcut label/resources, shortcut upgrade tests. Verify: determine how launchers reconcile the former duplicate History ID and new show_recently_read ID; preserve the Updates shortcut and avoid stale History shortcuts where platform APIs permit.

Files in flight:
- app/src/main/res/xml/shortcuts.xml
- app/src/main/AndroidManifest.xml
- app/src/main/res/values/strings.xml and translated shortcut labels if referenced
- app/src/test/java/eu/kanade/tachiyomi (locate existing shortcut-related tests)

Last passing checks:
- Item 122 deep-link intent routing static proxy: 13/13 assertions passed; evidence in .agent/deeplink-intent-routing-static-proxy.md.
- Item 121 grouped notification dismissal static proxy: 17/17 assertions passed; evidence in .agent/grouped-notification-dismissal-static-proxy.md.
- Item 120 notification ID extra-presence static proxy: 10/10 assertions passed; evidence in .agent/notification-id-extra-static-proxy.md.
- Item 118/119 hidden Browse extension destination static proxy: 16/16 assertions passed; evidence in .agent/hidden-browse-extension-static-proxy.md.
- No APK build was triggered; no build verification is claimed.

Exact next command:
- Read backlog item 123; inspect shortcuts.xml, all shortcut ID references, AndroidManifest launcher registration, labels/resources, and available tests; compare the former duplicate History ID with show_recently_read and verify Updates retains a unique stable ID before editing.
