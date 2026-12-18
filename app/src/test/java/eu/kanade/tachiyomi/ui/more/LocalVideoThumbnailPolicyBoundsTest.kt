package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoThumbnailPolicyBoundsTest { @Test fun zeroDimensionsBecomeOnePixel() { assertEquals("u#1x1",LocalVideoThumbnailPolicy.cacheKey("u",0,0)) } }