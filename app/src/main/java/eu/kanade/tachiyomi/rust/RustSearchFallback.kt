package eu.kanade.tachiyomi.rust

import androidx.annotation.VisibleForTesting
import kotlin.math.max
import kotlin.math.min

/** JVM fallback implementations for title normalization, fuzzy search, ranking and hashing. */
internal object RustSearchFallback {
    private const val FNV_OFFSET_BASIS = 0xcbf29ce484222325uL
    private const val FNV_PRIME = 0x00000100000001b3uL

    private val ROMAN_NUMERALS = setOf(
        "i", "ii", "iii", "iv", "v", "vi", "vii", "viii", "ix", "x",
    )

    @VisibleForTesting
    internal fun fastHash64Kotlin(input: String): Long {
        var hash = FNV_OFFSET_BASIS
        for (byte in input.encodeToByteArray()) {
            hash = hash xor byte.toUByte().toULong()
            hash *= FNV_PRIME
        }
        hash = hash xor (hash shr 33)
        hash *= 0xff51afd7ed558ccduL
        hash = hash xor (hash shr 33)
        hash *= 0xc4ceb9fe1a85ec53uL
        hash = hash xor (hash shr 33)
        return hash.toLong()
    }

    @VisibleForTesting
    internal fun canonicalTitleKotlin(raw: String): String {
        if (raw.isBlank()) return ""
        val stripped = stripBalancedBrackets(raw)
        val normalized = StringBuilder(stripped.length)
        var prevSpace = true

        for (ch in stripped) {
            if (isApostrophe(ch)) continue
            if (ch.isLetterOrDigit()) {
                normalized.append(ch.lowercaseChar())
                prevSpace = false
            } else if (!prevSpace) {
                normalized.append(' ')
                prevSpace = true
            }
        }

        val trimmed = normalized.toString().trim()
        if (trimmed.isEmpty()) return ""

        val tokens = trimmed.split(' ').filter { it.isNotEmpty() }
        val out = ArrayList<String>(tokens.size)
        var i = 0
        while (i < tokens.size) {
            val tok = tokens[i]
            val next = tokens.getOrNull(i + 1)

            if ((tok == "season" || tok == "part" || tok == "cour") &&
                next != null &&
                isNumberOrRoman(next)
            ) {
                i += 2
                continue
            }
            if (isOrdinalToken(tok) && next == "season") {
                i += 2
                continue
            }
            out.add(tok)
            i++
        }
        return out.joinToString(" ")
    }

    @VisibleForTesting
    internal fun fuzzyScoreKotlin(query: String, candidate: String): Float {
        val trimmed = query.trim()
        if (trimmed.isEmpty() || candidate.isBlank()) return 0f

        val trimmedLower = trimmed.lowercase()
        val posTokens = ArrayList<String>()
        val negTokens = ArrayList<String>()

        var tokenStart = -1
        for (idx in 0..trimmed.length) {
            val isSep = idx == trimmed.length || trimmed[idx].isWhitespace() || trimmed[idx] == ','
            if (isSep) {
                if (tokenStart != -1) {
                    val rawTok = trimmed.substring(tokenStart, idx)
                    if (rawTok != "-") {
                        when {
                            rawTok.startsWith("\\-") -> {
                                val rest = rawTok.substring(2)
                                if (rest.isNotEmpty()) {
                                    posTokens.add("-" + rest.lowercase())
                                } else {
                                    posTokens.add("-")
                                }
                            }
                            rawTok.startsWith('-') -> {
                                val rest = rawTok.substring(1)
                                if (rest.isNotEmpty()) {
                                    negTokens.add(rest.lowercase())
                                }
                            }
                            else -> posTokens.add(rawTok.lowercase())
                        }
                    }
                    tokenStart = -1
                }
            } else if (tokenStart == -1) {
                tokenStart = idx
            }
        }

        if (posTokens.isEmpty()) return 0f

        val candLower = candidate.lowercase()
        for (neg in negTokens) {
            if (candLower.contains(neg)) return 0f
        }

        if (negTokens.isEmpty() && candLower.trim() == trimmedLower) {
            return 1f
        }

        val posJoined = posTokens.joinToString(" ")
        val contiguousNeedle = when {
            negTokens.isEmpty() && candLower.contains(trimmedLower) -> trimmedLower
            posJoined.isNotEmpty() && candLower.contains(posJoined) -> posJoined
            else -> null
        }

        if (contiguousNeedle != null) {
            val matchIdx = candLower.indexOf(contiguousNeedle)
            if (matchIdx >= 0) {
                val atStart = matchIdx == 0
                val atWordBoundary = atStart || !candLower[matchIdx - 1].isLetterOrDigit()
                val coverage = (contiguousNeedle.length.toFloat() / candLower.length.coerceAtLeast(1))
                    .coerceIn(0f, 1f)
                val boundaryBonus = when {
                    atStart -> 0.09f
                    atWordBoundary -> 0.06f
                    else -> 0f
                }
                return (0.85f + boundaryBonus + 0.06f * coverage).coerceAtMost(1f)
            }
        }

        val candWords = ArrayList<String>()
        val candCompactBuilder = StringBuilder(candLower.length)
        var wordStart = -1
        for (idx in 0..candLower.length) {
            val ch = if (idx < candLower.length) candLower[idx] else '\u0000'
            if (idx < candLower.length && ch.isLetterOrDigit()) {
                candCompactBuilder.append(ch)
                if (wordStart == -1) wordStart = idx
            } else if (wordStart != -1) {
                candWords.add(candLower.substring(wordStart, idx))
                wordStart = -1
            }
        }

        var totalTokScore = 0f
        var matchedTokens = 0

        for (tok in posTokens) {
            var bestTok = if (candLower.contains(tok)) 0.78f else 0f
            for (word in candWords) {
                if (word == tok) {
                    bestTok = 1f
                    break
                }
                val ratio = (tok.length.toFloat() / word.length.coerceAtLeast(1)).coerceIn(0f, 1f)
                if (word.startsWith(tok)) {
                    bestTok = max(bestTok, 0.86f + 0.10f * ratio)
                    continue
                }
                if (word.contains(tok)) {
                    bestTok = max(bestTok, 0.72f + 0.08f * ratio)
                    continue
                }
                val mapped = mapJaroWinkler(jaroWinkler(tok, word))
                if (mapped > bestTok) {
                    bestTok = mapped
                }
            }
            if (bestTok >= 0.60f) matchedTokens++
            totalTokScore += bestTok
        }

        val tokCount = posTokens.size.toFloat()
        val avgTok = totalTokScore / tokCount
        val coverage = matchedTokens.toFloat() / tokCount
        val multiTokScore = (avgTok * (0.35f + 0.65f * coverage) * 0.94f).coerceIn(0f, 0.94f)

        val posCompact = buildString {
            for (tok in posTokens) {
                for (ch in tok) {
                    if (ch.isLetterOrDigit()) append(ch)
                }
            }
        }
        val candCompact = candCompactBuilder.toString()
        val compactScore = if (posCompact.isNotEmpty() && candCompact.isNotEmpty()) {
            when {
                candCompact == posCompact -> 0.94f
                candCompact.contains(posCompact) -> {
                    val ratio = (posCompact.length.toFloat() / candCompact.length.coerceAtLeast(1))
                        .coerceIn(0f, 1f)
                    0.84f + 0.08f * ratio
                }
                else -> mapJaroWinkler(jaroWinkler(posCompact, candCompact))
            }
        } else {
            0f
        }

        return max(multiTokScore, compactScore).coerceIn(0f, 1f)
    }

    @VisibleForTesting
    internal fun rankIndicesKotlin(
        query: String,
        candidates: List<String>,
        minScore: Float = 0f,
    ): IntArray {
        if (query.isBlank() || candidates.isEmpty()) return IntArray(0)
        val scored = ArrayList<Pair<Int, Float>>()
        for (idx in candidates.indices) {
            val cand = candidates[idx]
            if (cand.isBlank()) continue
            val score = fuzzyScoreKotlin(query, cand)
            if (score > 0f && score >= minScore) {
                scored.add(idx to score)
            }
        }
        scored.sortWith { a, b ->
            val cmp = b.second.compareTo(a.second)
            if (cmp != 0) cmp else a.first.compareTo(b.first)
        }
        return IntArray(scored.size) { scored[it].first }
    }

    private fun mapJaroWinkler(jw: Float): Float {
        return if (jw >= 0.78f) {
            (0.62f + (jw - 0.78f) * (0.24f / 0.22f)).coerceIn(0f, 0.86f)
        } else {
            (jw * (0.60f / 0.78f)).coerceIn(0f, 0.60f)
        }
    }

    private fun jaroWinkler(a: String, b: String): Float {
        val aLen = a.length
        val bLen = b.length
        if (aLen == 0 || bLen == 0) return 0f
        if (a == b) return 1f

        val matchDistance = max(0, max(aLen, bLen) / 2 - 1)
        val aMatched = BooleanArray(aLen)
        val bMatched = BooleanArray(bLen)
        var matches = 0

        for (i in 0 until aLen) {
            val start = max(0, i - matchDistance)
            val end = min(bLen, i + matchDistance + 1)
            for (j in start until end) {
                if (!bMatched[j] && a[i] == b[j]) {
                    aMatched[i] = true
                    bMatched[j] = true
                    matches++
                    break
                }
            }
        }

        if (matches == 0) return 0f

        var transpositions = 0
        var k = 0
        for (i in 0 until aLen) {
            if (!aMatched[i]) continue
            while (!bMatched[k]) k++
            if (a[i] != b[k]) transpositions++
            k++
        }

        val m = matches.toFloat()
        val jaro = (m / aLen + m / bLen + (m - transpositions * 0.5f) / m) / 3f
        if (jaro < 0.7f) return jaro.coerceIn(0f, 1f)

        val prefixLimit = min(4, min(aLen, bLen))
        var prefix = 0
        while (prefix < prefixLimit && a[prefix] == b[prefix]) {
            prefix++
        }
        return (jaro + prefix * 0.1f * (1f - jaro)).coerceIn(0f, 1f)
    }

    private fun isApostrophe(ch: Char): Boolean {
        return ch == '\'' || ch == '\u2019' || ch == '\u02BC' || ch == '`'
    }

    private fun isApostrophe(ch: Char): Boolean =
        ch == '\'' || ch == '\u2019' || ch == '\u02BC' || ch == '`'

    private fun isNumberOrRoman(token: String): Boolean {
        if (token.isNotEmpty() && token.all { it in '0'..'9' }) return true
        return token in ROMAN_NUMERALS
    }

    private fun isOrdinalToken(token: String): Boolean {
        if (token.length < 3) return false
        val split = token.length - 2
        val digits = token.substring(0, split)
        val suffix = token.substring(split)
        return digits.all { it in '0'..'9' } &&
            (suffix == "st" || suffix == "nd" || suffix == "rd" || suffix == "th")
    }
}
