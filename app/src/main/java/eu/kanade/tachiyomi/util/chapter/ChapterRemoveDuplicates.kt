package eu.kanade.tachiyomi.util.chapter

import tachiyomi.domain.items.chapter.model.Chapter

/**
 * Returns a copy of the list with duplicate chapters removed
 */
fun List<Chapter>.removeDuplicates(currentChapter: Chapter): List<Chapter> {
    if (size <= 1) return this
    val indices = eu.kanade.tachiyomi.rust.RustCoreEngine.removeDuplicateChapterIndices(
        chapterNumbers = DoubleArray(size) { get(it).chapterNumber },
        chapterIds = LongArray(size) { get(it).id },
        scanlators = map { it.scanlator.orEmpty() },
        currentChapterId = currentChapter.id,
        currentScanlator = currentChapter.scanlator.orEmpty(),
    )
    return indices.map { get(it) }
}
