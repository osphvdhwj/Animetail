# Audit conventions

- Re-audit after any subsequent **code commit**. An audit-artifact-only commit is not a code commit and does not trigger another audit; its parent is the audited HEAD by construction, so it terminates that audit chain.
- Historical scope: `.agent/audit-259f6bc65fe4c84e0dadbf2fbc55b2592f1a128f.md` and `.agent/audit-3c7f081799c223770b1936d0556d63d2751e487d.md` predate the four-field header convention. Treat both as scoped audits of the recent changed/touched paths they describe, not as repo-wide audits.
- The four-field `Scope`, `Method`, `Findings`, and `Limitations` header applies to audit artifacts created after this policy update. A zero finding count means zero findings within the declared scope only.
- Handoff commit accounting must distinguish the inherited HEAD at session start, commits authored during that session, and the resulting new HEAD.
