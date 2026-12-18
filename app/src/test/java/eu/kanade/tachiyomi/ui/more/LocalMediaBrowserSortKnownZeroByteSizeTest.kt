package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserSortKnownZeroByteSizeTest {
 private data class Item(val name:String,val size:Long,val known:Boolean)
 @Test fun knownZeroByteFileSortsBeforeUnknownSize(){val items=listOf(Item("unknown",0,false),Item("zero",0,true),Item("large",5,true));val result=LocalMediaBrowserSort.sort(items,{false},{it.name},{it.size},{1L},"size",{it.known});assertEquals(listOf("large","zero","unknown"),result.map{it.name})}
}