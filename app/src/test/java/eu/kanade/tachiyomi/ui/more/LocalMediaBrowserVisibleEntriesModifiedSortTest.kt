package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserVisibleEntriesModifiedSortTest {
 private data class Item(val name:String,val modified:Long)
 @Test fun recentSortUsesNewestFirst(){val items=listOf(Item("old",1),Item("new",9));val result=LocalMediaBrowserVisibleEntriesPolicy.filterAndSort(items,{true},{true},"recent",{false},{it.name},{0L},{it.modified});assertEquals(listOf("new","old"),result.map{it.name})}
}