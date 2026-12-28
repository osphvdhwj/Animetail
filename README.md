# Animetail

Animetail is an open-source Android app for discovering, organizing, reading, and watching anime and manga. It combines source-based browsing, a local library, a built-in media player and reader, discovery tools, and integrations with supported tracking services.

> **Status: pre-release / beta preparation.** The project is under active development. Features and provider integrations may be incomplete, change between builds, or behave differently depending on the source or service. Do not treat beta builds as stable releases.

<div align="center">

[![Android](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)](https://www.android.com/)
[![Language](https://img.shields.io/badge/Primary%20language-Kotlin-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Native core](https://img.shields.io/badge/Native%20core-Rust-orange?logo=rust&logoColor=white)](https://www.rust-lang.org/)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue)](LICENSE)
[![Releases](https://img.shields.io/github/v/release/osphvdhwj/Animetail?include_prereleases&label=latest%20release)](https://github.com/osphvdhwj/Animetail/releases)

</div>

## What Animetail offers

- **Anime and manga library** — organize titles and keep track of your local reading and watching progress.
- **Source-based browsing** — browse and search content through supported extensions/sources. Availability and reliability depend on each third-party source.
- **Reader** — read supported manga and comic formats with configurable reading behavior.
- **Local media browser (More → Play Video File)** — browse and play local videos from device storage and Android's Storage Access Framework. Use Home, Recents, Playlists, and Files views; sort, filter, and change grid density; use quick actions for Open File, Open Link, and Recently Played; hide folders and restore them from Hidden folders; and run bulk file actions such as copy, move, rename, delete, details, and sharing.
- **Built-in video player** — play supported local files and compatible network streams, including SMB, FTP, and WebDAV connections, with live video-frame previews while seeking, frame navigation, playback controls, and an Anime4K shader catalog.
- **Navigation and appearance** — standard, floating pill, and local-video navigation bars use the app theme. In floating pill mode, the pill floats over the tab content, so content scrolls behind it with bottom clearance instead of a reserved background strip.
- **Discovery** — explore media information, recommendations, rankings, and airing information where supported by the connected metadata services.
- **Tracking integrations** — connect supported third-party tracking services, sync title status and progress, import supported watchlists, and review/resolve detected sync conflicts. Provider capabilities vary.
- **Native Rust component** — selected core operations are implemented in Rust and packaged for the currently configured Android ABI. The release workflow installs the Android Rust standard-library target before compiling the native library.

The list describes the app's current areas of functionality, not a guarantee that every feature works with every source, title, device, or provider. Some areas are experimental and are expected to improve during beta testing.

## Beta testing

The first beta is intended to gather feedback on installation, stability, core navigation, library management, source browsing, reading, playback, and tracking integrations.

- Beta builds are **pre-release software** and may contain bugs, incomplete features, performance issues, or data-loss risks.
- Back up your library and app data before installing a beta or changing builds.
- Report reproducible issues through [GitHub Issues](https://github.com/osphvdhwj/Animetail/issues). Include the app version, Android version, device/ABI, steps to reproduce, expected behavior, and actual behavior. Remove personal information, access tokens, cookies, and private URLs from logs or screenshots.
- See [BETA_TESTING.md](BETA_TESTING.md) for the tester checklist and release notes guidance.

### Download

Official builds will be published on the [GitHub Releases page](https://github.com/osphvdhwj/Animetail/releases). Only install APKs from the official repository.

The current Android build configuration targets **arm64-v8a**. Check the release notes for the exact version, supported ABI, known issues, and upgrade notes before installing.

## Building from source

### Requirements

- JDK **21** (the repository's `.java-version` specifies 21)
- Android SDK and Android NDK **r28c**
- Rust stable toolchain with the `aarch64-linux-android` target
- Android SDK Build Tools and the platform components required by the Gradle build

### Build a debug APK

On Linux/macOS:

```bash
rustup target add aarch64-linux-android
./gradlew :app:assembleDebug
```

On Windows PowerShell:

```powershell
rustup target add aarch64-linux-android
.\gradlew.bat :app:assembleDebug
```

The APK is generated under `app/build/outputs/apk/debug/`. The debug variant uses a separate application ID suffix and is intended for development/testing.

### Beta release build

Beta releases are built by GitHub Actions from a pushed `beta-v*` tag. The workflow builds the arm64-v8a release APK, runs the configured validation tasks, signs the APK using the repository's beta signing secrets, verifies the signature, calculates a SHA-256 checksum, and creates a **draft pre-release** for maintainer review.

See [BETA_TESTING.md](BETA_TESTING.md) for the one-time signing-secret setup and exact tag/release procedure. The GitHub Actions APK workflow also installs the `aarch64-linux-android` Rust target before invoking Gradle. A draft release is not public until a maintainer publishes it.

## Architecture and AI-assisted development

Animetail is being organized around a shared, extensible architecture so future contributors and AI coding agents can implement app-wide changes without creating isolated, inconsistent implementations.

Before changing code, read the repository-level [`AGENTS.md`](AGENTS.md) and the relevant guides:

- [Architecture overview](docs/architecture/OVERVIEW.md) — module boundaries, dependency direction, and sources of truth.
- [AI development workflow](docs/development/AI_WORKFLOW.md) — repository exploration, implementation, verification, and handoff expectations.
- [Feature development guide](docs/development/FEATURES.md) — how to add or extend a feature across UI, domain, data, and navigation.
- [Design system guide](docs/design/DESIGN_SYSTEM.md) — shared tokens, components, theme integration, and app-wide visual modes.
- [Motion and effects guide](docs/design/MOTION_AND_EFFECTS.md) — shared motion, spring interactions, glass effects, performance, and accessibility.

### App-wide visual modes

Visual modes such as Frosted Glass or Liquid Glass should be implemented as capabilities of the shared appearance and component systems—not as independent styling patches on individual screens. The intended architecture centralizes semantic surfaces, color/material roles, shape, elevation, motion, and rendering effects, then lets shared components and screens consume those decisions consistently. A new mode must preserve the existing appearance as a supported baseline and provide reduced-effect fallbacks for performance and accessibility.

These guides describe the target conventions and current known foundations. They do not imply that every screen has already been migrated or that every visual mode is already implemented.

## Project details

- **Repository:** [osphvdhwj/Animetail](https://github.com/osphvdhwj/Animetail)
- **Development branch:** `master`
- **Stable backup:** [`Stable`](https://github.com/osphvdhwj/Animetail/tree/Stable) (a snapshot of the consolidated `master` at the time of backup)
- **Issues and feedback:** [GitHub Issues](https://github.com/osphvdhwj/Animetail/issues)
- **Releases:** [GitHub Releases](https://github.com/osphvdhwj/Animetail/releases)
- **Developer:** [@osphvdhwj](https://github.com/osphvdhwj)

## Third-party content and services

Animetail is a client application. Sources, extensions, metadata services, tracking providers, and media servers may be operated by third parties and are not necessarily affiliated with or maintained by this project. Their availability, terms, content, and privacy practices are controlled by their respective operators. Users are responsible for complying with applicable laws and the terms of services they use.

## License

Animetail is distributed under the [Apache License 2.0](LICENSE), unless otherwise noted for individual components or bundled third-party assets. See the relevant component notices and licenses for details.
