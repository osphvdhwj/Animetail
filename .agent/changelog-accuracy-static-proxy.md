# Changelog accuracy static proxy

- The recent Home/library/player `### Improved` block had been appended after the Markdown reference definitions, outside the Unreleased section.
- Moved that complete block into `## [Unreleased]`, before the first version heading, preserving its entries and ordering.
- Kept the Home Manga-history indexing optimization with the other current improvements instead of leaving it after historical version links.
- Rechecked the Discover cache directory deferral claim against the filesystem-free constructor and IO-dispatched write methods.
- Rechecked the Home first-frame deferral claim against `produceState` and `withFrameNanos` before CastManager construction.
- The Kotlin compilation changelog entry describes source fixes only; no build success is claimed.

Static assertions: 6/6.

Limitations: this audit covered the recent Unreleased startup, cache, compilation, and Home-feed entries plus the misplaced Improved block; it was not a line-by-line revalidation of the entire historical changelog.
