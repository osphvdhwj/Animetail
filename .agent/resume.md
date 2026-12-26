# Resume checkpoint

Active item: - [ ] 158. Audit older Unreleased changelog claims for source/test traceability. Files: CHANGELOG.md and source/test files represented by older Unreleased entries. Verify: remove only demonstrably obsolete claims, correct inaccurate behavior descriptions, and record test/runtime limitations for claims that cannot be exercised.

Files in flight:
- CHANGELOG.md
- Source/test paths corresponding to current Unreleased bullets, selected by concrete claims rather than broad unverified assumptions.

Last passing checks:
- Item 157 PendingIntent hash-collision audit: enumerated 25 NotificationReceiver + 6 NotificationHandler + 1 AiringNotificationJob producers; 13 hash-based request-code producers all retain full Intent.data identity. Static proxy: 19/19 assertions passed; evidence in .agent/pending-intent-hash-collision-static-proxy.md. Added Airing-specific Long-ID collision regression source; JUnit and Android PendingIntent token comparison not run.
- Re-audit of prior stale audit scope: 34/34 static assertions passed. Audit artifact .agent/audit-0b9d743680e5a46ca4a07c9da8140fd0ab373b14.md is now stale because item 157 added a source test and agent evidence/backlog commit; re-audit current HEAD before any DONE stop.
- Item 159 sort-direction migration fix: one-sided preferences now migrate independently; malformed serialized suffixes normalize safely; JUnit not run.
- Item 155 changelog heading consolidation: 142 headings consolidated into 7 unique categories; 873 nonblank body lines and 824 bullet lines preserved exactly. Evidence in .agent/changelog-heading-consolidation-static-proxy.md.
- No APK build was triggered; no build verification is claimed.

Exact next command:
- Read the complete Unreleased section in CHANGELOG.md; enumerate its top-level and nested claims; classify current-project claims vs imported historical entries; for each current-project claim, identify concrete source/test evidence and flag only demonstrably inaccurate or obsolete text; use upstream release metadata for imported history and do not move entries without authoritative boundaries.
