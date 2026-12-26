package eu.kanade.tachiyomi.data.track.bangumi

import eu.kanade.tachiyomi.data.track.bangumi.dto.BGMOAuth
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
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
        val secondThread = AtomicReference<Thread>()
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
                secondThread.set(Thread.currentThread())
                secondAttempting.countDown()
                state.currentOrRefresh { refresh() }
            }
            assertEquals(true, secondAttempting.await(5, TimeUnit.SECONDS))

            val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
            while (secondThread.get()?.state != Thread.State.BLOCKED && System.nanoTime() < deadline) {
                Thread.yield()
            }
            assertEquals(Thread.State.BLOCKED, secondThread.get()?.state)
            assertEquals(1, refreshCount.get())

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
            createdAt = 1L,
            expiresIn = 7_200L,
            refreshToken = "refresh-token",
        )

        state.setAuth(fresh)

        val current = state.currentOrRefresh { error("Should not refresh a valid token") }
        assertEquals("fresh-access", current.accessToken)
        assertNotNull(persisted.single())
        assertEquals("fresh-access", persisted.single()?.accessToken)
        assertEquals(current.createdAt, persisted.single()?.createdAt)
        assertEquals(false, current.isExpired())
    }
}
