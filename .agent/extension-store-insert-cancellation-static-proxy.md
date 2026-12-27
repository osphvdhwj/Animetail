# Anime/Manga extension-store insert cancellation static proxy

Both extension-store repository insert methods previously used Result.mapCatching around the suspending upsert. mapCatching captures CancellationException from the database write and returns it as Result.failure, which lets a canceled insert appear to have completed normally.

The methods now inspect the fetch Result first, rethrow a CancellationException if one is represented as a failure, then run the suspending upsert in an explicit try/catch. CancellationException is rethrown before Throwable; ordinary failures retain the original Result.failure contract.

Static assertions: 11/11:
- Neither insert method uses mapCatching.
- Both rethrow CancellationException found in the fetch Result.
- Both rethrow CancellationException thrown by upsert before converting other Throwables.
- Both preserve Result.failure for ordinary fetch and upsert failures.
- Anime and Manga service fetch/getExtensions paths already rethrow CancellationException.
- refreshAll remains IO-dispatched and rethrows cancellation from its outer operation.

No repository unit-test class was found for either implementation. Gradle/JUnit/Kotlin compilation and database runtime tests were unavailable through the GitHub connector. This is source-level verification only.
