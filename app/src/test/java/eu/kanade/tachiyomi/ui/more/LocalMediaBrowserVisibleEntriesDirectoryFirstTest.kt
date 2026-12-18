package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserVisibleEntriesDirectoryFirstTest {
 private data class Item(val name:String,val dir:Boolean,val mime:String="video/mp4",val size:Long=0,val modified:Long=0)
 private fun run(items:List<Item>)=LocalMediaBrowserVisibleEntriesPolicy.filterAndSort(items,{true},{true},"name",{it.dir},{it.name},{it.size},{it.modified})
 @Test fun foldersRemainAheadOfFiles(){val result=run(listOf(Item("z.mp4",false),Item("A",true)));assertEquals(listOf("A","z.mp4"),result.map{it.name})}
}