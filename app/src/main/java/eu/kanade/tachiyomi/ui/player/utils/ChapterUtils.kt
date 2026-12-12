package eu.kanade.tachiyomi.ui.player.utils

import androidx.compose.ui.graphics.Color
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.animesource.model.ChapterType
import eu.kanade.tachiyomi.animesource.model.TimeStamp
import eu.kanade.tachiyomi.rust.RustCoreEngine
import eu.kanade.tachiyomi.ui.player.controls.components.IndexedSegment
import tachiyomi.i18n.aniyomi.AYMR

/**
 * Helper utility functions and extension methods for ChapterUtils,
 * backed by Rust timeline chapter merging.
 */
class ChapterUtils {
    companion object {
        fun ChapterType.getStringRes(): StringResource? = when (this) {
            ChapterType.Opening -> AYMR.strings.player_chapter_type_opening
            ChapterType.Ending -> AYMR.strings.player_chapter_type_ending
            ChapterType.Recap -> AYMR.strings.player_chapter_type_recap
            ChapterType.MixedOp -> AYMR.strings.player_chapter_type_mixedop
            ChapterType.Other -> null
        }

        fun ChapterType.toRustCode(): Int = when (this) {
            ChapterType.Opening -> 1
            ChapterType.Ending -> 2
            ChapterType.Recap -> 3
            ChapterType.MixedOp -> 4
            ChapterType.Other -> 0
        }

        fun chapterTypeFromRustCode(code: Int): ChapterType = when (code) {
            1 -> ChapterType.Opening
            2 -> ChapterType.Ending
            3 -> ChapterType.Recap
            4 -> ChapterType.MixedOp
            else -> ChapterType.Other
        }

        fun mergeChapters(
            currentChapters: List<IndexedSegment>,
            stamps: List<TimeStamp>,
            duration: Int? = null,
        ): List<IndexedSegment> {
            val mergedSpecs = RustCoreEngine.mergeTimelineChapters(
                playerNames = currentChapters.map { it.name },
                playerStarts = FloatArray(currentChapters.size) { currentChapters[it].start },
                playerTypes = IntArray(currentChapters.size) { currentChapters[it].chapterType.toRustCode() },
                playerIndices = IntArray(currentChapters.size) { currentChapters[it].index },
                stampNames = stamps.map { it.name },
                stampStarts = DoubleArray(stamps.size) { stamps[it].start },
                stampEnds = DoubleArray(stamps.size) { stamps[it].end },
                stampTypes = IntArray(stamps.size) { stamps[it].type.toRustCode() },
                durationSec = duration ?: -1,
            )

            return mergedSpecs.map { spec ->
                val type = chapterTypeFromRustCode(spec.chapterTypeCode)
                val color = if (spec.index == -2 && type != ChapterType.Other) {
                    Color(0xFFD8BBDF)
                } else {
                    Color.Unspecified
                }
                IndexedSegment(
                    name = spec.name,
                    start = spec.start,
                    color = color,
                    index = spec.index,
                    chapterType = type,
                )
            }
        }
    }
}
