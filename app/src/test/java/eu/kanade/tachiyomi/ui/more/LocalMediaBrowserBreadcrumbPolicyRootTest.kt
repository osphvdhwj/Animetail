package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserBreadcrumbPolicyRootTest {
 @Test fun rootRemainsVisible() { assertEquals(0, LocalMediaBrowserBreadcrumbPolicy.visibleIndices(12).first()) }
}