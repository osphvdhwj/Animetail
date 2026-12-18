package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserSortFoldersIgnoreSizeAvailabilityTest {
 private data class Item(val name:String,val folder:Boolean,val size:Long,val known:Boolean)
 @Test fun foldersRemainFirstAndAlphabetical(){val items=listOf(Item("z-folder",true,0,false),Item("unknown",0,false),Item("a-folder",true,0,false));val result=LocalMediaBrowserSort.sort(items,{it.folder},{it.name},{it.size},{1L},"size",{it.known});assertEquals(listOf("a-folder","z-folder","unknown"),result.map{it.name})}
}