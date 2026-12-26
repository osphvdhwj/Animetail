# Grouped notification dismissal race static proxy

Audited HEAD: a87c299d643f1e6665966b04dede09d20b02ab87

## Behavior inspected

- The receiver snapshots active notification identities including tag, numeric ID, group key, and summary status.
- It selects a child only when the numeric ID resolves to one unique non-summary notification, constrained to the matching group when a summary is available.
- It cancels the selected child by exact tag and ID.
- It takes a second active-notification snapshot after child cancellation.
- It selects a summary only when its ID, summary flag, and group key all match, and no child remains in that group.
- Missing/duplicate summaries and ambiguous children are not cancelled.
- Current source does not cancel an unrelated same-ID notification from another group.

## Static assertions

1. Snapshot includes tag, ID, group key, and summary status.
2. Target selection excludes group summaries.
3. Ambiguous same-ID child candidates are rejected.
4. Group target must match summary group key.
5. Child cancellation uses exact tag and ID.
6. Summary state is re-read after child cancellation.
7. Summary cancellation uses a fresh active-notification snapshot.
8. Summary selection requires matching ID, summary flag, and group key.
9. Summary remains while any child remains in the same group.
10. Missing or duplicate summaries are not selected.
11. Cross-group target collision blocks unsafe summary fallback.
12. Tests cover a child already auto-cancelled while another remains.
13. Tests cover a last child already auto-cancelled.
14. Tests cover duplicate IDs across groups and tagged identity collision.
15. Legacy Airing cleanup is restricted to untagged alerts in the dedicated channel and old ID range.
16. Legacy Airing cleanup cancels by exact observed tag and ID.
17. New Airing notifications use a full Anime ID tag.
18. Airing tests cover legacy boundaries and preserve current tagged alerts.
19. Dedicated Airing channel and changelog entries are present.

Static proxy result: 19/19 assertions passed.

## Limitations

JUnit tests were added/updated but not executed; no local Gradle runner, Android runtime, or emulator was available. The second active-notification snapshot narrows the race window but cannot make the subsequent cancel atomic with notification posting. A concurrent child can theoretically post after the snapshot and before summary cancellation. This is tracked in backlog item 153. No race-free guarantee is claimed.
