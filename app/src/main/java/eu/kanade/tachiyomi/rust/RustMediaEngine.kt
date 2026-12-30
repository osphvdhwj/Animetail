package eu.kanade.tachiyomi.rust
import androidx.annotation.Keep
import androidx.annotation.VisibleForTesting
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Domain-focused Rust engine: media concerns.
 * Delegates native calls to [RustCoreEngine].
 */
object RustMediaEngine {
    /**
     * Returns a non-blank canonical key for cross-tracker / cross-source title matching,
     * falling back to trimmed lowercase when [canonicalTitle] strips all tokens.
     */
    fun canonicalMatchKey(raw: String): String {
        val canonical = RustLibraryEngine.canonicalTitle(raw)
        return canonical.ifBlank { raw.lowercase().trim() }
    }

    fun fastHash64(input: String): Long {
        return RustCoreEngine.nativeFastHash64(input)
    }

    fun extractMediaNumber(raw: String): Float {
        if (raw.isBlank()) return -1f
        return RustCoreEngine.nativeExtractMediaNumber(raw)
    }

    @VisibleForTesting
    internal fun pickPreferredTrackIndexKotlin(
        trackNames: List<String>,
        trackLangs: List<String>,
        prefLangSpecs: List<String>,
        whitelist: List<String>,
        blacklist: List<String>,
    ): Int = RustMediaTrackFallback.pickPreferredTrackIndexKotlin(
        trackNames, trackLangs, prefLangSpecs, whitelist, blacklist,
    )

    @VisibleForTesting
    internal fun classifyMediaKindKotlin(
        title: String,
        genres: String,
        sourceName: String,
        isAnime: Boolean,
    ): Int = RustMediaKindFallback.classifyMediaKindKotlin(title, genres, sourceName, isAnime)

    /**
     * Selects the preferred video/audio/subtitle track index via Rust using preferred language
     * specs (`"iso3|iso2|english|local"`), whitelist, and blacklist. Returns `-1` when none match.
     */
    fun pickPreferredTrackIndex(
        trackNames: List<String>,
        trackLangs: List<String>,
        prefLangSpecs: List<String>,
        whitelist: List<String>,
        blacklist: List<String>,
    ): Int {
        if (trackNames.isEmpty() || prefLangSpecs.isEmpty()) return -1
        return RustCoreEngine.nativePickPreferredTrackIndex(
            trackNames = trackNames.toTypedArray(),
            trackLangs = trackLangs.toTypedArray(),
            prefLangSpecs = prefLangSpecs.toTypedArray(),
            whitelist = whitelist.toTypedArray(),
            blacklist = blacklist.toTypedArray(),
        )
    }




    /**
     * Classifies media into ordinal type codes via Rust:
     * `0` ANIME, `1` MOVIES, `2` SERIES, `3` MANGA, `4` MANHWA, `5` MANHUA, `6` WEBTOON, `7` NOVEL.
     */
    fun classifyMediaKind(
        title: String,
        genres: String,
        sourceName: String = "",
        isAnime: Boolean,
    ): Int {
        return RustCoreEngine.nativeClassifyMediaKind(title, genres, sourceName, isAnime)
    }

    fun filterAndSortMediaItems(
        flagsBitmask: IntArray,
        filterModes: IntArray,
        sortType: Int,
        sortDescending: Boolean,
        sourceOrders: LongArray,
        numbers: DoubleArray,
        uploadDates: LongArray,
        names: List<String>,
    ): IntArray {
        if (flagsBitmask.isEmpty()) return IntArray(0)
        return RustCoreEngine.nativeFilterAndSortMediaItems(
            flagsBitmask, filterModes, sortType, sortDescending, sourceOrders, numbers, uploadDates, names.toTypedArray(),
        )
    }

    @VisibleForTesting
    internal fun filterAndSortMediaItemsKotlin(
        flagsBitmask: IntArray,
        filterModes: IntArray,
        sortType: Int,
        sortDescending: Boolean,
        sourceOrders: LongArray,
        numbers: DoubleArray,
        uploadDates: LongArray,
        names: List<String>,
    ): IntArray = RustMediaCatalogFallback.filterAndSortMediaItemsKotlin(flagsBitmask, filterModes, sortType, sortDescending, sourceOrders, numbers, uploadDates, names)

    fun evaluateImageLoaderConfig(
        animatorDurationScale: Float,
        isLowRam: Boolean,
        verboseLogging: Boolean,
    ): RustCoreEngine.ImageLoaderStartupConfig {
        val raw = RustCoreEngine.nativeEvaluateImageLoaderConfig(animatorDurationScale, isLowRam, verboseLogging)
        return RustCoreEngine.ImageLoaderStartupConfig(
            crossfadeMs = raw.getOrElse(0) { 300 },
            allowRgb565 = raw.getOrElse(1) { 0 } == 1,
            enableDebugLogger = raw.getOrElse(2) { 0 } == 1,
            fetcherParallelism = raw.getOrElse(3) { 8 },
            decoderParallelism = raw.getOrElse(4) { 3 },
        )
    }

    @VisibleForTesting
    internal fun evaluateImageLoaderConfigKotlin(
        animatorDurationScale: Float,
        isLowRam: Boolean,
        verboseLogging: Boolean,
    ): IntArray {
        val scale = if (animatorDurationScale.isFinite()) animatorDurationScale.coerceAtLeast(0f) else 1f
        return intArrayOf(
            (300f * scale).toInt(),
            if (isLowRam) 1 else 0,
            if (verboseLogging) 1 else 0,
            8,
            3,
        )
    }

    fun shouldSpoofChromiumPackageName(classNames: List<String>, methodNames: List<String>): Boolean {
        if (classNames.isEmpty() || methodNames.isEmpty()) return false
        return RustCoreEngine.nativeShouldSpoofChromiumPackageName(classNames.toTypedArray(), methodNames.toTypedArray())
    }

    @VisibleForTesting
    internal fun shouldSpoofChromiumPackageNameKotlin(
        classNames: List<String>,
        methodNames: List<String>,
    ): Boolean {
        val n = minOf(classNames.size, methodNames.size)
        for (i in 0 until n) {
            if (classNames[i].equals("org.chromium.base.BuildInfo", ignoreCase = true)) {
                val m = methodNames[i]
                if (m.equals("getAll", ignoreCase = true) ||
                    m.equals("getPackageName", ignoreCase = true) ||
                    m.equals("<init>", ignoreCase = true)
                ) {
                    return true
                }
            }
        }
        return false
    }

    fun getMediaItemDirName(
        itemName: String,
        scanlator: String?,
        itemUrl: String,
        isManga: Boolean,
        includeHash: Boolean,
        disallowNonAscii: Boolean,
    ): String {
        val hasScanlator = scanlator != null
        val sc = scanlator ?: ""
        return RustCoreEngine.nativeGetMediaItemDirName(
            itemName,
            hasScanlator,
            sc,
            itemUrl,
            isManga,
            includeHash,
            disallowNonAscii,
        )
    }

    fun getValidMediaDirNames(
        itemName: String,
        scanlator: String?,
        itemUrl: String,
        isManga: Boolean,
        includeHash: Boolean,
        disallowNonAscii: Boolean,
    ): List<String> {
        val hasScanlator = scanlator != null
        val sc = scanlator ?: ""
        return RustCoreEngine.nativeGetValidMediaDirNames(
            itemName,
            hasScanlator,
            sc,
            itemUrl,
            isManga,
            includeHash,
            disallowNonAscii,
        ).toList()
    }

    private fun getMediaItemDirNameKotlin(
        itemName: String,
        hasScanlator: Boolean,
        scanlator: String,
        itemUrl: String,
        isManga: Boolean,
        includeHash: Boolean,
        disallowNonAscii: Boolean,
    ): String {
        val fallback = if (isManga) "Chapter" else "Episode"
        val sanitized = itemName.ifBlank { fallback }
        val combined = if (hasScanlator && scanlator.isNotBlank()) "${scanlator}_$sanitized" else sanitized
        var dirName = RustLibraryEngine.buildValidFilenameKotlin(combined, 240 - 11, disallowNonAscii)
        if (includeHash) {
            dirName += "_" + RustLibraryEngine.md5HexPrefix6Kotlin(itemUrl)
        }
        return dirName
    }

    private fun getValidMediaDirNamesKotlin(
        itemName: String,
        hasScanlator: Boolean,
        scanlator: String,
        itemUrl: String,
        isManga: Boolean,
        includeHash: Boolean,
        disallowNonAscii: Boolean,
    ): List<String> {
        val primary = getMediaItemDirNameKotlin(
            itemName,
            hasScanlator,
            scanlator,
            itemUrl,
            isManga,
            includeHash,
            disallowNonAscii,
        )
        val fallback = if (isManga) "Chapter" else "Episode"
        val sanitized = itemName.ifBlank { fallback }
        val v1Input = if (hasScanlator && scanlator.isNotBlank()) "${scanlator}_$sanitized" else sanitized
        val nameV1 = RustLibraryEngine.buildValidFilenameKotlin(v1Input, 240, false)
        val otherDir = getMediaItemDirNameKotlin(
            itemName,
            hasScanlator,
            scanlator,
            itemUrl,
            isManga,
            includeHash,
            !disallowNonAscii,
        )
        val otherHash = getMediaItemDirNameKotlin(
            itemName,
            hasScanlator,
            scanlator,
            itemUrl,
            isManga,
            !includeHash,
            disallowNonAscii,
        )
        val otherBoth = getMediaItemDirNameKotlin(
            itemName,
            hasScanlator,
            scanlator,
            itemUrl,
            isManga,
            !includeHash,
            !disallowNonAscii,
        )
        return if (isManga) {
            val legacy = listOf(nameV1, otherDir, otherHash, otherBoth)
            buildList(2 + legacy.size * 2) {
                add(primary)
                add("$primary.cbz")
                legacy.forEach {
                    add(it)
                    add("$it.cbz")
                }
            }
        } else {
            val oldInput = if (hasScanlator) "${scanlator}_$itemName" else itemName
            val oldName = RustLibraryEngine.buildValidFilenameKotlin(oldInput, 240, false)
            listOf(primary, nameV1, oldName, otherDir, otherHash, otherBoth)
        }
    }
    @VisibleForTesting
    fun resolveMainIntent(
        action: String,
        mimeType: String,
        dataScheme: String,
        dataHost: String,
        dataUri: String,
        hasVideoExt: Boolean,
        shortcutKind: Int,
        hasMangaExtra: Boolean,
        hasAnimeExtra: Boolean,
        searchQuery: String,
        searchFilter: String,
        searchType: String,
    ): RustCoreEngine.MainIntentResolution {
        val raw = RustCoreEngine.nativeResolveMainIntent(
            action, mimeType, dataScheme, dataHost, dataUri, hasVideoExt,
            shortcutKind, hasMangaExtra, hasAnimeExtra, searchQuery, searchFilter, searchType,
        )
        val op = raw.firstOrNull()?.toIntOrNull() ?: 0
        return RustCoreEngine.MainIntentResolution(opCode = op, args = raw.drop(1))
    }

    /** Rust-backed queue editing operations. */
    fun removeLocalMediaQueueItem(uris: List<String>, index: Int): List<String> =
        RustCoreEngine.nativeRemoveLocalMediaQueueItem(uris.toTypedArray(), index).toList()

    fun moveLocalMediaQueueItem(uris: List<String>, from: Int, to: Int): List<String> =
        RustCoreEngine.nativeMoveLocalMediaQueueItem(uris.toTypedArray(), from, to).toList()

    @VisibleForTesting
    internal fun fastHash64Kotlin(input: String): Long =
        RustSearchFallback.fastHash64Kotlin(input)

    @VisibleForTesting
    internal fun extractMediaNumberKotlin(raw: String): Float =
        RustEpisodeFallback.extractMediaNumberKotlin(raw)

}
