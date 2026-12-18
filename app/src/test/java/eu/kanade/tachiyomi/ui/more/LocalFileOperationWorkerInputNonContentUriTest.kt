package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocalFileOperationWorkerInputNonContentUriTest {
    @Test fun rejectsNonContentUri() {
        assertNull(LocalFileOperationRequest.parseSourceUris(arrayOf("file:///storage/emulated/0/video.mp4")))
    }
}
