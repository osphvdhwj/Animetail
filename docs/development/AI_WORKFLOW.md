# AI-assisted development workflow

## Goal

A coding agent should be able to take a feature request and discover the correct implementation path without guessing where code belongs or creating a parallel system.

## Before editing

1. Read the root `AGENTS.md`.
2. Read the relevant architecture, feature, design, or motion guide.
3. Inspect the repository tree and Gradle module dependencies.
4. Search for existing models, preferences, components, routes, repositories, use cases, and tests.
5. Read the complete relevant files and representative callers.
6. Write down the behavior that must remain unchanged and the contracts being extended.

Do not rely on filename guesses, stale notes, or a previous agent's summary as a substitute for current source inspection.

## Translate requests into implementation slices

For each request, identify the affected layers:

- **User experience:** screens, components, accessibility, loading/empty/error states.
- **State:** source of truth, state holder, events/actions, lifecycle.
- **Domain:** models, validation, use cases, business rules.
- **Data:** repositories, network providers, database, cache, serialization.
- **Platform:** Android services, permissions, media APIs, native integration.
- **Settings:** persisted preferences, defaults, migration, reset behavior.
- **Navigation:** route ownership, arguments, back behavior, deep links.
- **Quality:** tests, performance, localization, documentation.

A request may not need every layer. Do not add empty scaffolding where no real responsibility exists.

## Implement shared capabilities first

When a request affects multiple screens, extend the shared contract first, then migrate consumers in coherent groups. For example, a global visual mode should be added to the appearance configuration and shared component layer before applying local exceptions to individual screens.

Prefer vertical slices that remain coherent and reviewable. Avoid batches that only rename or relocate files without improving behavior or ownership.

## Compatibility checklist

- Preserve existing defaults unless the user requested a change.
- Preserve persisted preference keys and enum serialization assumptions; if they must change, include a migration or compatibility mapping.
- Preserve navigation routes and external contracts unless intentionally versioned.
- Preserve accessibility, localization, large font behavior, and system theme integration.
- Handle missing data, network failures, cancellation, and lifecycle changes using existing project patterns.
- Keep old call sites compiling during staged migrations where practical.

## Verification and reporting

Use the narrowest useful checks: targeted unit tests, module tests, static checks, formatting, or compile tasks when appropriate. Do not claim tests or builds were run if they were not. Do not run APK builds unless the task explicitly asks for one.

The final handoff should state:
- what changed and why;
- the source-of-truth files and module boundaries;
- compatibility and migration notes;
- checks actually performed;
- what remains outside the completed scope.
