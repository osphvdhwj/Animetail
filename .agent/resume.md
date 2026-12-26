# Resume checkpoint

Active item: 102 — Duplicate string resource IDs in i18n and i18n-tail base files; trace usages and deduplicate safely.
Files in flight: i18n/src/commonMain/moko-resources/base/strings.xml; i18n-tail/src/commonMain/moko-resources/base/strings.xml; resource-generation configuration; references to duplicate IDs. No source edits in flight.
Last passing check: item 101 TabEvent visible-route static proxy passed 7/7 assertions. All seven event variants resolve against visible tabs; hidden-tab search/extension result dispatch is suppressed; explicit detail/download navigation remains intact. Gradle tests were not run because the GitHub connector has no runner.
Exact next command: GET both base resource files from master (i18n/src/commonMain/moko-resources/base/strings.xml and i18n-tail/src/commonMain/moko-resources/base/strings.xml), parse resource IDs, and trace duplicate identifiers to usages before changing either file.
