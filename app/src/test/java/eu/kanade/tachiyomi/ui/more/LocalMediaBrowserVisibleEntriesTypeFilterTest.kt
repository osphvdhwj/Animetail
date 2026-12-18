package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserVisibleEntriesTypeFilterTest {
 private data class Item(val name:String,val dir:Boolean,val mime:String)
 @Test fun typeFilterKeepsDirectoriesNavigable(){val items=listOf(Item("Folder",true,"vnd.android.document/directory"),Item("clip.mp4",false,"video/mp4"),Item("cover.jpg",false,"image/jpeg"));val result=LocalMediaBrowserVisibleEntriesPolicy.filterAndSort(items,{LocalMediaBrowserFilter.matches("video",it.mime,it.dir)},{true},"name",{it.dir},{it.name},{0L},{0L});assertEquals(listOf("Folder","clip.mp4"),result.map{it.name})}
}