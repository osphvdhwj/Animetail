package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoThumbnailPolicyNormalizationTest { @Test fun oversizedDimensionsAreNormalizedInKey() { assertEquals("u#2048x360",LocalVideoThumbnailPolicy.cacheKey("u",5000,360)) } }