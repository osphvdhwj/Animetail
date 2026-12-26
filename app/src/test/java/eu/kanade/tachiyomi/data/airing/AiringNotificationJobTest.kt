package eu.kanade.tachiyomi.data.airing

import eu.kanade.tachiyomi.data.notification.notificationPendingIntentData

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test

class AiringNotificationJobTest {

    @Test
    fun `keep an already posted notification key during its airing window`() {
        shouldRememberAiringNotification(alreadyNotified = true, notificationPosted = false) shouldBe true
    }

    @Test
    fun `remember a new key only after a notification is posted`() {
        shouldRememberAiringNotification(alreadyNotified = false, notificationPosted = true) shouldBe true
        shouldRememberAiringNotification(alreadyNotified = false, notificationPosted = false) shouldBe false
    }
    @Test
    fun `airing notifications use a unique tag for each full Anime ID`() {
        assertNotEquals(airingNotificationTag(1L), airingNotificationTag(901L))
        airingNotificationTag(1L) shouldBe "airing:1"
        airingNotificationTag(901L) shouldBe "airing:901"
    }

    @Test
    fun `legacy cleanup matches only untagged Airing notifications in the old modulo ID range`() {
        isLegacyAiringNotification(tag = null, id = -5000, channelId = "airing_channel") shouldBe true
        isLegacyAiringNotification(tag = null, id = -4101, channelId = "airing_channel") shouldBe true

        isLegacyAiringNotification(tag = "airing:901", id = -5000, channelId = "airing_channel") shouldBe false
        isLegacyAiringNotification(tag = null, id = -5000, channelId = "common_channel") shouldBe false
        isLegacyAiringNotification(tag = null, id = -4100, channelId = "airing_channel") shouldBe false
        isLegacyAiringNotification(tag = null, id = -5001, channelId = "airing_channel") shouldBe false
    }

    @Test
    fun `permission denial leaves the airing key eligible for a later granted run`() {
        val deniedPost = canPostAiringNotification(hasPermission = false, notificationsEnabled = true)
        deniedPost shouldBe false
        shouldRememberAiringNotification(alreadyNotified = false, notificationPosted = deniedPost) shouldBe false

        val grantedPost = canPostAiringNotification(hasPermission = true, notificationsEnabled = true)
        grantedPost shouldBe true
        shouldRememberAiringNotification(alreadyNotified = false, notificationPosted = grantedPost) shouldBe true
        shouldRememberAiringNotification(alreadyNotified = true, notificationPosted = false) shouldBe true
    }

    @Test
    fun `disabled app notifications also leave an airing key eligible`() {
        canPostAiringNotification(hasPermission = true, notificationsEnabled = false) shouldBe false
        shouldRememberAiringNotification(
            alreadyNotified = false,
            notificationPosted = canPostAiringNotification(hasPermission = true, notificationsEnabled = false),
        ) shouldBe false
    }

    @Test
    fun `disabled Airing notification channel leaves the key eligible`() {
        canPostAiringNotification(
            hasPermission = true,
            notificationsEnabled = true,
            channelEnabled = false,
        ) shouldBe false
    }

    @Test
    fun `airing PendingIntent data distinguishes Anime IDs with colliding request code hashes`() {
        val firstAnimeId = 1L
        val secondAnimeId = 4_294_967_296L

        assertEquals(firstAnimeId.hashCode(), secondAnimeId.hashCode())
        assertNotEquals(
            notificationPendingIntentData("anime-airing", firstAnimeId),
            notificationPendingIntentData("anime-airing", secondAnimeId),
        )
    }

}
