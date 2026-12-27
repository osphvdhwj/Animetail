# Home feed background update lifecycle

## Item 306
Reviewed HomeFeedScreenModel updateStateWithData callsites, all observer dispatchers, remote fetch emissions, ViewModel lifecycle and latest-generation publication under rapid initial data arrivals.

A race remained in the initial latest-generation implementation: checking an AtomicLong inside MutableStateFlow.update was not atomic with a newer generation starting. A stale calculation could pass the generation check, then publish after the next request incremented the counter.

Fixed this by replacing the atomic read/check with a synchronized HomeFeedUpdateGeneration:
- `next()` increments under the same monitor used by `publishIfCurrent()`.
- updateStateWithData advances the generation and cancels the previous job before mutating caches/snapshotting inputs.
- Background computation publishes its state only while holding the generation monitor and only if its token remains current. A newer update cannot start between the current-token check and StateFlow publication.
- stateUpdateJob is a child of viewModelScope, so ViewModel clear cancels it automatically. Each new update cancels the previous child; cooperative ensureActive checkpoints prevent stale jobs from continuing through every heavy stage.
- All updateStateWithData callsites are from Main-thread UI handlers or viewModelScope collectors whose downstream remains Main after flowOn(IO). Cache mutation and snapshot capture therefore remain serialized on Main; only derived-state work runs on Default.
- The new state still preserves the latest airingToday value.

Added a second HomeFeedUpdateGenerationTest verifying a stale token cannot publish after a newer snapshot begins.

Static source proxy: 10/10:
- generation advances before cache mutation;
- prior job is cancelled;
- snapshot captured before background work;
- publish check and publication share one synchronized monitor;
- ViewModel scope owns/cancels the job;
- cancellation checkpoints exist;
- DB query flows are IO-bound;
- collectors and UI event callers remain Main;
- stale publication test exists;
- airingToday preservation remains.

No Gradle/JUnit, rapid-flow stress, 10k-item library stress, ViewModel-clear race, Compose StateFlow observer or device test was run.
