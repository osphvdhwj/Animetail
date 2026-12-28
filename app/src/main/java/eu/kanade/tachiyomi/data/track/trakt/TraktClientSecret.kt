package eu.kanade.tachiyomi.data.track.trakt

/**
 * Returns a configured Trakt OAuth client secret, or null when the build has no secret.
 *
 * This keeps credentials out of tracked source files. A secret packaged into an APK is still
 * extractable, so production OAuth should ultimately exchange codes through a trusted backend.
 */
internal fun resolveTraktClientSecret(value: String): String? =
    value.takeIf { it.isNotBlank() }
