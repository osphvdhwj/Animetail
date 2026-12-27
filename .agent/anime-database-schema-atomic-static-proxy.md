# Anime database memo schema crash-atomicity

Inspected current `DatabaseBindings.kt`, `DatabaseBindingsTest.kt`, and the Unreleased changelog entry after the schema-repair change.

Static source proxy: 8/8:
- transaction begins before schema inspection.
- both memo ALTERs execute inside transaction.
- view-existence checks execute inside transaction.
- dependent views recreate inside transaction.
- version 143 still forces view refresh.
- SQL failures propagate instead of broad swallowing.
- existing policy tests cover forced and missing-view branches.
- changelog records crash-atomic repair.

The previous implementation ran both ALTER TABLE statements outside the transaction that recreated the dependent views. A process death in that gap could leave both columns and both old views present, causing the next open to skip the view repair. Schema inspection, conditional column additions, view-existence checks, and dependent view recreation now run in one serialized SQLDelight transaction. SQL failures are allowed to abort the transaction instead of being swallowed as if they were duplicate-column races. Version-143 forced refresh remains intact.

Gradle/JUnit and Android SQLite/multi-process execution were unavailable through the GitHub connector; this is static source verification only and does not claim runtime migration verification.
