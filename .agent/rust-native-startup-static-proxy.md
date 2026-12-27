# Rust native startup load

## Item 303
Inspected RustCoreEngine object initialization, Application.onCreate ordering, JNI startup bridge and Rust startup policy.

Findings:
- RustCoreEngine initializes `isNativeActive` through one `System.loadLibrary("animetail_rust")` call. The result is cached for the process; later native calls do not reload the library.
- App.onCreate calls `requireNative()` before startup-plan evaluation and graph-dependent initialization. This is deliberate fail-fast behavior: the installed Android app must not silently continue with Kotlin fallback behavior if the required native backend is missing.
- JNI startup entry points only convert scalar/string arguments and call pure Rust functions. `evaluate_startup_plan` and `evaluate_image_loader_config` perform deterministic arithmetic/boolean branching and allocate only small result arrays; no filesystem, database, network, extension scan or thread creation occurs.
- The Rust crate has no custom JNI_OnLoad initializer in the inspected bridge. System.loadLibrary's linker/class initialization cost is unavoidable while retaining startup fail-fast semantics; moving it later would merely shift the same required load to a first-use path and risk first-frame JNI calls.
- No code change was justified.

Static source proxy: 5/5:
- Native library load is process-cached.
- requireNative runs before application graph startup.
- startup JNI calls only scalar conversion and pure Rust policy functions.
- no custom JNI_OnLoad work is present in the bridge.
- required-native fail-fast contract remains explicit.

No cold-start native load timing, linker trace, APK native-library extraction, device benchmark or Gradle build was run.
