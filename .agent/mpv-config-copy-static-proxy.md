# MPV config copy retry policy

## Item 295
MpvConfig.copyFiles previously set `copiedThisSession = true` before its asynchronous IO job completed. If directory access, SAF listing, stream copying or fonts.conf writing failed, later onResume calls skipped copying for the rest of the process. The scope also used a plain Job; one uncaught child failure could cancel the scope and prevent later retries.

The copy now resets the success flag before each attempt and sets it only after user scripts, script options, shaders, fonts, custom buttons, Lua bridge and fonts.conf have all completed. Cancellation is rethrown; ordinary failures are logged and leave the flag false. The scope now uses SupervisorJob so a failed copy does not cancel future attempts. An active job still deduplicates concurrent calls; force bypasses the completed-session cache but not an active job.

Added MpvConfigCopyPolicyTest for completed-copy skip, forced replacement, active-job deduplication and retry eligibility.

Static source proxy: 12/12:
- SupervisorJob isolates failed copy children.
- completed and active copy decision remains centralized.
- success flag is cleared before each attempt.
- success flag is set only after all copy stages succeed.
- cancellation propagates.
- ordinary failures are logged and leave retries eligible.
- policy tests cover all branches.
- MainActivity still delegates copyFiles from onResume; file work remains in IO scope.

No Gradle/JUnit, SAF provider, storage-permission, process-restart, concurrent Activity, or MPV integration test was run.
