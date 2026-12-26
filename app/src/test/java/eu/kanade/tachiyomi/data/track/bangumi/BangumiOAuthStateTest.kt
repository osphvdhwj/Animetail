package eu.kanade.tachiyomi.data.track.bangumi

import eu.kanade.tachiyomi.data.track.bangumi.dto.BGMOAuth
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test

class BangumiOAuthStateTest {

    @Test
    fun `concurrent requests refresh an expired token only once`() {
        val expired = BGMOAuth(
            accessToken = "expired-access",
            createdAt = 1L,
            expiresIn = 1L,
            refreshToken = "refresh-token",
        )
        val state = BangumiOAuthState(expired) {}
        val refreshStarted = CountDownLatch(1)
        val releaseRefresh = CountDownLatch(1)
        val secondAttempting = CountDownLatch(1)
        val refreshCount = AtomicInteger()
        val executor = Executors.newFixedThreadPool(2)

        try {
            val refresh = {
                refreshCount.incrementAndGet()
                refreshStarted.countDown()
                check(releaseRefresh.await(5, TimeUnit.SECONDS))
                BGMOAuth(
                    accessToken = "fresh-access",
                    createdAt = System.currentTimeMillis() / 1000,
                    expiresIn = 7_200L,
                    refreshToken = "rotated-refresh-token",
                )
            }

            val first = executor.submit<BGMOAuth> {
                state.currentOrRefresh { refresh() }
            }
            assertEquals(true, refreshStarted.await(5, TimeUnit.SECONDS))

            val second = executor.submit<BGMOAuth> {
                secondAttempting.countDown()
                state.currentOrRefresh { refresh() }
            }
            assertEquals(true, secondAttempting.await(5, TimeUnit.SECONDS))

            releaseRefresh.countDown()

            assertEquals("fresh-access", first.get(5, TimeUnit.SECONDS).accessToken)
            assertEquals("fresh-access", second.get(5, TimeUnit.SECONDS).accessToken)
            assertEquals(1, refreshCount.get())
        } finally {
            releaseRefresh.countDown()
            executor.shutdownNow()
        }
    }

    @Test
    fun `updated auth is persisted and returned for later requests`() {
        val persisted = mutableListOf<BGMOAuth?>()
        val state = BangumiOAuthState(null) { persisted.add(it) }
        val fresh = BGMOAuth(
            accessToken = "fresh-access",
            createdAt = System.currentTimeMillis() / 1000,
            expiresIn = 7_200L,
            refreshToken = "refresh-token",
        )

        state.setAuth(fresh)

        assertEquals("fresh-access", state.currentOrRefresh { error("Should not refresh a valid token") }.accessToken)
        assertNotNull(persisted.single())
        assertEquals("fresh-access", persisted.single()?.accessToken)
    }
}
