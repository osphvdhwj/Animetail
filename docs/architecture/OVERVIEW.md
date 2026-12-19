# Architecture overview

## Purpose

Animetail should be understandable as a set of connected capabilities with explicit ownership. A change to a shared concern—appearance, motion, navigation, persistence, networking, or media playback—should have a discoverable implementation path and a small number of authoritative definitions.

This is an evolving guide. The repository is the source of truth for what is implemented today.

## Repository shape

The current repository includes these major areas:

| Gradle module | Observed responsibility |
| --- | --- |
| `:app` | Android application composition, app-level presentation, screens, platform integration, and app wiring. Includes embedded Rust component (native library, not a separate Gradle module). |
| `:core-metadata` | Metadata-related functionality |
| `:core:archive` | Archive handling and foundational archive utilities |
| `:core:common` | Shared core utilities and foundational code |
| `:core:metro` | Metro dependency-injection integration |
| `:data` | Data implementations, persistence integrations, and SQLDelight schemas/migrations |
| `:domain` | Domain models and application-facing domain contracts |
| `:i18n` | Localization resources |
| `:i18n-aniyomi` | Aniyomi-specific localization resources |
| `:i18n-tail` | Tail-specific localization resources |
| `:macrobenchmark` | Android macrobenchmark module |
| `:presentation-core` | Reusable Compose presentation components, design tokens, theme utilities, and presentation primitives |
| `:presentation-widget` | Reusable presentation widgets |
| `:source-api` | Contracts used by source implementations |
| `:source-local` | Local source functionality |

Some modules contain legacy or project-specific responsibilities. Verify Gradle dependencies and actual call sites before moving code or assigning new ownership.

## Dependency direction

Use the existing Gradle dependency graph as the authority. As a general rule:

- Domain contracts and models should not depend on app screens.
- Data implementations should satisfy domain-facing contracts rather than owning presentation behavior.
- Shared presentation modules should not depend on app-specific screens.
- The app module composes features and platform-specific integrations.
- Rust is accessed through explicit native boundaries; Kotlin and Rust data contracts must remain synchronized.

Do not move files across modules solely to make folders look cleaner. A move must improve ownership, reuse, testability, or dependency direction.

## Sources of truth

| Concern | Preferred owner |
| --- | --- |
| Global UI appearance preferences | `domain/ui/UiPreferences.kt` and its established preference store |
| Theme selection and color scheme composition | `AppTheme.kt`, `TachiyomiTheme.kt`, and theme/color-scheme implementations |
| Shared visual tokens and reusable modifiers | `presentation-core/.../design/Design.kt` |
| App-level design facade | `app/.../presentation/design/Design.kt` |
| Feature-specific state and use cases | Existing domain feature packages |
| Persistence schema and migrations | Existing data/SQLDelight ownership |
| App navigation and composition | Existing app navigation/root composition |

This table is a starting map, not permission to bypass existing abstractions. Trace current call sites before changing ownership.

## Cross-cutting systems

### Appearance

The intended appearance pipeline is:

1. Persist the selected appearance mode and user-facing options.
2. Resolve a semantic appearance configuration from preferences, system theme, accessibility settings, and device capability.
3. Expose semantic colors, surfaces, shapes, elevation, typography, and effects through shared design-system APIs.
4. Render through shared components and screen-level layout primitives.
5. Fall back gracefully when an effect is disabled or unsupported.

A visual mode is not just a palette. It may affect surface treatment, borders, depth, material response, interaction feedback, and motion. Keep these concerns coordinated but separately configurable.

### Motion and interaction

Motion specifications belong in shared design-system APIs. Prefer a small set of semantic motion roles and reusable interaction modifiers over arbitrary per-screen spring constants. Gesture physics must remain interruptible, accessible, and consistent with platform animation settings.

### Feature composition

Features should expose clear contracts for state, actions, navigation, and data requirements. The UI should not duplicate network or persistence logic. See the feature guide.

## How to propose an architectural change

Before adding a shared layer, answer:

- Which existing implementations does it replace or coordinate?
- Which module owns it, and why?
- What are its public inputs and outputs?
- How will existing features adopt it incrementally?
- How will old persisted values and APIs remain compatible?
- How can it be tested without launching the full app?

Document new extension points and keep the first migration vertical and usable.
