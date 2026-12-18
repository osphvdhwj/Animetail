package eu.kanade.tachiyomi.ui.more

import java.io.File

/** Per-scan hidden-path memoization avoids repeating filesystem marker checks for every video. */
internal class LocalVideoHiddenPathCache(
    private val externalStorageRoot: File,
    private val markerExists: (File) -> Boolean = File::exists,
) {
    private val markerCache = mutableMapOf<String, Boolean>()

    fun isHidden(filePath: String?, relativePath: String?): Boolean {
        if (!filePath.isNullOrBlank() && hasDotSegment(filePath)) return true
        if (!relativePath.isNullOrBlank() && hasDotSegment(relativePath)) return true
        val directories = buildList {
            filePath?.takeIf(String::isNotBlank)?.let { add(File(it).absoluteFile.parentFile) }
            relativePath?.takeIf(String::isNotBlank)?.let { add(File(externalStorageRoot, it).absoluteFile) }
        }
        return directories.filterNotNull().any(::hasNomediaAncestor)
    }

    private fun hasNomediaAncestor(start: File): Boolean {
        var directory: File? = start
        while (directory != null) {
            val key = directory.absolutePath
            val marker = File(directory, ".nomedia")
            val hidden = markerCache.getOrPut(key) { markerExists(marker) }
            if (hidden) return true
            directory = directory.parentFile
        }
        return false
    }

    private fun hasDotSegment(path: String): Boolean =
        path.replace('\\', '/').split('/').any { it.startsWith(".") && it != "." && it != ".." }
}
