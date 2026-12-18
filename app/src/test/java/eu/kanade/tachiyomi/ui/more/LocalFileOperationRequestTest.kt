package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationRequestTest {
    @Test fun acceptsUniqueContentUrisForCopyAndMove() {
        val valid = listOf("content://media/external/video/1", "content://media/external/video/2")
        assertTrue(LocalFileOperationRequest.isValid("content://tree/root", valid, "copy", "operation-1"))
        assertTrue(LocalFileOperationRequest.isValid("content://tree/root", valid, "move", "operation-2"))
    }

    @Test fun rejectsInvalidOrDuplicateRequestsBeforeScheduling() {
        assertFalse(LocalFileOperationRequest.isValid("file:///storage", listOf("content://source/1"), "copy", "id"))
        assertFalse(LocalFileOperationRequest.isValid("content://tree/root", emptyList(), "copy", "id"))
        assertFalse(LocalFileOperationRequest.isValid("content://tree/root", listOf("content://source/1", "content://source/1"), "copy", "id"))
        assertFalse(LocalFileOperationRequest.isValid("content://tree/root", listOf("content://source/1"), "delete", "id"))
        assertFalse(LocalFileOperationRequest.isValid("content://tree/root", listOf("content://source/1"), "move", " "))
    }
}
