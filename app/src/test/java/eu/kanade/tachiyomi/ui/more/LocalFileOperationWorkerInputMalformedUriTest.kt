package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocalFileOperationWorkerInputMalformedUriTest {
    @Test fun rejectsMalformedUri() {
        assertNull(LocalFileOperationRequest.parseSourceUris(arrayOf("not a uri")))
    }
}
