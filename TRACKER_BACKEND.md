# Tracker Backend

This document describes the backend currently implemented for the Tracker tab.

## Local-first library

- Tracker records are stored in the app-private `tracker_library_v1.json` file using Android `AtomicFile`.
- The local model keeps one unified media entry and separate provider states. Different websites can retain their own status, score, progress and remote identifiers without overwriting one another.
- Entries can be created locally without a provider account.
- Local progress, status, score, start/finish dates, notes and tags can be edited offline.
- Notes and tags are local-only and are never sent to provider APIs.
- Store access is serialized across ScreenModel and WorkManager instances.

## Account imports

Full account-library import currently exists for:

| Provider | Account import | Remote updates for imported-only records |
|---|---|---|
| AniList | Anime and manga lists, paginated | Yes |
| MyAnimeList | Anime and manga lists, paginated | Yes |
| Kitsu | Anime and manga library entries, paginated | Yes |

For the remaining integrations, Tracker imports rows already linked to Animetail's local anime/manga database. Their catalog search and single-entry tracking methods remain available through the existing adapters, but a complete remote account-library importer is not yet implemented for them.

## Offline sync

- Edits update the local entry immediately.
- A pending operation is coalesced per entry/provider, so repeated offline edits keep the latest desired state.
- WorkManager waits for network connectivity before attempting remote writes.
- Failed writes remain queued with error metadata and retry backoff.
- AniList, MyAnimeList and Kitsu have remote write paths for imported account entries.
- Other provider writes are currently routed through their existing adapter only when the entry is linked to an Animetail local anime/manga record. Pure provider-only imports for those services are not yet writable through this common coordinator.

## Current limitations

- The existing app supports one authenticated account per tracker adapter; multiple accounts for the same website are not represented as separate connections yet.
- Provider feature parity depends on each site's API and authentication scopes. A provider is not marked as a full library importer solely because it supports search.
- Conflict review for simultaneous remote and local edits, provider-specific privacy toggles, richer history imports, and service-specific advanced actions remain future work.
- A fresh Android build or CI run was not part of this code pass.
