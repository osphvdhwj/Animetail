package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoThumbnailPolicyStableTest { @Test fun sameInputsProduceSameKey() { assertEquals(LocalVideoThumbnailPolicy.cacheKey("u",1280,720),LocalVideoThumbnailPolicy.cacheKey("u",1280,720)) } }