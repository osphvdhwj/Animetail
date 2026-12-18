package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserSortSmallestKnownZeroFirstTest {
 private data class Item(val name:String,val size:Long,val known:Boolean)
 @Test fun knownZeroByteFileIsSmallest(){val items=listOf(Item("unknown",0,false),Item("small",2,true),Item("zero",0,true));val result=LocalMediaBrowserSort.sort(items,{false},{it.name},{it.size},{1L},"smallest",{it.known});assertEquals(listOf("zero","small","unknown"),result.map{it.name})}
}