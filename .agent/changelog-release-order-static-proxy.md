# Changelog release-boundary and ordering static proxy

## Inspected
- `CHANGELOG.md` in full (all 1,090 lines before reordering and all release headings after reordering).
- `app/build.gradle.kts` version metadata.
- GitHub release metadata for `mihonapp/mihon` and `aniyomiorg/aniyomi`.
- Animetail repository releases and tag refs.

## Evidence-backed corrections
1. Corrected the Aniyomi release heading `v0.18.1.3` dated 2025-10-26 to `v0.18.1.1`. The authoritative Aniyomi release list identifies v0.18.1.1 on 2025-10-26 and v0.18.1.2 on 2025-10-28; no v0.18.1.3 release exists in that release metadata.
2. Removed the `v0.16.0` heading from the three project-maintenance notes it incorrectly labeled as a 2024 release. Those notes describe 2026 Tracker rebuild work, superseded GitHub Actions/test-APK iterations, and the current Rust/CI state; moved them into the Unreleased `### Other` section.
3. Sorted all 24 remaining dated release sections in descending date order without rewriting or deleting their historical entries.
4. Preserved the existing imported-history attribution section and all Unreleased feature/fix entries.

## Verification
- 24 dated release headings remain.
- All 24 release dates are in descending order.
- `v0.18.1.3` no longer appears; `v0.18.1.1` dated 2025-10-26 is present.
- The misleading `v0.16.0` heading is absent.
- The three project-maintenance notes are present under Unreleased.
- The current Unreleased bullet count is 84 across Added/Fixed/Other (48 Added, 7 Fixed, 29 Other), plus 6 format-description bullets in the preamble if counted across the whole top section.
- Animetail currently has no published GitHub releases and no Git tag refs. `app/build.gradle.kts` currently declares versionName `beta`, so no local stable-release tag evidence was available to rename the inherited `v0.19.9.0` label.
- Upstream release API dates differ by one calendar day from several inherited changelog dates (including Mihon v0.19.9, v0.19.5, v0.19.4, v0.16.4 through v0.16.1). These dates were retained because the changelog dates can reflect the upstream/local release timezone; no source evidence justified changing them.

## Source metadata
- Mihon releases: `https://api.github.com/repos/mihonapp/mihon/releases?per_page=100`
- Aniyomi releases: `https://api.github.com/repos/aniyomiorg/aniyomi/releases?per_page=100`
- Animetail releases: `https://api.github.com/repos/osphvdhwj/Animetail/releases?per_page=100`
- Animetail tags: `https://api.github.com/repos/osphvdhwj/Animetail/git/matching-refs/tags/`

## Limitations
No Animetail release/tag objects exist to validate local release naming. Upstream API metadata is authoritative for the upstream release labels/dates, but does not prove every historical changelog entry was included in the exact upstream release notes. No runtime/build checks apply to this documentation-only correction.
