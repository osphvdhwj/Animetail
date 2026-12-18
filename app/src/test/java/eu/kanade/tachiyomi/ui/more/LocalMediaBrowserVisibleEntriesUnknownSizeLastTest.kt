package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserVisibleEntriesUnknownSizeLastTest {
 private data class Item(val name:String,val size:Long,val known:Boolean)
 @Test fun unavailableMetadataDoesNotBecomeZeroByte(){val items=listOf(Item("missing",0,false),Item("actual-zero",0,true));val result=LocalMediaBrowserVisibleEntriesPolicy.filterAndSort(items,{true},{true},"smallest",{false},{it.name},{it.size},{1L},{it.known});assertEquals(listOf("actual-zero","missing"),result.map{it.name})}
}