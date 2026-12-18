# Instructions for AI coding agents

You are working in Animetail, an Android application primarily written in Kotlin with Jetpack Compose and a selected Rust native core.

## Mission

Make the repository predictable and safe to extend. Prefer shared, composable systems over duplicated feature-specific implementations. Changes should make future UI, backend, settings, animation, and feature work easier to implement consistently across the application.

## Required orientation

1. Read this file and the relevant guides linked from the README.
2. Inspect the actual implementation and its callers before editing. Do not assume documentation describes completed migrations.
3. Identify the owning module and existing source of truth before adding a new abstraction.
4. Trace the complete flow affected by a change: UI, state, domain, data, persistence, navigation, and platform integration as applicable.
5. Search for existing shared components, tokens, preferences, repositories, use cases, and utilities before creating alternatives.

## Architecture rules

- Respect existing Gradle module boundaries and dependency direction. Do not introduce dependency cycles.
- Keep presentation logic out of data implementations; keep Android/UI dependencies out of domain code unless the existing module explicitly requires them.
- Reuse established dependency injection, preference, navigation, database, networking, and error-handling patterns.
- Put cross-feature behavior in an appropriate shared module only when it is genuinely reusable and has a clear owner.
- Do not create a second source of truth for an existing setting, theme token, route, or model.
- Preserve public APIs and persisted preference keys unless a deliberate migration is included.
- Treat Rust/JNI/FFI boundaries as contracts. Update both sides and document ownership, error handling, and lifecycle when changing them.

## UI and design-system rules

- Use the shared design system in `presentation-core` and its app facade in `app/.../presentation/design/Design.kt` where appropriate.
- Prefer semantic tokens and shared components over raw values or page-local styling.
- App-wide visual modes must be implemented through shared appearance configuration and reusable components, not screen-by-screen special cases.
- Keep the current visual mode as a supported baseline. New effects must have sensible reduced-motion, reduced-transparency, and low-performance fallbacks.
- Respect system dark/light mode, dynamic colors, AMOLED settings, localization, font scaling, touch targets, and accessibility semantics.
- Avoid adding expensive blur, shader, offscreen compositing, or continuous animation without considering GPU cost, battery, thermal behavior, and device capability.
- Motion should communicate state and respond to interaction; do not animate purely for decoration when it harms clarity or performance.

## Implementation discipline

- Make complete, coherent changes. Do not perform cosmetic-only migrations when the task requires architectural behavior.
- Avoid unrelated refactors and speculative features.
- Preserve existing behavior unless the request explicitly changes it.
- Add or update tests for changed logic when the project has an appropriate test seam.
- Update documentation when introducing or changing an extension point, shared contract, module boundary, preference, or workflow.
- Never claim a build, test, runtime behavior, or device check passed unless it was actually run and observed.
- Do not run APK builds unless explicitly requested. When verification is requested or appropriate, use the narrowest relevant checks and report exactly what was and was not run.

## AI handoff requirements

For substantial work, finish with:
- the architectural area changed;
- the files/modules changed;
- compatibility and persistence implications;
- verification actually performed;
- known limitations and the next logical migration boundary.

When uncertain, inspect more of the repository rather than inventing APIs or conventions.

## Mandatory changelog maintenance

Every AI agent or automated coding assistant making a repository update MUST update the root `CHANGELOG.md` in the same change set.

- Add a concise entry under `## [Unreleased]` using the existing categories (`Added`, `Changed`, `Improved`, `Fixed`, or `Other`). Create a category heading only when it does not already exist in the Unreleased section.
- Describe user-visible behavior and meaningful technical changes accurately; group related work instead of listing trivial edits.
- Mention important compatibility, persistence, migration, or configuration implications when applicable.
- Do not claim tests, builds, APKs, or runtime checks passed unless they were actually run.
- Do not duplicate an existing Unreleased entry. If a change has no meaningful changelog impact (for example, whitespace-only formatting), do not manufacture an entry; explain the exception in the handoff.
- Update the changelog in the same commit/change batch as the implementation, not as a later cleanup task.
- Before finishing, verify that the changelog entry is present alongside the code changes.

