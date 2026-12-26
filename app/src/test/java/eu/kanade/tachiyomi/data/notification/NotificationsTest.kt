package eu.kanade.tachiyomi.data.notification

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.lang.reflect.Modifier

class NotificationsTest {

    private val notificationIds: Map<String, Int> = Notifications::class.java.declaredFields
        .filter {
            it.name.startsWith("ID_") && it.type == Int::class.javaPrimitiveType &&
                Modifier.isStatic(it.modifiers)
        }
        .associate { field -> field.name to field.getInt(null) }

    @Test
    fun `anime and manga skipped entries use different ids`() {
        assertNotEquals(
            Notifications.ID_ANIME_LIBRARY_SKIPPED,
            Notifications.ID_MANGA_LIBRARY_SKIPPED,
        )
    }

    @Test
    fun `notification ids are unique`() {
        assertTrue(notificationIds.size > 2)
        val duplicates = notificationIds.entries
            .groupBy({ it.value }, { it.key })
            .filterValues { it.size > 1 }
        assertTrue(duplicates.isEmpty(), "Colliding notification ids: $duplicates")
    }

    @Test
    fun `notification id extra presence accepts negative and sentinel values`() {
        assertEquals(-42, notificationIdFromExtra(hasExtra = true, value = -42))
        assertEquals(-1, notificationIdFromExtra(hasExtra = true, value = -1))
        assertEquals(0, notificationIdFromExtra(hasExtra = true, value = 0))
        assertNull(notificationIdFromExtra(hasExtra = false, value = -1))
    }

    @Test
    fun `last child dismissal also removes its group summary`() {
        assertEquals(
            listOf(27, -301),
            notificationIdsToDismiss(27, -301, "manga-group", groupNotificationCount = 2),
        )
    }

    @Test
    fun `multiple remaining children keep their group summary`() {
        assertEquals(
            listOf(27),
            notificationIdsToDismiss(27, -301, "manga-group", groupNotificationCount = 3),
        )
    }

    @Test
    fun `missing group metadata only dismisses the child`() {
        assertEquals(listOf(27), notificationIdsToDismiss(27, -301, null, groupNotificationCount = 2))
    }

    @Test
    fun `zero or null group IDs only dismiss the child`() {
        assertEquals(listOf(27), notificationIdsToDismiss(27, 0, "manga-group", groupNotificationCount = 2))
        assertEquals(listOf(27), notificationIdsToDismiss(27, null, "manga-group", groupNotificationCount = 2))
    }

    @Test
    fun `child and summary ID collision is deduplicated`() {
        assertEquals(
            listOf(-301),
            notificationIdsToDismiss(-301, -301, "manga-group", groupNotificationCount = 2),
        )
    }

    @Test
    fun `anime and manga download actions use their own summary IDs`() {
        assertEquals(Notifications.ID_NEW_EPISODES, libraryUpdateGroupSummaryId(isAnime = true))
        assertEquals(Notifications.ID_NEW_CHAPTERS, libraryUpdateGroupSummaryId(isAnime = false))
    }

    @Test
    fun `summary is dismissed when its last child was already auto-cancelled`() {
        assertEquals(
            listOf(27, -301),
            notificationIdsToDismiss(27, -301, "manga-group", groupNotificationCount = 1),
        )
    }

    @Test
    fun `empty group metadata keeps the summary untouched`() {
        assertEquals(listOf(27), notificationIdsToDismiss(27, -301, "", groupNotificationCount = 2))
    }

    @Test
    fun `notification PendingIntent data distinguishes media entry and item identities`() {
        assertNotEquals(
            notificationPendingIntentData("manga-entry", 7L),
            notificationPendingIntentData("anime-entry", 7L),
        )
        assertNotEquals(
            notificationPendingIntentData("manga-reader", 7L, 11L),
            notificationPendingIntentData("manga-reader", 7L, 12L),
        )
        assertEquals(1L.hashCode(), 4_294_967_296L.hashCode())
        assertNotEquals(
            notificationPendingIntentData("manga-entry", 1L),
            notificationPendingIntentData("manga-entry", 4_294_967_296L),
        )
    }

}
