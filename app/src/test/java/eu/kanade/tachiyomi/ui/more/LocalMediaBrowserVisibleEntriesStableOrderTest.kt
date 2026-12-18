package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserVisibleEntriesStableOrderTest {
 @Test fun caseInsensitiveNameSortIsDeterministic(){val items=listOf("beta","Alpha","charlie");val result=LocalMediaBrowserVisibleEntriesPolicy.filterAndSort(items,{true},{true},"name",{false},{it},{0L},{0L});assertEquals(listOf("Alpha","beta","charlie"),result)}
}