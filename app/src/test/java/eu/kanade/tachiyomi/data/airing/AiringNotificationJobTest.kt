package eu.kanade.tachiyomi.data.airing

import io.kotest.matchers.shouldBe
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
}
