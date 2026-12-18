package eu.kanade.tachiyomi.ui.more

import kotlin.test.Test
import kotlin.test.assertEquals

class LocalMediaBrowserFileMetadataAllBlankTest {
    @Test fun returnsNoLabelsWhenEverythingIsBlank() {
        assertEquals(emptyList(), LocalMediaBrowserFileMetadataPolicy.labels(" ", "", null))
    }
}