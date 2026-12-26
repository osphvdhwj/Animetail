package eu.kanade.tachiyomi.ui.more

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ForegroundInfo
import androidx.work.ForegroundUpdater
import androidx.work.ListenableWorker
import androidx.work.ProgressUpdater
import androidx.work.testing.TestWorkerBuilder
import com.google.common.util.concurrent.ListenableFuture
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class LocalVideoCopyWorkerSafIntegrationTest {

    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().context

    @Before
    fun setUp() {
        FakeSafDocumentsProvider.reset(SOURCE_BYTES)
    }

    @Test
    fun copiesSourceThroughDocumentsContractAndCommitsJournal() {
        val operationId = UUID.randomUUID().toString()

        val result = newWorker(operationId).doWork()

        assertTrue(result is ListenableWorker.Result.Success)
        val destination = FakeSafDocumentsProvider.destinationDocuments().single()
        assertEquals("sample.mp4", destination.name)
        assertArrayEquals(SOURCE_BYTES, destination.bytes)
        val store = LocalFileOperationStore(context)
        try {
            assertEquals(setOf(FakeSafDocumentsProvider.sourceUri().toString()), store.getCompletedSources(operationId))
            assertEquals("completed", store.getOperation(operationId)?.state)
        } finally {
            store.close()
        }
    }

    @Test
    fun truncatedProviderWriteIsRejectedAndTemporaryDocumentIsDeleted() {
        FakeSafDocumentsProvider.truncateOutputAfterBytes = 2
        val operationId = UUID.randomUUID().toString()

        val result = newWorker(operationId).doWork()

        assertTrue(result is ListenableWorker.Result.Retry)
        assertTrue(FakeSafDocumentsProvider.destinationDocuments().isEmpty())
        assertEquals("interrupted", operationState(operationId))
    }

    @Test
    fun renameFailureDeletesTemporaryDocument() {
        FakeSafDocumentsProvider.failRename = true
        val operationId = UUID.randomUUID().toString()

        val result = newWorker(operationId).doWork()

        assertTrue(result is ListenableWorker.Result.Retry)
        assertTrue(FakeSafDocumentsProvider.destinationDocuments().isEmpty())
        assertEquals("interrupted", operationState(operationId))
    }

    @Test
    fun sourceOpenFailureDeletesTemporaryDocument() {
        FakeSafDocumentsProvider.failSourceOpen = true
        val operationId = UUID.randomUUID().toString()

        val result = newWorker(operationId).doWork()

        assertTrue(result is ListenableWorker.Result.Retry)
        assertTrue(FakeSafDocumentsProvider.destinationDocuments().isEmpty())
        assertEquals("interrupted", operationState(operationId))
    }

    @Test
    fun finalDocumentVerificationFailureDeletesPublishedDocument() {
        FakeSafDocumentsProvider.corruptAfterRename = true
        val operationId = UUID.randomUUID().toString()

        val result = newWorker(operationId).doWork()

        assertTrue(result is ListenableWorker.Result.Retry)
        assertTrue(FakeSafDocumentsProvider.destinationDocuments().isEmpty())
        assertEquals("interrupted", operationState(operationId))
    }

    @Test
    fun deleteFailureLeavesArtifactVisibleAndDoesNotMaskCopyFailure() {
        FakeSafDocumentsProvider.truncateOutputAfterBytes = 2
        FakeSafDocumentsProvider.failDelete = true
        val operationId = UUID.randomUUID().toString()

        val result = newWorker(operationId).doWork()

        assertTrue(result is ListenableWorker.Result.Retry)
        val remaining = FakeSafDocumentsProvider.destinationDocuments().single()
        assertTrue(remaining.name.startsWith(".animetail-partial-"))
        assertEquals("interrupted", operationState(operationId))
    }

    @Test
    fun stopDuringSourceReadPersistsInterruptedStateAndRemovesPartial() {
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        FakeSafDocumentsProvider.sourceReadEntered = entered
        FakeSafDocumentsProvider.releaseSourceRead = release
        val operationId = UUID.randomUUID().toString()
        val worker = newWorker(operationId)
        val executor = java.util.concurrent.Executors.newSingleThreadExecutor()
        try {
            val future = executor.submit<ListenableWorker.Result> { worker.doWork() }
            assertTrue("source stream did not open", entered.await(5, TimeUnit.SECONDS))
            worker.stop()
            release.countDown()

            assertTrue(future.get(10, TimeUnit.SECONDS) is ListenableWorker.Result.Retry)
            assertTrue(FakeSafDocumentsProvider.destinationDocuments().isEmpty())
            assertEquals("interrupted", operationState(operationId))
        } finally {
            release.countDown()
            executor.shutdownNow()
        }
    }

    @Test
    fun malformedSqliteJournalFailsBeforeCreatingDestinationDocuments() {
        context.deleteDatabase("local_file_operations.db")
        val database = SQLiteDatabase.openOrCreateDatabase(
            context.getDatabasePath("local_file_operations.db"),
            null,
        )
        database.execSQL("CREATE TABLE operations (id TEXT PRIMARY KEY NOT NULL)")
        database.version = 1
        database.close()
        val operationId = UUID.randomUUID().toString()

        try {
            val result = newWorker(operationId).doWork()
            assertTrue(result is ListenableWorker.Result.Retry)
            assertTrue(FakeSafDocumentsProvider.destinationDocuments().isEmpty())
        } finally {
            context.deleteDatabase("local_file_operations.db")
        }
    }

    private fun newWorker(operationId: String): LocalVideoCopyWorker =
        TestWorkerBuilder<LocalVideoCopyWorker>(
            context = context,
            executor = Executor { it.run() },
            inputData = LocalVideoCopyWorker.input(
                treeUri = FakeSafDocumentsProvider.treeUri().toString(),
                sourceUris = listOf(FakeSafDocumentsProvider.sourceUri().toString()),
                operationId = operationId,
            ),
        )
            .setForegroundUpdater(ImmediateForegroundUpdater)
            .setProgressUpdater(ImmediateProgressUpdater)
            .build()

    private fun operationState(operationId: String): String? {
        val store = LocalFileOperationStore(context)
        return try {
            store.getOperation(operationId)?.state
        } finally {
            store.close()
        }
    }

    private object ImmediateForegroundUpdater : ForegroundUpdater {
        override fun setForegroundAsync(
            context: Context,
            id: UUID,
            foregroundInfo: ForegroundInfo,
        ): ListenableFuture<Void> = ImmediateFuture()
    }

    private object ImmediateProgressUpdater : ProgressUpdater {
        override fun updateProgress(
            context: Context,
            id: UUID,
            data: androidx.work.Data,
        ): ListenableFuture<Void> = ImmediateFuture()
    }

    private class ImmediateFuture : ListenableFuture<Void> {
        override fun addListener(listener: Runnable, executor: Executor) {
            executor.execute(listener)
        }

        override fun cancel(mayInterruptIfRunning: Boolean): Boolean = false
        override fun isCancelled(): Boolean = false
        override fun isDone(): Boolean = true
        override fun get(): Void? = null
        override fun get(timeout: Long, unit: TimeUnit): Void? = null
    }

    companion object {
        private val SOURCE_BYTES = "Animetail SAF integration".toByteArray()
    }
}
