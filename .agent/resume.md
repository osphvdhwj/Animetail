# Resume checkpoint

Completed through backlog item 342. Discord Rich Presence remains explicitly descoped; do not implement or restore any Discord dependencies or integration.

Recent source fixes on master:
- `80f58e175d8e7dd436a6abe987e43dc0a33977b1`: all five Result-returning provider account-library imports now rethrow `CancellationException` instead of converting cancellation into an empty provider list.
- `0720e2ccdbe81cacb385b1aec3d1e7b89ea76216`: LocalTrackingStore file transactions now acquire the process-wide mutex on `Dispatchers.IO`; reads, AtomicFile writes and JSON serialization no longer inherit Main from ViewModel callers.
- `8154a7f6e8749fce90deedc2bb0f145b65d19752`: unit coverage for cancellation propagation and ordinary provider fallback.
- `4f4044202b8efc5840c1165ec54f118f8b0e56c1`: StrictMode instrumentation regression test for tracker-store operations invoked from Main.
- `e7daf3a2387262a88cb81621ee6127c2cedc2c37`: the complete provider account-import pipeline now runs on Dispatchers.IO, keeping large import mapping and merge preparation off Main for every caller.
- `9a9030716a4754459e22accb65ec6f314171885b` and `e1461655d1f4a110689cb2540655c8e5eeca928a`: Discover filter/refresh loading state and results are guarded by request generations; tests cover stale and cleared generations.
- `5ca958f765a66b00a5137f3e1f59c2323c0a934b` and `02ad13fcacf315d04886bbac726c0788fbe3f56b`: tracker account imports are serialized process-wide to protect incremental cursor/bootstrap reconciliation; concurrency test added.
- `40022745a5a0ee7802cd2fb4d4c4611bdd7d5f15` and follow-up `d65faff96115772b6e68de3ca92116d4c0c3539f` / `fd7fec7723a0493d571c2e76ffbb59e34fff7a66`: Discover one-shot loaders now mark success only after successful loads, permit retry after failure/login, and guard replaced jobs with generations.
- `48bdb9edc41b5556326f35fa38648f08398b2943` and `fce6a98a47f575983d9e852e09f37e1afd6c31b8`: tracker imports no longer repeatedly copy the full entry list; an instrumentation test protects cross-provider merge semantics.
- `b7e2bed8fe8ae6e9fed550d7e7c939ecb58480a5`, `c075abf25398e7e965f75cff46604e4262f3c8ab` and `5f2ec1edaf5364a1b1faadd255db1e77f98db052`: imports and queued sync batches now share one process-wide lock; concurrency test added.
- Static source checks passed for all LocalTrackingStore lock sites and provider fallback call sites. Gradle/JUnit and Android instrumentation were not run.
- `bca3a832fb7db54449cef2f80143223f25fe6e84`: Discover cache auto-refresh cooldown now advances only after successful preload; failed attempts remain eligible for retry.
- `7376c8fa730567206067bee7afe06f2f4f15de14` and `7d4318b2c6b44a3ff241d476db069dc76facd4f3`: Home feed trend requests are cancelled and generation-guarded so stale AniList/TMDB responses cannot overwrite newer provider settings.
- `016fc24c1f8b3d3b39bc689b48e5fa243326f920`, `7b6a714bbb9b5072d56b0e47013fd67c2845eb13` and `c5e6616b629ebb1471dce52af71abb6ce214292c`: Discover tracker feed loads now use a request generation, including the force-refresh path, to block stale provider/search results and fallback state.
- `b93300513199b2061c526190c3e698df5b6a2916`: Discover airing schedule loads now use request generations to reject stale API and cached fallback results.
- `bfdb62f1edc3a9a92f5d1738a8cdfd09ffbbba09` and `9c987e293e6fe32d03d48ce50fd9fe86032337f8`: Discover deep-media details are generation-guarded so cleared or superseded requests cannot publish stale state.
- `c61542c2f92733f34ac96b6f35d24a7f61ccb0e0`: AniList profile-stat and user-list loads now reject stale responses before publishing or merging them into local tracking.
- `3978abfab99cfe2396fccd30840393ecdd419dd1`: queued tracker synchronization now runs on Dispatchers.IO before taking the shared process lock.
- `814de07fc5ed1bdcf61b2e5a82e9362bf6f29a91`: catalogue provider binding and local merge now run on Dispatchers.IO.
- `c523fc4b7053617fb136083af800e53b7802ca93`: Home feed refresh now waits for its trend and airing requests and protects the spinner from superseded refreshes.

User explicitly requested no CI run. Do not poll, dispatch, rerun, or otherwise interact with CI. Do not edit workflow files. Continue direct source audit and repairs on `master` only; preserve existing app features and do not create/switch branches.

Current scope limitation: previous audit artifact `.agent/audit-b3ea1a59c441e475c266fd2c67a26a8ba5cf4a34.md` is partial and covers only the files listed inside it. Do not treat the repository as fully audited. Continue with high-impact correctness, data-integrity, lifecycle, threading and performance issues, adding focused regression tests where practical. Record unverified runtime/build behavior honestly.

- `e5d8bbce33cb3c106409936ceb89a65264f06524`: Home airing-cache reads now reject stale completions with a dedicated generation; refresh waits for the current replacement AniList/TMDB and airing jobs and rechecks after its minimum spinner delay, so provider-setting changes cannot prematurely clear the refresh indicator. Static source checks passed; no Gradle/JUnit/build/CI/runtime verification was run.
- `34ed03174e0565262c25967390d241ff2777c27e`: Discover's initial tracker and airing cache loads now carry request generations. Late initial cache reads cannot overwrite a newer tracker selection or airing request, and stale initial misses cannot launch fallback loads. Static source checks passed; no Gradle/JUnit/build/CI/runtime verification was run.
- `8eeb7130bc2b7f026d79c4c86829a36109a3f3f7` and `7de8ca5edde62bc0b03c4f7a9516e2985f0e96b2`: linked Anime/Manga tracker score/status normalization and catalogue Manga score mapping now use the cancellation-aware detail helper instead of `runCatching`; ordinary adapter failures retain their fallback behavior, but cancellation is propagated. `f303cccfe6ff71119e8299823ac9af22d4bebca2` adds focused helper tests. Static source checks passed; no Gradle/JUnit/build/CI/runtime verification was run.
- `b13d702f43253afefd77eb00a0ce90f7d15ba36d`: Discover cache writes now use Android `AtomicFile`, fsync before commit, restore the prior cache on failed writes, and serialize cache clear operations against writes with a process-wide lock (`dd30ec677629eba41abde0a4af8b1bfc6cdada52`). Static source checks passed; no Gradle/JUnit/build/CI/runtime verification was run.
- `f7874567683e3824f15a10e20dbd86a3ad48d19a`: tracker detail fallback now preserves the previous `runCatching` behavior for adapter `Error`/`NotImplementedError` cases while explicitly rethrowing `CancellationException`; `7516d3f6bd7d33848d01ab6fc87c3eb77039d4ae` adds a regression test. Static source checks only; no Gradle/JUnit/build/CI/runtime verification.
- `3512644734fa76f9e2c70df9d9f708fded9aaee0`: Discover's Airing "My library" ID loader now owns a request generation; stale completions cannot publish IDs, mark the current load successful, or null out a replacement job reference. Static source checks only; no Gradle/JUnit/build/CI/runtime verification.
- `72abddd0962332e170b3a624909701c678c0fc16` / `93a730191482504c793fdce9ed9977a4e831d223`: Discover full refresh now cancels existing tracker/airing jobs and starts fresh generations after cache preload, including superseding any screen requests that began while preload was suspended. Static source checks only; no Gradle/JUnit/build/CI/runtime verification.
