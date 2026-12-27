# HomeFeed generation declaration static proxy

A re-audit of HomeFeedScreenModel found a compile-blocking duplicate declaration left after extracting HomeFeedUpdateGeneration: both a HomeFeedUpdateGeneration instance and a stale AtomicLong were declared with the same property name, and stateUpdateJob was also declared twice.

Removed the stale AtomicLong/Job declarations and retained the generation helper instance used by next() and isCurrent().

Static assertions: 7/7:
- exactly one stateUpdateGeneration declaration remains and its type is HomeFeedUpdateGeneration;
- exactly one stateUpdateJob declaration remains;
- HomeFeedUpdateGeneration owns the AtomicLong and exposes next()/isCurrent();
- state updates advance the generation and cancel the previous job;
- publication rejects stale generations;
- HomeFeedUpdateGenerationTest covers stale and current generation tokens;
- AtomicLong remains imported and used by the helper.

No Gradle compilation or JUnit execution was available through the GitHub connector. This proxy is source-level evidence only; it does not claim compiler verification.
