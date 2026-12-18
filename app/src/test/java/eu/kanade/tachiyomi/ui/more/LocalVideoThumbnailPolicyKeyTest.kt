package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoThumbnailPolicyKeyTest { @Test fun includesUriAndDimensions() { assertEquals("content://media/1#640x360", LocalVideoThumbnailPolicy.cacheKey("content://media/1",640,360)) } }