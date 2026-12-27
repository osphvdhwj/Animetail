# Tracker Backend

This document describes the backend currently implemented for the Tracker tab.

## Local-first library

- Tracker records are stored in the app-private `tracker_library_v1.json` file using Android `AtomicFile`.
- The local model keeps one unified media entry and separate provider states. Different websites can retain their own status, score, progress and remote identifiers without overwriting one another.
- Entries can be created locally without a tracker account.
- Local progress, status, score, start/finish dates, notes and tags can be edited offline.
- Notes and tags are local-only and are never sent to provider APIs.
- Store access is serialized across ScreenModel and WorkManager instances.
- Provider-backed entries use the provider's stable remote ID for local identity. Two records with the same display title from one provider remain distinct.
- A missing snapshot starts empty; a malformed or unreadable existing snapshot raises an error rather than being silently treated as an empty library and overwritten.

## Account imports

Full remote account-library import is implemented for:

| Provider | Import coverage | Remote updates for imported-only records |
|---|---|---|
| MyAnimeList | Anime and manga lists, paginated | Yes |
| Kitsu | Anime and manga library entries, paginated | Yes |
| Shikimori | Anime and manga user rates | Yes |
| Bangumi | Anime and manga collections | Yes |
| Simkl | Anime, TV/show and movie lists | Yes |
| MangaBaka | Manga library changes feed with persisted cursor and initial-snapshot reconciliation | Yes |
| Hikka | Anime and manga account libraries | Yes |

AniList does **not** currently expose a full account-library importer in the app's adapter. Existing Animetail-linked AniList entries can still be updated through the AniList write adapter. The import operation reports this limitation instead of claiming a successful full import.

Trakt imports watched shows, watched movies and watchlist shows/movies. It does not import the user's Trakt collection. Those imported records can be updated through Trakt's existing write adapter.

Other tracker integrations import entries already linked to Animetail's local anime/manga database. Their account-library import coverage must not be inferred from catalogue search or single-entry tracking support.

## Offline sync

- Edits update the local entry immediately.
- A pending operation is coalesced per entry/provider, so repeated offline edits keep the latest desired state.
- WorkManager waits for network connectivity before attempting remote writes.
- Failed writes remain queued with error metadata and retry backoff.
- Provider-only imported records have explicit write paths for MyAnimeList, Kitsu, Shikimori, Bangumi, Simkl, Trakt, MangaBaka and Hikka.
- AniList writes remain available for existing linked entries even though full account import is not implemented.
- Other providers use their existing adapter only when the entry is linked to an Animetail local anime/manga record.

## Current limitations

- The existing app supports one authenticated account per tracker adapter; multiple accounts for the same website are not represented as separate connections yet.
- Provider feature parity depends on each site's API and authentication scopes. A provider is not marked as a full library importer solely because it supports search.
- Conflict review for simultaneous remote and local edits, provider-specific privacy toggles, richer history imports, and service-specific advanced actions remain future work.
