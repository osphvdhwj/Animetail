package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserNavigationBreadcrumbTest {
 @Test fun breadcrumbJumpsToSelectedAncestor() { assertEquals(listOf("root","a"), LocalMediaBrowserNavigation.toBreadcrumb(listOf("root","a","b"),1)) }
}