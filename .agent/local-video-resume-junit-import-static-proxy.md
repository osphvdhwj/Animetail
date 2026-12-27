# Local video resume JUnit import compatibility static proxy

Audited tree: 88d7914deb73614a9192fbefafbe5f3fc78efaa7

## Finding and correction

The app module declares `testImplementation(libs.bundles.test)`, `testImplementation(libs.kotlinx.coroutines.test)`, and `testRuntimeOnly(libs.junit.platform.launcher)`. The test bundle contains `org.junit.jupiter:junit-jupiter`, Kotest assertions and MockK; the version catalog does not declare a `junit:junit` dependency. The 15 focused LocalVideoResumePolicy/LocalVideoResumeProgressPolicy tests imported JUnit4's `org.junit.Test` and `org.junit.Assert.*`, inconsistent with the configured JUnit Jupiter unit-test bundle.

All 15 tests were converted to:
- `org.junit.jupiter.api.Test`
- `org.junit.jupiter.api.Assertions.assertEquals/assertFalse/assertTrue` as applicable.

## Post-commit static verification

15/15 test files were fetched from master and checked:
- Each contains the Jupiter `@Test` import.
- Each uses at least one Jupiter Assertions import.
- No file retains `org.junit.Test` or `org.junit.Assert.*`.

Files:
- LocalVideoResumePlaybackPolicyTest.kt
- LocalVideoResumePolicyClampTest.kt
- LocalVideoResumePolicyDuplicateTest.kt
- LocalVideoResumePolicyInvalidTest.kt
- LocalVideoResumePolicyLimitTest.kt
- LocalVideoResumePolicyNormalizeTest.kt
- LocalVideoResumePolicyReadTest.kt
- LocalVideoResumePolicyRemoveTest.kt
- LocalVideoResumePolicyUpsertTest.kt
- LocalVideoResumeProgressCapsAtDurationTest.kt
- LocalVideoResumeProgressExactEndTest.kt
- LocalVideoResumeProgressNoDurationTest.kt
- LocalVideoResumeProgressNoPositionTest.kt
- LocalVideoResumeProgressNormalFractionTest.kt
- LocalVideoResumeProgressSubsecondDurationTest.kt

## Limitations

Gradle compilation and JUnit execution were not run because this GitHub-only session has no local command runner. The import/dependency consistency checks are static proxies, not proof of test compilation or execution. Runtime test execution remains backlog item 249.
