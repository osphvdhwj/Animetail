package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserVisibleEntriesSearchFilterTest {
 @Test fun searchPredicateIsAppliedBeforeSort(){val items=listOf("Beta","Alpha","Gamma");val result=LocalMediaBrowserVisibleEntriesPolicy.filterAndSort(items,{true},{it.contains("a",true)},"name",{false},{it},{0L},{0L});assertEquals(listOf("Alpha","Beta","Gamma"),result)}
}