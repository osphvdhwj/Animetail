package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserVisibleEntriesSizeSortTest {
 private data class Item(val name:String,val size:Long)
 @Test fun sizeOrderIsPreserved(){val items=listOf(Item("small",2),Item("large",9));val result=LocalMediaBrowserVisibleEntriesPolicy.filterAndSort(items,{true},{true},"size",{false},{it.name},{it.size},{0L});assertEquals(listOf("large","small"),result.map{it.name})}
}