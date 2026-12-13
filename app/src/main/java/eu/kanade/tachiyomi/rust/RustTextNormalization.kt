package eu.kanade.tachiyomi.rust

/** Shared text-normalization primitives used by Kotlin fallback implementations. */
internal object RustTextNormalization {
internal fun stripBalancedBrackets(input: String): String {
    val skip = BooleanArray(input.length)
    val stack = ArrayList<Pair<Char, Int>>()

    for (idx in input.indices) {
        when (val ch = input[idx]) {
            '[', '(' -> stack.add(ch to idx)
            ']' -> {
                val pos = stack.indexOfLast { it.first == '[' }
                if (pos >= 0) {
                    val start = stack[pos].second
                    while (stack.size > pos) stack.removeAt(stack.lastIndex)
                    for (i in start..idx) skip[i] = true
                }
            }
            ')' -> {
                val pos = stack.indexOfLast { it.first == '(' }
                if (pos >= 0) {
                    val start = stack[pos].second
                    while (stack.size > pos) stack.removeAt(stack.lastIndex)
                    for (i in start..idx) skip[i] = true
                }
            }
        }
    }

    return buildString(input.length) {
        for (idx in input.indices) {
            if (!skip[idx]) append(input[idx])
        }
    }
}
}
