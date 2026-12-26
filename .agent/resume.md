# Resume checkpoint

Active item: - [ ] 158. Audit older Unreleased changelog claims for source/test traceability.

Files in flight:
- CHANGELOG.md
- Player HUD controls/preferences and tests
- Network Stream connection/credential code and tests
- Local media and Anime4K/shader implementation and tests
- .agent/backlog.md

Last passing checks:
- Unreleased structural inventory: 68 bullets including nested bullets; 19 upstream-attributed; 0 exact duplicate bullet strings.
- Tracker source proxy: 19/19 assertions passed; .agent/tracker-changelog-static-proxy.md.
- History source/UI proxy: 29/29 assertions passed; .agent/history-changelog-static-proxy.md. Fixed source-ID omissions in both paged History SQL queries; commits d3faeec and 2515b44. CHANGELOG update commit 5c4406e.
- Downloads/Browse source proxy: 15/15 assertions passed; .agent/download-browse-changelog-static-proxy.md. Confirmed Browse search/sort/count/collapse/persistence and scoped retry support to Anime only; CHANGELOG correction commit 1e350c3.
- Agent backlog records item 176 complete; items 168, 170, 171, 173, 175 remain open for regression coverage/per-item controls.
- The prior audit artifact covers HEAD 52f57e447e030e2df58a8919cf01d8ea054c7008 only and is stale after code commits. Re-audit current HEAD before any DONE stop.
- No Gradle/JUnit/Compose/device checks or APK builds were run.

Exact next command:
- Trace the remaining player HUD, Network Stream, local media, and Anime4K/shader Unreleased claims against implementation and tests; identify the precise settings-to-runtime wiring and credential handling paths, verify user-visible behavior claims, and record any source-contradicted statements.
