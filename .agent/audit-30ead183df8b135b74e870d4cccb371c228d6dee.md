Scope:
  inspected:   .agent/backlog.md; CHANGELOG.md; app/src/main/java/eu/kanade/presentation/components/DropdownMenu.kt; app/src/main/java/eu/kanade/presentation/theme/AppearanceBlurPolicy.kt; app/src/test/java/eu/kanade/presentation/theme/AppearanceBlurPolicyTest.kt; app/src/main/java/eu/kanade/presentation/design/Design.kt; presentation-core/src/main/java/tachiyomi/presentation/core/design/Design.kt; commit/path history from ddafe3059721030151c00bb8e559f3276a686fbf through 30ead183df8b135b74e870d4cccb371c228d6dee.
  uninspected: all other source files, tests, resources, build configuration, and repository content.
Method: GitHub commit history and per-commit changed-path inspection for the six commits after audit ddafe305; recursive tree listing (5,066 entries, not truncated); fetched and read all listed files; 10 static assertions covering both DropdownMenu rendering paths, CONTROL category assignment, overlay pointer handling, shared category preference gating, enum availability, existing blur policy boundary tests, and CHANGELOG entry.
Findings: 0 open findings within the declared scope.
Limitations: GitHub connector has no local shell, Gradle, Compose UI, or Android runtime runner. Static assertions passed (10/10); tests were not executed and no build/runtime pass is claimed. No repository-wide source/TODO/FIXME scan is claimed.

## Audit detail

- Audited tree commit: 30ead183df8b135b74e870d4cccb371c228d6dee on master.
- Since the previous audit commit for ddafe305, the only non-.agent code commit was 78a032453f63e3f3bc34214c894e3fb1bc0e454d. It changed DropdownMenu.kt and CHANGELOG.md; the other intervening commits changed only .agent/backlog.md or .agent/resume.md.
- Both the platform ComposeDropdownMenu fallback and the in-window overlay Column explicitly pass AppearanceSurfaceCategory.CONTROL.
- The shared core appearanceSurface implementation maps CONTROL to LocalAppearanceBlurApplyControls.current and applies haze only when frosted style, category enabled, positive blur intensity, and a Haze source are all present.
- The in-window path retains its overlay dismissal/back handling and consumes unconsumed pointer events within the menu surface. The platform fallback remains available when no in-window host is installed.
- Existing AppearanceBlurPolicyTest retains AUTO low-memory boundary coverage at 191/192 MB and verifies manual PERFORMANCE/QUALITY choices preserve configured intensity.
- CHANGELOG contains the matching user-visible Controls blur behavior entry.
- Ten static assertions passed. No Gradle, Compose UI, or device test was run.
- Zero findings applies only to the declared files and history gap, not the repository as a whole.
