package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserSortUnknownSizeLastTest {
 private data class Item(val name:String,val size:Long,val known:Boolean)
 @Test fun unavailableSizeIsLastInDescendingSort(){val items=listOf(Item("unknown",0,false),Item("small",2,true),Item("large",9,true));val result=LocalMediaBrowserSort.sort(items,{false},{it.name},{it.size},{1L},"size",{it.known});assertEquals(listOf("large","small","unknown"),result.map{it.name})}
}