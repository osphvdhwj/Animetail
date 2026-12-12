package tachiyomi.domain.items.chapter.service

import eu.kanade.tachiyomi.core.common.rust.RustDomainBridge
import tachiyomi.domain.items.chapter.model.Chapter

fun List<Double>.missingChaptersCount(): Int =
    RustDomainBridge.missingChaptersCount(this)

fun calculateChapterGap(higherChapter: Chapter?, lowerChapter: Chapter?): Int {
    if (higherChapter == null || lowerChapter == null) return 0
    if (!higherChapter.isRecognizedNumber || !lowerChapter.isRecognizedNumber) return 0
    return calculateChapterGap(higherChapter.chapterNumber, lowerChapter.chapterNumber)
}

fun calculateChapterGap(higherChapterNumber: Double, lowerChapterNumber: Double): Int =
    RustDomainBridge.calculateChapterGap(higherChapterNumber, lowerChapterNumber)
