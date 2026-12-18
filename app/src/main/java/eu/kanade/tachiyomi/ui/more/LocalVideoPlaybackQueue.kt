package eu.kanade.tachiyomi.ui.more

/** Pure queue transformations shared by the local media browser and player entry point. */
internal object LocalVideoPlaybackQueue {
    fun build(current: String, candidates: Iterable<String>, includeFollowing: Boolean = true): List<String> {
        if (current.isBlank()) return emptyList()
        if (!includeFollowing) return listOf(current)
        return (sequenceOf(current) + candidates.asSequence())
            .filter(String::isNotBlank)
            .distinct()
            .toList()
    }

    fun selectedInVisibleOrder(visible: List<String>, selected: Set<String>): List<String> =
        visible.filter { it in selected }.distinct()

    fun append(queue: List<String>, additions: Iterable<String>): List<String> =
        (queue.asSequence() + additions.asSequence())
            .filter(String::isNotBlank)
            .distinct()
            .toList()

    fun move(queue: List<String>, from: Int, to: Int): List<String> {
        if (from !in queue.indices || to !in queue.indices || from == to) return queue.toList()
        return queue.toMutableList().apply { add(to, removeAt(from)) }
    }

    fun remove(queue: List<String>, indices: Set<Int>): List<String> =
        queue.filterIndexed { index, _ -> index !in indices }
}
