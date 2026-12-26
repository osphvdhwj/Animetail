# Migration process-death replay audit

Scope:
  inspected: app/src/main/java/mihon/core/migration/{Migrator.kt,MigrationStrategy.kt,MigrationStrategyFactory.kt,MigrationJobFactory.kt,MigrationContext.kt,Migration.kt}; all 52 files under app/src/main/java/mihon/core/migration/migrations/; app/src/test/java/mihon/core/migration/MigratorTest.kt; AndroidPreferenceStore.kt; related WorkManager setup methods.
  uninspected: all other source files and runtime migration execution on Android.
Method: GitHub source reads of migration orchestration, all migration implementations, preference-store semantics, and WorkManager unique-work setup; static control-flow classification; added a cancellation/replay unit test source.
Findings: 9   (0 = clean WITHIN scope only)
Limitations: No local shell, Gradle/JUnit runner, Android process-kill harness, or device. Classification is static; no test was executed.

## Batch orchestration

- MigrationJobFactory sorts selected migrations by version and chains them sequentially.
- CancellationException is rethrown; it is not converted to a migration failure.
- DefaultMigrationStrategy invokes MigrationCompletedListener only after chain.await() returns normally.
- MigrationCompletedListener is the only callback that persists the new migration version. Cancellation before the chain finishes therefore leaves last_version_code unchanged.
- MigrationStrategyFactory selects (old + 1)..new plus ALWAYS migrations. Since old remains unchanged, the next launch selects the complete version range again.
- Ordinary exceptions are logged and converted to false; the batch intentionally continues and still calls the completion listener. This is distinct from process-death cancellation and means an exception does not trigger a later retry.
- Added a MigratorTest that pauses the second migration after the first succeeds, cancels the batch, verifies the completion listener is not called, then replays the same range and verifies both migrations execute again. Test source is not runtime-verified.

## Migration implementation classification

| Migration source | Replay classification | Evidence / follow-up |
|---|---|---|
| AddAllLangMigration | Safe | Set union is idempotent. |
| CategoryPreferencesCleanupMigration | Safe | Repeated key removal. |
| CombineUpdateRestrictionMigration | Safe | Set subtraction is idempotent. |
| ContentWarningMigration | Safe | New value is written before old preference deletion; deletion gates replay. |
| CoverToExternalFileMigration | Resumable | Per-file moves leave unmoved source files available for another pass; destination/rename failures need device verification. |
| DOHMigration | Safe | New provider and old-key removal share one editor transaction. |
| DeleteExternalChapterCacheDirMigration | Safe | Recursive deletion is idempotent. |
| DontRunJobsMigration | Safe | Repeated set removal. |
| EnableAutoBackupMigration | Safe with ALWAYS setup | SetupBackupCreateMigration runs on every launch and uses unique periodic WorkManager work. |
| EnumsMigration | Unsafe | Old keys are removed while new PreferenceStore values are written separately; replay reads defaults and overwrites migrated enums. Item 144. |
| ExternalRepoMigration | Unsafe | Prefixes every repo URL on each replay. Item 129. |
| ForceMALLogOutMigration | Safe | Repeated logout/reset. |
| ForceSubtitleAssOverrideMigration | Safe | Repeatedly writes the same forced value. |
| HorizontalSwipeGestureMigration | Safe | Writes new value before deleting old key; absent old key skips replay. |
| InstallationIdMigration | Safe | Writes only when ID is not already set. |
| InternalChapterCacheDirMigration | Safe | Recursive deletion is idempotent. |
| LogOutMALMigration | Safe | Repeated logout is idempotent. |
| LogOutSimklAuthV1Migration | Safe | Repeated false write. |
| MergeSortTypeDirectionMigration | Unsafe | Appends direction again when already serialized. Item 143. |
| MigrateRotationViewerValuesMigration | Unsafe | Removes old keys; replay defaults overwrite migrated orientation/reading mode. Item 143. |
| MigrateSecureScreenMigration | Safe | Reapplies the same value when the old flag is true. |
| MigrateSortingModeMigration | Safe after current fix | Type-aware normalization and one commit; already-upgraded installs require item 135. |
| MigrateToTriStateMigration | Unsafe | Old keys are removed; replay reads false defaults and overwrites new filters. Item 144. |
| MigrateTriStateMigration | Unsafe | Old keys are removed; replay reads zero defaults and overwrites new enums. Item 144. |
| MigrationUtils | Helper, not registered | Copies destination before deleting source; repeat copy is idempotent. |
| MoveChapterPreferencesMigration | Unsafe | Converts Int to Long at the same key; replay getInt on Long can throw. Item 143. |
| MovePlayerPreferencesMigration | Unsafe | Tracking queue is converted inside a two-preference loop; Float entries are destructured as colon-delimited strings on replay. Item 145. |
| NavigationOptionsMigration | Safe | New values and old-key removals use one synchronous commit and preserve already-set modern preferences. |
| NoAppStateMigration | Resumable | Copies preferences before deleting source keys; cache deletion is idempotent. |
| PermaTrustExtensionsMigration | Safe | Repeated key removal. |
| PlayerPreferenceMigration | Safe | Already-converted non-String values are caught and skipped. |
| PrefLangMigration | Safe | Filtering and writing a set is idempotent. |
| PrivatePreferenceMigration | Resumable | Copies destination before deleting source keys. |
| RelativeTimestampMigration | Safe within startup batch | Reapplies the same false value from the unchanged legacy flag. |
| RemoveBackgroundJobsMigration | Safe | Work cancellation is repeatable. |
| RemoveOneTwoHourUpdateMigration | Safe with ALWAYS setup | Interval change is followed by Anime/Manga ALWAYS setup migrations on each launch; WorkManager uses unique work. |
| RemoveQuickUpdateMigration | Safe with ALWAYS setup | Same unique-work setup guarantee. |
| RemoveReaderTapMigration | Safe within startup batch | Reapplies the same navigation mode from the unchanged legacy flag. |
| RenameEnumMigration | Safe for replay | One editor transaction; already-renamed strings pass through unchanged. |
| ResetRotationMigration | Safe | Repeatedly writes the same legacy default. |
| ResetSortPreferenceRemovedMigration | Safe | Repeated key removal. |
| SetupAnimeLibraryUpdateMigration | Safe | ALWAYS migration; enqueueUniquePeriodicWork with UPDATE. |
| SetupBackgroundTasksMigration | Safe | Unique WorkManager scheduling. |
| SetupBackupCreateMigration | Safe | ALWAYS migration; enqueueUniquePeriodicWork with UPDATE. |
| SetupMangaLibraryUpdateMigration | Safe | ALWAYS migration; enqueueUniquePeriodicWork with UPDATE. |
| SplitPreferencesMigration | Safe | Uppercasing is idempotent. |
| SubtitleAssEnumMigration | Unsafe | Old key is removed; replay defaults false and overwrites a prior Force enum with No. Item 144. |
| TrustExtensionRepositoryMigration | Unsafe on insert failure | Logs individual failures but deletes the complete legacy source list regardless. Item 128. |
| UseWorkManagerMigration | Resumable | Cancels old work and recreates unique periodic work; ALWAYS setup runs on launch. |
| VerticalNavigatorMigration | Safe | Writes new value before deleting old key. |
| VideoOrientationMigration | Unsafe | Removes the integer key in one commit, then writes enum string separately; replay catches ClassCastException and removes the already-migrated string. Item 143. |
| VideoPlayerPreferenceMigration | Safe after current fix | Invalid JSON is a no-op; valid values are rewritten consistently and the legacy value remains available. |

## Follow-up tasks

- Item 128: make extension repository migration preserve failed legacy entries.
- Item 129: make external repository URL normalization idempotent.
- Item 135: repair malformed sort strings on installs that already recorded migration version 64.
- Item 143: fix sort/viewer/orientation/type-conversion replay hazards.
- Item 144: fix tri-state and enum replay hazards.
- Item 145: fix tracking-queue replay hazard.

