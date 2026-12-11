# Feature development guide

## Feature ownership

Before creating a feature package, locate the closest existing feature and follow its established package, dependency-injection, state, navigation, and persistence conventions. Animetail has a large established codebase; avoid creating a new architecture alongside it.

## Recommended responsibility split

| Layer | Responsibility | Avoid |
| --- | --- | --- |
| Presentation | Compose UI, rendering state, user events, accessibility | Direct SQL/network implementation |
| Domain | Feature models, business rules, use-case contracts | Android views or Compose UI |
| Data | Repository implementations, remote/local data mapping, persistence | UI-specific state and navigation |
| Platform integration | Android APIs, permissions, services, native bridges | Duplicated business rules |

Use this as a conceptual guide and follow the actual module boundaries in the relevant feature.

## Adding or extending a feature

1. **Find the nearest precedent.** Inspect a similar existing feature end to end.
2. **Define the contract.** Identify models, state, actions, errors, and navigation arguments.
3. **Locate ownership.** Decide which existing module/package owns each responsibility.
4. **Reuse infrastructure.** Prefer existing repository, preference, database, networking, DI, and UI patterns.
5. **Implement the smallest complete vertical slice.** Include real state and persistence where required; avoid placeholder-only screens.
6. **Connect the feature.** Wire navigation, settings, entry points, and lifecycle behavior as needed.
7. **Cover states.** Include loading, empty, error, offline, permission-denied, and retry states where relevant.
8. **Verify and document.** Add focused tests and update docs for new shared contracts.

## Settings and preferences

- Use the established preference store and the feature's owning preference class.
- Give every preference a stable key, explicit default, and clear semantics.
- Do not reuse a key for a different meaning.
- Treat enum values and serialized representations as persisted contracts.
- Ensure settings actually affect the feature and survive process restarts.
- Include reset/default behavior where the surrounding settings screen provides it.

## Navigation

- Reuse the project's navigation framework and route patterns.
- Keep route arguments typed and validated using existing conventions.
- Handle back navigation and process recreation consistently.
- Do not introduce a second navigation registry.

## Integrations and providers

- Isolate provider-specific behavior behind the existing provider/source contracts.
- Treat external responses as untrusted and failure-prone.
- Keep authentication secrets out of logs and user-visible diagnostics.
- Make unsupported provider capabilities explicit rather than pretending all providers behave identically.

## Feature completion definition

A feature is not complete merely because its screen exists. It must be connected to its state source, required domain/data behavior, navigation, settings, error handling, and documentation appropriate to its scope.
