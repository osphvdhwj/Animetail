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
    fun `last active child dismissal also removes its matching group summary`() {
        val child = ActiveNotificationIdentity(tag = null, id = 27, groupKey = "manga-group", isGroupSummary = false)
        val summary = ActiveNotificationIdentity(tag = null, id = -301, groupKey = "manga-group", isGroupSummary = true)

        assertEquals(
            listOf(child, summary),
            notificationIdentitiesToDismiss(27, -301, listOf(child, summary)),
        )
    }

    @Test
    fun `multiple remaining children keep their group summary`() {
        val child = ActiveNotificationIdentity(null, 27, "manga-group", false)
        val otherChild = ActiveNotificationIdentity(null, 28, "manga-group", false)
        val summary = ActiveNotificationIdentity(null, -301, "manga-group", true)

        assertEquals(
            listOf(child),
            notificationIdentitiesToDismiss(27, -301, listOf(child, otherChild, summary)),
        )
    }

    @Test
    fun `already auto-cancelled child does not remove summary while another child remains`() {
        val otherChild = ActiveNotificationIdentity(null, 28, "manga-group", false)
        val summary = ActiveNotificationIdentity(null, -301, "manga-group", true)

        assertEquals(
            emptyList<ActiveNotificationIdentity>(),
            notificationIdentitiesToDismiss(27, -301, listOf(otherChild, summary)),
        )
    }

    @Test
    fun `summary is dismissed when its last child was already auto-cancelled`() {
        val summary = ActiveNotificationIdentity(null, -301, "manga-group", true)

        assertEquals(
            listOf(summary),
            notificationIdentitiesToDismiss(27, -301, listOf(summary)),
        )
    }

    @Test
    fun `missing group summary only dismisses a unique active child`() {
        val child = ActiveNotificationIdentity(null, 27, "manga-group", false)
        assertEquals(listOf(child), notificationIdentitiesToDismiss(27, -301, listOf(child)))
    }

    @Test
    fun `ambiguous child ID across groups is never cancelled without a matching summary`() {
        val first = ActiveNotificationIdentity(null, 27, "manga-group", false)
        val second = ActiveNotificationIdentity("other", 27, "anime-group", false)

        assertEquals(
            emptyList<ActiveNotificationIdentity>(),
            notificationIdentitiesToDismiss(27, null, listOf(first, second)),
        )
    }

    @Test
    fun `same child ID in another group cannot cancel the wrong group summary`() {
        val target = ActiveNotificationIdentity(null, 27, "manga-group", false)
        val otherGroup = ActiveNotificationIdentity("other", 27, "anime-group", false)
        val summary = ActiveNotificationIdentity(null, -301, "manga-group", true)

        assertEquals(
            listOf(target),
            notificationIdentitiesToDismiss(27, -301, listOf(target, otherGroup, summary)),
        )
    }

    @Test
    fun `child and summary numeric ID collision preserves distinct tagged identities`() {
        val child = ActiveNotificationIdentity("child", -301, "manga-group", false)
        val summary = ActiveNotificationIdentity("summary", -301, "manga-group", true)

        assertEquals(
            listOf(child, summary),
            notificationIdentitiesToDismiss(-301, -301, listOf(child, summary)),
        )
    }

    @Test
    fun `zero or null group IDs dismiss only a unique active child`() {
        val child = ActiveNotificationIdentity(null, 27, "manga-group", false)
        assertEquals(listOf(child), notificationIdentitiesToDismiss(27, 0, listOf(child)))
        assertEquals(listOf(child), notificationIdentitiesToDismiss(27, null, listOf(child)))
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
