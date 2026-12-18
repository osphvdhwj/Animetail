package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationLiveProgressZeroSizeTest {
    @Test fun validatesAndFormatsProgress() {
        val p = LocalFileOperationLiveProgress.create(12, 0, "a.bin")!!
        assertTrue(p.summary.endsWith("12 B copied"))
    }
}
