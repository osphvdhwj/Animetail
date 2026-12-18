package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalVideoRecentHistoryPolicyOrderTest {
 @Test fun preservesExistingOrderWhenRecordingDifferentItem() { assertEquals(listOf("new","first","second"), LocalVideoRecentHistoryPolicy.parse(LocalVideoRecentHistoryPolicy.record("1|first|A\n2|second|B","new","N",3)).map { it.encodedUri }) }
}