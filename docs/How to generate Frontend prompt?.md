# How to generate Frontend prompt?

This document is the handoff brief for a frontend AI working on Animetail's **Tracker** experience.

## Goal

Turn the existing Discover experience into **Tracker**: a unified, offline-first media tracking centre for anime, manga, webtoons, movies, TV and other media types supported by the installed providers.

The backend is the contract. Build the UI around real capabilities and persisted data; do not invent provider features or fake successful sync states.

## Read before changing the UI

Inspect these existing files on the active feature branch:

- `app/src/main/java/eu/kanade/tachiyomi/ui/discover/TrackingTab.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/discover/TrackingScreenModel.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/discover/tracking/LocalTrackingStore.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/discover/tracking/TrackerLibraryCoordinator.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/discover/tracking/TrackerSyncWorker.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/home/HomeTab.kt`

The existing implementation already provides a persistent local snapshot, provider-specific state per title, offline edit queuing, WorkManager sync, provider capability metadata, import of Animetail-linked tracker records, and full remote account-library import for AniList, MyAnimeList and Kitsu. Other providers must be represented according to their real implemented capabilities; do not claim full-library import where it is not implemented.

## Frontend AI master prompt

You are a senior Android product designer and Jetpack Compose engineer working inside the existing Animetail repository.

Redesign the current Discover screen as **Tracker**, a polished, modern, Material 3 Expressive experience. Prioritize clarity, speed, accessibility, responsive layouts and real functionality over decorative UI. Preserve the repository's architecture, theme tokens, navigation conventions, localization approach and existing working features.

### Product model

Tracker is one local library backed by multiple remote services:

- A title has one unified local record.
- Each connected provider can have its own remote ID, status, progress, score, dates, privacy flag, URL and last-sync state.
- Local changes are saved immediately and remain available offline.
- Remote writes are queued and replayed when network connectivity returns.
- Provider features differ. Display capability and limitation information from backend state instead of assuming all providers behave identically.
- Never silently overwrite a provider's independent progress, score or status with another provider's values.

### Main navigation and screens

1. **Overview** — continue tracking, recently updated, currently watching/reading, pending sync, and useful statistics.
2. **My Library** — unified searchable library with media-type filters, status filters, provider filters, sort options and list/grid layouts.
3. **Explore** — provider-backed discovery/search with clear source selection and filters.
4. **Title details** — artwork, metadata, alternate titles, relations, provider links and the user's local/provider tracking state.
5. **Edit tracking** — progress, status, score, start/finish dates, notes and tags. Show which fields are local-only and which will sync.
6. **Services** — account connection state, supported media types, import capability, write capability, last sync and limitations.
7. **Sync centre** — pending, syncing, failed and waiting operations; per-provider retry and visible error details; conflict resolution when the backend exposes conflicts.
8. **Statistics and activity** — local totals and provider-specific summaries without mixing incompatible provider score scales.

### Interaction requirements

- Offline mode must not disable local browsing, adding titles, editing progress, notes, tags, status or score.
- Use optimistic local updates only after the local store operation succeeds.
- Make queued changes visibly pending; never show them as remotely synced until the worker confirms success.
- Provide explicit import/refresh actions and show partial success per provider.
- Confirm destructive operations such as removing a title or disconnecting an account.
- When a provider cannot import its full remote library, explain that it can still expose existing Animetail-linked records if applicable.
- Avoid duplicate titles when the same media is linked across providers. If identity is uncertain, let the user choose whether to merge rather than silently combining unrelated editions.
- Preserve service-specific status labels and values where a provider requires them.
- Do not block the whole screen when one provider fails.

### Visual direction

- Material 3 Expressive, not a generic web dashboard.
- Strong but restrained typography hierarchy; compact, information-dense cards.
- Use meaningful status chips, provider logos, sync indicators and progress controls.
- Use responsive adaptive layouts for phones and tablets.
- Support light/dark themes, dynamic color where the app already supports it, large font scaling and screen readers.
- Provide intentional loading, empty, offline, partial-error and retry states.
- Reuse existing Animetail components and design tokens before introducing new abstractions.

### Engineering constraints

- Backend-first: inspect the actual `TrackingScreenModel` API and existing data classes before designing view state.
- Do not create a parallel mock repository, fake API layer or hard-coded sample library.
- Keep Compose UI state in the existing ScreenModel or a narrowly scoped state holder consistent with repository patterns.
- Do not put network calls or persistence logic inside composables.
- Do not store authentication secrets in UI state, logs or plain UI preferences.
- Do not remove existing discovery, airing, profile, activity, list-browser, details, swipe or short-video functionality without an explicit migration plan.
- Rename user-facing Discover labels to Tracker; internal package/class names may remain until a safe, repository-wide refactor is justified.
- Add previews and focused UI tests for key states where the repository's test setup supports them.

### Definition of done

- The navigation says **Tracker**.
- Every visible control performs a real action or is clearly disabled with an explanation.
- Local edits survive process death and offline relaunch.
- Queued operations have truthful pending/success/failure states.
- Multiple provider links for a title are shown independently.
- Provider capability limitations are visible and accurate.
- Existing Tracker functionality remains reachable.
- No placeholder metrics, fake account data or false sync-success messages are introduced.

Before coding, produce a concise implementation map identifying the current composables, ScreenModel state, actions and missing backend endpoints. Then implement the UI incrementally without changing backend semantics.
