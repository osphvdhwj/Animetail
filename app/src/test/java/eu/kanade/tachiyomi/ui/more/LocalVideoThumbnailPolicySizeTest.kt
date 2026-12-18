package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertNotEquals
import org.junit.Test
class LocalVideoThumbnailPolicySizeTest { @Test fun differentSizesUseDifferentKeys() { assertNotEquals(LocalVideoThumbnailPolicy.cacheKey("content://a",320,180),LocalVideoThumbnailPolicy.cacheKey("content://a",640,360)) } }