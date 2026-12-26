package eu.kanade.tachiyomi.data.backup.create

import android.net.Uri
import eu.kanade.tachiyomi.data.backup.BackupWriter
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import kotlinx.serialization.protobuf.ProtoBuf
import okio.buffer
import okio.gzip
import okio.sink

/**
 * Writes and validates a compressed backup before the caller marks its UniFile as trusted.
 * The caller owns cleanup if writing or validation fails.
 */
internal suspend fun writeAndValidateBackupFile(
    openOutputStream: () -> OutputStream?,
    fileUri: () -> Uri,
    parser: ProtoBuf,
    emptyBackupError: String,
    write: suspend (BackupWriter) -> Unit,
    validate: suspend (Uri) -> Unit,
): Uri {
    val output = openOutputStream() ?: throw IOException("Cannot open backup output stream.")
    output
        .also {
            // Force overwrite old file
            (it as? FileOutputStream)?.channel?.truncate(0)
        }
        .sink().gzip().buffer().use { sink ->
            val writer = BackupWriter(sink, parser)
            write(writer)
            if (writer.isEmpty) {
                throw IllegalStateException(emptyBackupError)
            }
        }

    val uri = fileUri()
    validate(uri)
    return uri
}
