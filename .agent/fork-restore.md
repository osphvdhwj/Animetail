# Fork Restore Record

- Date: 2026-12-27
- Reason: A bad upstream merge lost custom fork features; restore `master` to the verified `recovery/plus-restore` tip.
- Old `master` (preserved backup): `85860370f877d94df105f39841d30c4cce63a84a`
- New `master` (recovery tip): `d8a1194a7fd4b1e815f8510fafb7cb87624fcd03`
- Backup branch: `master-before-restore-2026-12-27`

## Verification

- Master ref: OK — `master` points to `d8a1194a7fd4b1e815f8510fafb7cb87624fcd03`.
- Commit history: OK — the latest five commits match the restored recovery history.
- Recursive tree: OK — complete (not truncated), 2,577 blob files.
- History files: 39 paths under `/history/`.
- File content checks (GitHub Contents API, `ref=master`):
  - `app/src/main/java/eu/kanade/presentation/history/components/HistoryMediaCard.kt` — PRESENT.
  - `app/src/main/java/eu/kanade/tachiyomi/ui/discover/TrackingTab.kt` — PRESENT.
- Backup branch: previously verified at the original master SHA `85860370f877d94df105f39841d30c4cce63a84a`.

## Future Sync Policy

Do not merge upstream branches into this fork. Cherry-pick individual upstream commits only, after reviewing each commit for compatibility with fork-specific changes.
