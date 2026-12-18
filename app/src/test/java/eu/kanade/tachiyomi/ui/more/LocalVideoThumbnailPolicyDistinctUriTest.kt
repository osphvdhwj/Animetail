package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertNotEquals
import org.junit.Test
class LocalVideoThumbnailPolicyDistinctUriTest { @Test fun differentUrisNeverShareKey() { assertNotEquals(LocalVideoThumbnailPolicy.cacheKey("content://a",640,360),LocalVideoThumbnailPolicy.cacheKey("content://b",640,360)) } }