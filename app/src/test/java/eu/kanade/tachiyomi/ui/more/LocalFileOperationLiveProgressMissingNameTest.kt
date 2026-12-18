package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test

class LocalFileOperationLiveProgressMissingNameTest {
    @Test fun validatesAndFormatsProgress() {
        assertNull(LocalFileOperationLiveProgress.create(10, 100, null))
    }
}
