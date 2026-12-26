package eu.kanade.tachiyomi.source

import java.util.concurrent.atomic.AtomicReference

/**
 * Atomic snapshot of persisted stub sources. Replacing the database snapshot removes deleted rows
 * without exposing an intermediate empty/partially-rebuilt map to source lookups.
 */
internal class StubSourceSnapshot<T>(private val idOf: (T) -> Long) {
    private val snapshot = AtomicReference<Map<Long, T>>(emptyMap())

    fun replace(items: Collection<T>) {
        snapshot.set(items.associateBy(idOf))
    }

    fun get(id: Long): T? = snapshot.get()[id]

    fun values(): Collection<T> = snapshot.get().values
}
