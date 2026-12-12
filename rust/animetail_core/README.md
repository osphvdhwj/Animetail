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

## Compatibility

The JNI exports and Kotlin fallback implementations form a compatibility
contract. When changing a native method, update its Kotlin fallback and the
Rust JNI export together, then add regression tests for the affected behavior.

Release builds use panic unwinding so the JNI bridge's `catch_unwind` guards can
convert an unexpected Rust panic into the documented fallback return value
instead of terminating the Android process. Panics must still be prevented by
normal input validation; unwinding is a final containment boundary, not normal
control flow.

The native and Kotlin fallback engine identifiers are versioned together. Bump
both when changing their shared behavior, and keep `Cargo.lock` in sync with
the crate version.


### JNI playback-session boundary

Stateful player-session JNI exports (session creation/destruction, sleep timer, and A-B loop operations) live in `src/jni_bridge/player_session.rs`. The exported JNI symbol names remain unchanged so the Kotlin `RustCoreEngine` contract is preserved.


### JNI playback-controls boundary

Stateless playback configuration, gesture calculations, playlist selection, and related player-control JNI exports are grouped in `src/jni_bridge/playback_controls.rs`. Kotlin-facing JNI symbol names are unchanged; conversion helpers are local to this boundary where needed.


### JNI library boundary

Library filtering, sorting, and update-filter JNI exports are grouped in `src/jni_bridge/library.rs`. This keeps library-specific JNI conversion and dispatch code separate from the bridge entry point while preserving the Kotlin native method names and Rust library-domain implementation.


### Remaining JNI domain boundaries

Reader operations, selection and download helpers, feed catalog filtering, sync and restore, startup and lifecycle decisions, storage naming, and deep-search/history helpers are isolated in focused modules under `src/jni_bridge/`. The modules preserve the existing `RustCoreEngine` JNI symbols; `rust/scripts/check_jni_parity.py` validates the complete recursive bridge tree.
