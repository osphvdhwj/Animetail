# Animetail Rust core

This crate builds the native Rust engine loaded by
`eu.kanade.tachiyomi.rust.RustCoreEngine`.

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

Copy that file to
`../../app/src/main/jniLibs/arm64-v8a/libanimetail_rust.so` only after
reviewing and testing the generated native library. The Android app currently
packages the JNI library from `app/src/main/jniLibs`; Gradle does not build
this crate automatically.

## Compatibility

The JNI exports and Kotlin fallback implementations form a compatibility
contract. When changing a native method, update its Kotlin fallback and the
Rust JNI export together, then add regression tests for the affected behavior.
