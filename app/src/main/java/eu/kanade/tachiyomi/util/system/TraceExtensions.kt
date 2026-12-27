package eu.kanade.tachiyomi.util.system

import android.os.Trace

/**
 * Wraps synchronous startup work in a named system trace section for Macrobenchmark and Perfetto.
 */
internal inline fun <T> traceSection(
    sectionName: String,
    block: () -> T,
): T {
    Trace.beginSection(sectionName)
    return try {
        block()
    } finally {
        Trace.endSection()
    }
}
