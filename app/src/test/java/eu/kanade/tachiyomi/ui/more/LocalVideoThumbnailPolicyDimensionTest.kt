package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoThumbnailPolicyDimensionTest { @Test fun clampsDimensions() { assertEquals(1,LocalVideoThumbnailPolicy.normalizeDimension(-10)); assertEquals(2048,LocalVideoThumbnailPolicy.normalizeDimension(9000)) } @Test fun preservesNormalDimensions() { assertEquals(720,LocalVideoThumbnailPolicy.normalizeDimension(720)) } }