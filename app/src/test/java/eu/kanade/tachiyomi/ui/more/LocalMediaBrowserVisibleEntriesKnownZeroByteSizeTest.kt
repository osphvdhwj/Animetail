package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserVisibleEntriesKnownZeroByteSizeTest {
 private data class Item(val name:String,val size:Long,val known:Boolean)
 @Test fun knownZeroByteSurvivesVisibleSortAsKnown(){val items=listOf(Item("unknown",0,false),Item("zero",0,true),Item("large",4,true));val result=LocalMediaBrowserVisibleEntriesPolicy.filterAndSort(items,{true},{true},"size",{false},{it.name},{it.size},{1L},{it.known});assertEquals(listOf("large","zero","unknown"),result.map{it.name})}
}