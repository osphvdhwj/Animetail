package tachiyomi.source.local.io

import com.hippo.unifile.UniFile
import eu.kanade.tachiyomi.source.LocalFormatClassifierBridge
import tachiyomi.core.common.storage.extension

sealed interface Format {
    data class Directory(val file: UniFile) : Format
    data class Archive(val file: UniFile) : Format
    data class Epub(val file: UniFile) : Format

    class UnknownFormatException : Exception()

    companion object {

        fun valueOf(file: UniFile): Format {
            val isDirectory = file.isDirectory
            val extension = file.extension?.lowercase()
            val magicPrefix = if (isDirectory) {
                null
            } else {
                // ZIP signatures are four bytes; RAR v5 needs eight. Read only
                // that prefix and leave all archive opening/parsing in Kotlin.
                runCatching {
                    file.openInputStream().use { input ->
                        val buffer = ByteArray(8)
                        var count = 0
                        while (count < buffer.size) {
                            val read = input.read(buffer, count, buffer.size - count)
                            if (read <= 0) break
                            count += read
                        }
                        buffer.copyOf(count)
                    }
                }.getOrNull()
            }

            return when (
                LocalFormatClassifierBridge.classify(isDirectory, extension, magicPrefix)
            ) {
                LocalFormatClassifierBridge.DIRECTORY -> Directory(file)
                LocalFormatClassifierBridge.ZIP,
                LocalFormatClassifierBridge.RAR,
                LocalFormatClassifierBridge.OTHER_ARCHIVE,
                -> Archive(file)
                LocalFormatClassifierBridge.EPUB -> Epub(file)
                else -> throw UnknownFormatException()
            }
        }
    }
}
