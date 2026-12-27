# Anime/Manga widget database flow dispatcher static proxy

Compared both widget managers at the prior audited tree and current master. The only intended dispatcher change moves subscription collection and its upstream database flow from Main to IO while retaining widget provider updates on Main.

Static assertions: 6/6:
- Anime update subscription upstream is shifted to IO.
- Anime widget updateAll calls are explicitly on Main.
- Anime cancellation is rethrown and ordinary failures logged.
- Manga update subscription upstream is shifted to IO.
- Manga widget updateAll calls are explicitly on Main.
- Manga cancellation is rethrown and ordinary failures logged.

Both managers explicitly switch back to Dispatchers.Main for Glance updateAll calls, rethrow CancellationException, and log ordinary widget update failures. No query ordering, distinctness, date limits, or lifecycle scope ownership was changed.

No Gradle compilation, Flow test, StrictMode, Android Glance update, or device runtime was executed. This is source-level evidence only.
