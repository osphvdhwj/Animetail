package eu.kanade.presentation.history.components

import android.content.Context
import android.net.Uri
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Writes a SAF-selected History export destination off the main thread.
 *
 * A null stream is treated as a real failure so callers can report it instead of silently
 * presenting a successful export that produced no file.
 */
internal suspend fun writeHistoryExport(
    context: Context,
    uri: Uri,
    content: String,
) {
    withContext(Dispatchers.IO) {
        val outputStream = context.contentResolver.openOutputStream(uri)
            ?: throw IOException("The selected destination could not be opened.")
        outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write(content)
        }
    }
}
