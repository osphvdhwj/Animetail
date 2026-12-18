package eu.kanade.tachiyomi.ui.more
import org.junit.Test
class LocalVideoThumbnailPolicyInvalidTest { @Test(expected=IllegalArgumentException::class) fun rejectsBlankUri() { LocalVideoThumbnailPolicy.cacheKey(" ",640,360) } }