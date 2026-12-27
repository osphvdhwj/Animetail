package eu.kanade.tachiyomi.ui.main

internal fun shouldShowMainContent(
    databaseReady: Boolean,
    migrating: Boolean,
): Boolean = databaseReady && !migrating
