package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserVisibleEntriesPredicateTest {
 @Test fun bothTypeAndSearchPredicatesMustMatch(){val items=listOf(1,2,3,4);val result=LocalMediaBrowserVisibleEntriesPolicy.filterAndSort(items,{it%2==0},{it>2},"name",{false},{it.toString()},{0L},{0L});assertEquals(listOf(4),result)}
}