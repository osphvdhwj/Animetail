# Animetail Rust core

This crate builds the native Rust engine loaded by
`eu.kanade.tachiyomi.rust.RustCoreEngine`.

## JNI module boundaries

JNI exports are grouped by responsibility under `src/jni_bridge/` and declared
from `src/jni_bridge.rs`. Keep each module's exported method names synchronized
with `RustCoreEngine.kt`; `rust/scripts/check_jni_parity.py` scans the bridge
entry point and all nested JNI modules so splitting the bridge cannot hide drift.

## Local checks

Run from this directory:

```sh
cargo test --locked
cargo fmt --all -- --check
cargo clippy --all-targets --locked -- -D warnings
```

## Android ARM64 build

Install the Android NDK and Rust target:

```sh
rustup target add aarch64-linux-android
```

Set the linker to the NDK's API 26 clang wrapper, then build:

```sh
export CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/bin/aarch64-linux-android26-clang"
cargo build --locked --release --target aarch64-linux-android
```

The output is:

`target/aarch64-linux-android/release/libanimetail_rust.so`

From the repository root, build and package the Rust engine automatically with:

```sh
rustup target add aarch64-linux-android
./gradlew :app:buildRustCore
```

The app Gradle build also depends on this task, so `assembleDebug`,
`assembleRelease`, and other APK variants compile the native library from this
crate and package the generated `arm64-v8a/libanimetail_rust.so`. The generated
library lives under `app/build/generated/rustJniLibs`; it is intentionally not
checked into `app/src/main/jniLibs`, preventing stale binaries from silently
shipping in an APK.

CI also runs `python3 rust/scripts/check_jni_parity.py` to ensure every Kotlin
`external` declaration has exactly one matching Rust JNI export.

## Runtime ownership and parity tests

The installed Android application requires the native library. `App.onCreate()`
calls `RustCoreEngine.requireNative()` before dependency-graph initialization;
if `libanimetail_rust.so` cannot load, startup fails rather than silently
switching to a Kotlin implementation.

Kotlin parity implementations in `RustCoreEngine.kt` and the
`Rust*Fallback.kt` files are retained as **test-only reference
implementations** for JVM regression tests. They are not a production fallback
path. Do not call these helpers from application code. When changing a native
operation, update its Rust implementation and JNI contract, then keep the
reference implementation and parity tests aligned where a test oracle exists.

Kotlin remains responsible for Android framework integration, Compose UI,
lifecycle, coroutines, persistence adapters, and platform APIs. Move
platform-independent, deterministic business logic into Rust when doing so
reduces duplicated logic or materially improves correctness/performance; do not
force Android-bound code across JNI just to increase the Rust line count.

Release builds use panic unwinding so JNI `catch_unwind` guards can contain an
unexpected Rust panic and return the documented JNI sentinel instead of
unwinding across the JNI boundary or terminating the process. This is a final
containment boundary, not normal control flow. Validate inputs and handle
expected errors explicitly before reaching it.

Keep `Cargo.lock` committed and synchronized with the crate manifest.


### JNI playback-session boundary

Stateful player-session JNI exports (session creation/destruction, sleep timer, and A-B loop operations) live in `src/jni_bridge/player_session.rs`. The exported JNI symbol names remain unchanged so the Kotlin `RustCoreEngine` contract is preserved.


### JNI playback-controls boundary

Stateless playback configuration, gesture calculations, playlist selection, and related player-control JNI exports are grouped in `src/jni_bridge/playback_controls.rs`. Kotlin-facing JNI symbol names are unchanged; conversion helpers are local to this boundary where needed.


### JNI library boundary

Library filtering, sorting, and update-filter JNI exports are grouped in `src/jni_bridge/library.rs`. This keeps library-specific JNI conversion and dispatch code separate from the bridge entry point while preserving the Kotlin native method names and Rust library-domain implementation.


### JNI parity verification

Canonical JNI parity command (used by CI): `python3 rust/scripts/check_jni_parity.py`.

### Remaining JNI domain boundaries

Reader operations, selection and download helpers, feed catalog filtering, sync and restore, startup and lifecycle decisions, storage naming, and deep-search/history helpers are isolated in focused modules under `src/jni_bridge/`. The modules preserve the existing `RustCoreEngine` JNI symbols; `rust/scripts/check_jni_parity.py` validates the complete recursive bridge tree.

### EPUB package metadata

EPUB ZIP/package discovery and XML serialization stay in Kotlin. The package XML
string crosses JNI once; `local_media::epub_metadata` parses Dublin Core fields
by namespace URI, applies the EPUB 3 `dcterms:modified` fallback, and normalizes
explicit-offset ISO-8601 timestamps to epoch milliseconds. Text follows Jsoup
`Element.text()` behavior by collapsing whitespace and trimming while retaining
empty selected elements as empty strings. Malformed XML returns the JNI null
sentinel; an absent or invalid date only produces a null date field. The source
module reaches the Rust method through a source-api bridge so it does not depend
on the app module.


### Local media format classification

The local_media::format::classify_local_format function is a pure decision function. Kotlin probes the entry (directory status, extension, and at most eight leading bytes) and passes primitive values through nativeClassifyLocalFormat; Rust returns stable discriminators: 0 Directory, 1 ZIP/CBZ, 2 RAR/CBR, 3 EPUB, 4 Unknown, and 5 OtherArchive. Kotlin continues to construct the existing Format.Directory, Format.Archive, Format.Epub, or Format.UnknownFormatException result and retains all filesystem and archive access.

The 5 = OtherArchive discriminator preserves the existing .7z, .cb7, .tar, and .cbt ArchiveManga allowlist; ZIP and RAR both map to the existing public Format.Archive subtype. Unknown or absent extensions now fall back to ZIP/RAR signatures (a new capability compared with the previous extension-only archive allowlist). EPUB remains extension-only: deep mimetype validation is out of scope because it requires ZIP access. No archive-reading behavior or Archive.kt code is changed.
