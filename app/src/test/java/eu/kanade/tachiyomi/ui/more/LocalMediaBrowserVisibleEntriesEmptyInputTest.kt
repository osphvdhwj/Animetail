package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertTrue
import org.junit.Test
class LocalMediaBrowserVisibleEntriesEmptyInputTest {
 @Test fun emptyDirectoryReturnsEmptyList(){val result=LocalMediaBrowserVisibleEntriesPolicy.filterAndSort(emptyList<String>(),{true},{true},"name",{false},{it},{0L},{0L});assertTrue(result.isEmpty())}
}