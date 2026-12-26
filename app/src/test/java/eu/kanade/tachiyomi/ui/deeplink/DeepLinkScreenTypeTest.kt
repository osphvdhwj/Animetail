package eu.kanade.tachiyomi.ui.deeplink

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DeepLinkScreenTypeTest {

    @Test
    fun `generic search defaults to Anime`() {
        assertEquals(DeepLinkScreenType.ANIME, resolveDeepLinkScreenType(null))
        assertEquals(DeepLinkScreenType.ANIME, resolveDeepLinkScreenType(""))
    }

    @Test
    fun `explicit media type is preserved`() {
        assertEquals(DeepLinkScreenType.ANIME, resolveDeepLinkScreenType("ANIME"))
        assertEquals(DeepLinkScreenType.MANGA, resolveDeepLinkScreenType("MANGA"))
    }

    @Test
    fun `unknown media type safely defaults to Anime`() {
        assertEquals(DeepLinkScreenType.ANIME, resolveDeepLinkScreenType("UNKNOWN"))
    }
}
