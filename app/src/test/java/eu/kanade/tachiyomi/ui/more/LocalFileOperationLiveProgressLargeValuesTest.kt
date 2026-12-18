package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationLiveProgressLargeValuesTest {
    @Test fun validatesAndFormatsProgress() {
        val p = LocalFileOperationLiveProgress.create(Long.MAX_VALUE, Long.MAX_VALUE, "large.bin")!!
        assertEquals(1f, p.fraction, 0.0001f)
    }
}
