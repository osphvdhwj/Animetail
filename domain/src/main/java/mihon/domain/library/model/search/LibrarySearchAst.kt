package mihon.domain.library.model.search

import eu.kanade.tachiyomi.core.common.rust.RustDomainBridge

enum class MangaField(vararg val aliases: String, val fieldOnly: Boolean = false) {
    TITLE("title"),
    AUTHOR("author"),
    ARTIST("artist"),
    DESCRIPTION("description", "desc"),
    GENRE("genre", "tag"),
    SOURCE("source", "src"),
    NOTES("notes", "note"),
    LANGUAGE("language", "lang", fieldOnly = true),
    SOURCE_ID("source_id", "sourceid", "src_id", "srcid", fieldOnly = true),
    ;

    companion object {
        private val lookup = entries.flatMap { field ->
            field.aliases.map { it.lowercase() to field }
        }.toMap()

        fun fromString(value: String): MangaField? = lookup[value.lowercase()]
    }
}

enum class ComparisonField(vararg val aliases: String) {
    ID("id"),
    DATE_ADDED("added"),
    FETCH_INTERVAL("fetchinterval", "fi"),
    NEXT_UPDATE("nextupdate", "nu"),
    UNREAD("unread", "unseen"),
    READ("read", "seen"),
    TOTAL("total", "episodes", "chapters"),
    ;

    companion object {
        private val lookup = entries.flatMap { field ->
            field.aliases.map { it.lowercase() to field }
        }.toMap()

        fun fromString(value: String): ComparisonField? = lookup[value.lowercase()]
    }
}

enum class Comparator(val symbol: String) {
    GTE(">="),
    LTE("<="),
    GT(">"),
    LT("<"),
    EQ("="),
    ;

    fun <T : Comparable<T>> apply(a: T, b: T): Boolean = when (this) {
        GTE -> a >= b
        LTE -> a <= b
        GT -> a > b
        LT -> a < b
        EQ -> a == b
    }

    companion object {
        private val lookup = entries.associateBy { it.symbol }

        fun fromString(value: String): Comparator? = lookup[value]
    }
}

sealed interface QueryNode {
    companion object {
        fun from(query: String): QueryNode {
            parseWithRust(query)?.let { return it }
            val tokens = LibrarySearchLexer.tokenize(query)
            return LibrarySearchParser(tokens).parse()
        }

        private fun parseWithRust(query: String): QueryNode? = runCatching {
            val records = RustDomainBridge.parseLibrarySearchQueryOrNull(query) ?: return null
            val stack = mutableListOf<QueryNode>()
            for (record in records.asList().chunked(6)) {
                if (record.size != 6) return null
                val kind = record[0]
                val field = record[1]
                val comparator = record[2]
                val value = record[3]
                val negated = record[4]
                val childCountRaw = record[5]
                val childCount = childCountRaw.toIntOrNull() ?: return null
                val isNegated = negated.toBooleanStrictOrNull()
                when (kind) {
                    "GENERAL" -> stack.add(GeneralQueryNode(value, isNegated ?: return null))
                    "FIELD" -> stack.add(FieldQueryNode(MangaField.valueOf(field), value, isNegated ?: return null))
                    "COMP" -> stack.add(ComparisonQueryNode(
                        ComparisonField.valueOf(field),
                        value,
                        Comparator.fromString(comparator) ?: return null,
                        isNegated ?: return null,
                    ))
                    "EMPTY" -> stack.add(EmptyQueryNode)
                    "NOT" -> {
                        if (childCount != 1 || stack.isEmpty()) return null
                        stack.add(NotNode(stack.removeAt(stack.lastIndex)))
                    }
                    "AND", "OR" -> {
                        if (childCount > stack.size) return null
                        val start = stack.size - childCount
                        val children = stack.subList(start, stack.size).toList()
                        repeat(childCount) { stack.removeAt(stack.lastIndex) }
                        stack.add(if (kind == "AND") AndNode(children) else OrNode(children))
                    }
                    else -> return null
                }
            }
            stack.singleOrNull()
        }.getOrNull()
    }
}

data class AndNode(val children: List<QueryNode>) : QueryNode

data class OrNode(val children: List<QueryNode>) : QueryNode

data class NotNode(val child: QueryNode) : QueryNode

object EmptyQueryNode : QueryNode

data class GeneralQueryNode(val value: String, val negated: Boolean) : QueryNode

data class FieldQueryNode(val field: MangaField, val value: String, val negated: Boolean) : QueryNode

data class ComparisonQueryNode(
    val field: ComparisonField,
    val value: String,
    val queryComparator: Comparator,
    val negated: Boolean,
) : QueryNode
