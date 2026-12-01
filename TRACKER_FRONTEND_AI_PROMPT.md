# How to generate the Tracker frontend prompt

Give the full prompt below to your frontend coding AI together with the Animetail repository and ask it to inspect the current branch before editing. The backend functions and capability flags listed here are the implementation contract.

---

# Frontend AI Prompt — Animetail Tracker

You are a senior Android product designer and Kotlin/Jetpack Compose engineer working inside the existing Animetail repository.

## Goal

Transform the current Discover screen into **Tracker**, a complete front end for the shared offline-first tracking backend. This is not a visual-only redesign and must not invent backend behavior.

## Backend contract

Use the existing and newly added types under:
- `eu.kanade.tachiyomi.data.discover.tracking`
- `LocalTrackingStore`
- `LocalTrackerSnapshot`
- `LocalTrackerEntry`
- `ProviderTrackingState`
- `PendingTrackerChange`

The existing `TrackingScreenModel` also exposes the app-facing backend operations:
- `trackerLibraryState` and `trackerProviderCapabilities` flows
- `loadTrackerLibrary()` and `importAllTrackerAccounts()`
- `addOfflineTrackerEntry(...)`
- `updateOfflineTrackerEntry(...)` and `updateOfflineTrackerDetails(...)`
- `syncPendingTrackerChanges()`

Full remote account imports currently exist for AniList, MyAnimeList and Kitsu. Other services currently import entries already linked to Animetail's local library; show that difference in the Services screen using the capability flags.

Use the existing tracker integrations through `TrackerManager`. Do not create duplicate tracker clients or store OAuth credentials in the UI layer. The local library is authoritative while offline; provider-specific progress/status/score must remain separate because websites use different status and score scales.

## Required screens / sections

1. **Overview** — local library totals, currently watching/reading, planned, completed, recent activity, pending sync count, and per-provider sync state.
2. **Unified Library** — one searchable/filterable list across anime, manga, movies and TV where supported; filters for type, status, tags, provider, progress and rating.
3. **Entry details** — artwork, alternate titles, synopsis, relations/recommendations where available, local progress and separate cards for every linked provider.
4. **Tracking editor** — offline-capable progress, status, 0–10 local score, dates, notes and tags. Let the user choose which connected providers receive a change.
5. **Services** — account connection state, provider capabilities, import status, last successful sync and per-service options.
6. **Sync centre** — pending operations, retry/backoff, last error, and conflict resolution. Never drop an offline edit silently.
7. **Insights** — completion, activity and progress charts calculated from the local database.

## UX and architecture requirements

- Use Material 3 Expressive patterns, adaptive layouts, accessible touch targets and proper loading/empty/error states.
- Make offline state visible but calm. Editing the local record must work without a network connection.
- Clearly distinguish **local values** from each provider's **remote values**.
- Handle partial provider support honestly; hide or disable unsupported actions with a clear explanation.
- Avoid accidental bulk writes. Confirm destructive actions and provider-wide changes.
- Preserve existing Animetail navigation, dependency injection, tracker APIs, design tokens and working Discover features.
- Do not put network calls in Composables. Use ScreenModels/Flows and repository/coordinator APIs.
- Do not duplicate data models, credentials, or sync queues in UI state.
- Keep the screen name **Tracker** in user-facing navigation and accessibility labels.

## Implementation workflow

1. Inspect the current TrackerTab and ScreenModel plus the current branch's tracking backend before editing.
2. Build a clear screen/section map and identify which backend actions each control calls.
3. Implement the UI incrementally without deleting working features.
4. Add previews and UI tests for empty, cached/offline, multiple-provider and sync-error states.
5. Verify that all buttons invoke real actions and that local edits remain visible after process restart.

Do not claim an action works unless it is connected to a real backend operation. Do not fabricate provider capabilities. When an API cannot expose a feature, label it as unavailable for that provider.
