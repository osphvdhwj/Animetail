package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationLiveProgressClampedFractionTest {
    @Test fun validatesAndFormatsProgress() {
        val p = LocalFileOperationLiveProgress.create(150, 100, "a.bin")!!
        assertEquals(1f, p.fraction, 0.0001f)
    }
}
