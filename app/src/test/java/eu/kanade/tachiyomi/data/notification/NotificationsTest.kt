package eu.kanade.tachiyomi.data.notification

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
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
    fun `last active child is selected and summary is removed after a fresh empty-group snapshot`() {
        val child = ActiveNotificationIdentity(null, 27, "manga-group", false)
        val summary = ActiveNotificationIdentity(null, -301, "manga-group", true)
        val initial = listOf(child, summary)

        assertEquals(child, findTargetNotificationToDismiss(27, -301, initial))
        assertEquals(summary, findGroupSummaryToDismiss(-301, "manga-group", listOf(summary)))
    }

    @Test
    fun `new child arriving after dismissal snapshot keeps group summary`() {
        val summary = ActiveNotificationIdentity(null, -301, "manga-group", true)
        val otherChild = ActiveNotificationIdentity(null, 28, "manga-group", false)

        assertEquals(
            null,
            findGroupSummaryToDismiss(-301, "manga-group", listOf(summary, otherChild)),
        )
    }

    @Test
    fun `already auto-cancelled child keeps summary while another child remains`() {
        val summary = ActiveNotificationIdentity(null, -301, "manga-group", true)
        val otherChild = ActiveNotificationIdentity(null, 28, "manga-group", false)

        assertEquals(null, findTargetNotificationToDismiss(27, -301, listOf(summary, otherChild)))
        assertEquals(null, findGroupSummaryToDismiss(-301, "manga-group", listOf(summary, otherChild)))
    }

    @Test
    fun `summary is removed when its last child was already auto-cancelled`() {
        val summary = ActiveNotificationIdentity(null, -301, "manga-group", true)

        assertEquals(null, findTargetNotificationToDismiss(27, -301, listOf(summary)))
        assertEquals(summary, findGroupSummaryToDismiss(-301, "manga-group", listOf(summary)))
    }

    @Test
    fun `missing summary only selects a unique active child`() {
        val child = ActiveNotificationIdentity(null, 27, "manga-group", false)
        assertEquals(child, findTargetNotificationToDismiss(27, -301, listOf(child)))
        assertEquals(null, findGroupSummaryToDismiss(-301, "manga-group", listOf(child)))
    }

    @Test
    fun `ambiguous child ID across groups is never selected without a matching summary`() {
        val first = ActiveNotificationIdentity(null, 27, "manga-group", false)
        val second = ActiveNotificationIdentity("other", 27, "anime-group", false)

        assertEquals(null, findTargetNotificationToDismiss(27, null, listOf(first, second)))
    }

    @Test
    fun `same child ID in another group cannot select or cancel the wrong group`() {
        val target = ActiveNotificationIdentity(null, 27, "manga-group", false)
        val otherGroup = ActiveNotificationIdentity("other", 27, "anime-group", false)
        val summary = ActiveNotificationIdentity(null, -301, "manga-group", true)

        assertEquals(target, findTargetNotificationToDismiss(27, -301, listOf(target, otherGroup, summary)))
        assertEquals(
            "manga-group",
            groupKeyForSummaryDismissal(summary, target, listOf(target, otherGroup)),
        )
        assertEquals(
            null,
            groupKeyForSummaryDismissal(summary, null, listOf(otherGroup)),
        )
        assertEquals(
            summary,
            findGroupSummaryToDismiss(-301, "manga-group", listOf(summary, otherGroup)),
        )
    }

    @Test
    fun `child and summary numeric ID collision keeps their exact tagged identities`() {
        val child = ActiveNotificationIdentity("child", -301, "manga-group", false)
        val summary = ActiveNotificationIdentity("summary", -301, "manga-group", true)

        assertEquals(summary, findGroupSummaryById(-301, listOf(child, summary)))
        assertEquals(child, findTargetNotificationToDismiss(-301, -301, listOf(child, summary)))
    }

    @Test
    fun `zero or null group IDs still select only a unique active child`() {
        val child = ActiveNotificationIdentity(null, 27, "manga-group", false)
        assertEquals(child, findTargetNotificationToDismiss(27, 0, listOf(child)))
        assertEquals(child, findTargetNotificationToDismiss(27, null, listOf(child)))
        assertEquals(null, findGroupSummaryToDismiss(0, "manga-group", listOf(child)))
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

    @Test
    fun `library update posts and grouped dismissals share one critical section`() {
        val firstEntered = java.util.concurrent.CountDownLatch(1)
        val releaseFirst = java.util.concurrent.CountDownLatch(1)
        val secondAttempting = java.util.concurrent.CountDownLatch(1)
        val secondEntered = java.util.concurrent.CountDownLatch(1)

        val first = Thread {
            LibraryUpdateNotificationLock.withLock {
                firstEntered.countDown()
                releaseFirst.await()
            }
        }
        val second = Thread {
            secondAttempting.countDown()
            LibraryUpdateNotificationLock.withLock {
                secondEntered.countDown()
            }
        }

        first.start()
        try {
            assertTrue(firstEntered.await(2, java.util.concurrent.TimeUnit.SECONDS))
            second.start()
            assertTrue(secondAttempting.await(2, java.util.concurrent.TimeUnit.SECONDS))
            assertFalse(secondEntered.await(50, java.util.concurrent.TimeUnit.MILLISECONDS))
        } finally {
            releaseFirst.countDown()
        }

        assertTrue(secondEntered.await(2, java.util.concurrent.TimeUnit.SECONDS))
        first.join(2_000)
        second.join(2_000)
    }

    @Test
    fun `pending grouped posts keep the summary protected until child posting completes`() {
        LibraryUpdateNotificationLock.beginPost("manga-group") {}
        LibraryUpdateNotificationLock.beginPost("manga-group") {}

        try {
            assertTrue(LibraryUpdateNotificationLock.isPosting("manga-group"))
            LibraryUpdateNotificationLock.finishPost("manga-group") {}
            assertTrue(LibraryUpdateNotificationLock.isPosting("manga-group"))
            LibraryUpdateNotificationLock.finishPost("manga-group") {}
            assertFalse(LibraryUpdateNotificationLock.isPosting("manga-group"))
        } finally {
            LibraryUpdateNotificationLock.finishPost("manga-group") {}
            LibraryUpdateNotificationLock.finishPost("manga-group") {}
        }
    }

    @Test
    fun `backup share PendingIntent data preserves full URI when request code hashes collide`() {
        val firstUri = "content://backup-provider/export/Aa"
        val secondUri = "content://backup-provider/export/BB"

        assertEquals(firstUri.hashCode(), secondUri.hashCode())
        assertNotEquals(
            backupSharePendingIntentData(firstUri),
            backupSharePendingIntentData(secondUri),
        )
    }

}
