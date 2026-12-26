package tachiyomi.domain.history.interactor

import java.util.Date

internal fun historyRetentionCutoff(days: Int, nowMillis: Long): Date? {
    if (days !in setOf(30, 60, 90)) return null
    val retentionMillis = days.toLong() * 24L * 60L * 60L * 1000L
    return Date(nowMillis - retentionMillis)
}
