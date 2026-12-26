package eu.kanade.tachiyomi.ui.more

import android.content.res.AssetFileDescriptor
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsProvider
import java.io.ByteArrayOutputStream
import java.io.FileNotFoundException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * In-memory SAF provider registered only in the instrumentation APK.
 * It exercises DocumentsContract's real ContentResolver routing without touching user storage.
 */
class FakeSafDocumentsProvider : DocumentsProvider() {

    override fun onCreate(): Boolean = true

    override fun queryRoots(projection: Array<out String>?): Cursor {
        val columns = projection?.map { it }?.toTypedArray() ?: ROOT_COLUMNS
        return MatrixCursor(columns).apply {
            newRow().apply {
                columns.forEach { column ->
                    add(column, when (column) {
                        DocumentsContract.Root.COLUMN_ROOT_ID -> ROOT_ID
                        DocumentsContract.Root.COLUMN_FLAGS -> DocumentsContract.Root.FLAG_SUPPORTS_CREATE
                        DocumentsContract.Root.COLUMN_TITLE -> "Test documents"
                        DocumentsContract.Root.COLUMN_DOCUMENT_ID -> ROOT_ID
                        DocumentsContract.Root.COLUMN_MIME_TYPES -> DocumentsContract.Document.MIME_TYPE_DIR
                        else -> null
                    })
                }
            }
        }
    }

    override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor {
        val document = documents[documentId] ?: throw FileNotFoundException(documentId)
        val columns = projection?.map { it }?.toTypedArray() ?: DOCUMENT_COLUMNS
        return MatrixCursor(columns).apply { addDocumentRow(this, columns, document) }
    }

    override fun queryChildDocuments(
        parentDocumentId: String,
        projection: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val columns = projection?.map { it }?.toTypedArray() ?: DOCUMENT_COLUMNS
        return MatrixCursor(columns).apply {
            documents.values
                .filter { it.parentId == parentDocumentId }
                .sortedBy { it.displayName }
                .forEach { addDocumentRow(this, columns, it) }
        }
    }

    override fun openDocument(
        documentId: String,
        mode: String,
        signal: CancellationSignal?,
    ): ParcelFileDescriptor {
        val document = documents[documentId] ?: throw FileNotFoundException(documentId)
        if (mode.contains("w")) {
            if (failDestinationOpen) throw FileNotFoundException("Injected destination open failure")
            val pipe = ParcelFileDescriptor.createPipe()
            val completed = CountDownLatch(1)
            pendingWrites[documentId] = completed
            Thread {
                try {
                    val bytes = ByteArrayOutputStream()
                    ParcelFileDescriptor.AutoCloseInputStream(pipe[0]).use { it.copyTo(bytes) }
                    val written = bytes.toByteArray()
                    val limit = truncateOutputAfterBytes
                    document.bytes = if (limit >= 0) written.copyOf(minOf(limit, written.size)) else written
                } finally {
                    completed.countDown()
                }
            }.start()
            return pipe[1]
        }

        if (documentId == SOURCE_ID && failSourceOpen) {
            throw FileNotFoundException("Injected source open failure")
        }
        pendingWrites[documentId]?.await()
        val pipe = ParcelFileDescriptor.createPipe()
        Thread {
            try {
                if (documentId == SOURCE_ID) {
                    sourceReadEntered?.countDown()
                    releaseSourceRead?.await()
                }
                ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]).use { it.write(document.bytes) }
            } catch (_: Exception) {
                runCatching { pipe[1].close() }
            }
        }.start()
        return pipe[0]
    }

    override fun createDocument(parentDocumentId: String, mimeType: String, displayName: String): String {
        if (failCreate) throw FileNotFoundException("Injected create failure")
        if (parentDocumentId != ROOT_ID) throw FileNotFoundException(parentDocumentId)
        val id = "destination-${nextId.incrementAndGet()}"
        documents[id] = FakeDocument(id, parentDocumentId, displayName, mimeType, ByteArray(0))
        return id
    }

    override fun renameDocument(documentId: String, displayName: String): String {
        if (failRename) throw FileNotFoundException("Injected rename failure")
        val document = documents[documentId] ?: throw FileNotFoundException(documentId)
        document.displayName = displayName
        if (corruptAfterRename) document.bytes += byteArrayOf(0x7f)
        return documentId
    }

    override fun deleteDocument(documentId: String) {
        if (failDelete) throw FileNotFoundException("Injected delete failure")
        documents.remove(documentId) ?: throw FileNotFoundException(documentId)
        pendingWrites.remove(documentId)
    }

    private fun addDocumentRow(cursor: MatrixCursor, columns: Array<String>, document: FakeDocument) {
        cursor.newRow().apply {
            columns.forEach { column ->
                add(column, when (column) {
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID -> document.id
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME -> document.displayName
                    DocumentsContract.Document.COLUMN_MIME_TYPE -> document.mimeType
                    DocumentsContract.Document.COLUMN_FLAGS -> if (document.mimeType == DocumentsContract.Document.MIME_TYPE_DIR) {
                        DocumentsContract.Document.FLAG_DIR_SUPPORTS_CREATE
                    } else {
                        DocumentsContract.Document.FLAG_SUPPORTS_WRITE or
                            DocumentsContract.Document.FLAG_SUPPORTS_RENAME or
                            DocumentsContract.Document.FLAG_SUPPORTS_DELETE
                    }
                    DocumentsContract.Document.COLUMN_SIZE -> document.bytes.size.toLong()
                    DocumentsContract.Document.COLUMN_LAST_MODIFIED -> 0L
                    else -> null
                })
            }
        }
    }

    data class Destination(val name: String, val bytes: ByteArray)

    private data class FakeDocument(
        val id: String,
        val parentId: String?,
        @Volatile var displayName: String,
        val mimeType: String,
        @Volatile var bytes: ByteArray,
    )

    companion object {
        const val AUTHORITY = "eu.kanade.tachiyomi.test.documents"
        const val ROOT_ID = "root"
        const val SOURCE_ID = "source"

        private val documents = ConcurrentHashMap<String, FakeDocument>()
        private val pendingWrites = ConcurrentHashMap<String, CountDownLatch>()
        private val nextId = AtomicInteger()

        @Volatile var failSourceOpen = false
        @Volatile var failDestinationOpen = false
        @Volatile var failCreate = false
        @Volatile var failRename = false
        @Volatile var failDelete = false
        @Volatile var corruptAfterRename = false
        @Volatile var truncateOutputAfterBytes = -1
        @Volatile var sourceReadEntered: CountDownLatch? = null
        @Volatile var releaseSourceRead: CountDownLatch? = null

        private val ROOT_COLUMNS = arrayOf(
            DocumentsContract.Root.COLUMN_ROOT_ID,
            DocumentsContract.Root.COLUMN_FLAGS,
            DocumentsContract.Root.COLUMN_TITLE,
            DocumentsContract.Root.COLUMN_DOCUMENT_ID,
            DocumentsContract.Root.COLUMN_MIME_TYPES,
        )
        private val DOCUMENT_COLUMNS = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_FLAGS,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )

        fun reset(sourceBytes: ByteArray = byteArrayOf(1, 2, 3, 4, 5)) {
            documents.clear()
            pendingWrites.clear()
            nextId.set(0)
            documents[ROOT_ID] = FakeDocument(
                ROOT_ID,
                null,
                "Root",
                DocumentsContract.Document.MIME_TYPE_DIR,
                ByteArray(0),
            )
            documents[SOURCE_ID] = FakeDocument(SOURCE_ID, "outside", "sample.mp4", "video/mp4", sourceBytes.copyOf())
            failSourceOpen = false
            failDestinationOpen = false
            failCreate = false
            failRename = false
            failDelete = false
            corruptAfterRename = false
            truncateOutputAfterBytes = -1
            sourceReadEntered = null
            releaseSourceRead = null
        }

        fun destinationDocuments(): List<Destination> =
            documents.values
                .filter { it.parentId == ROOT_ID }
                .map { Destination(it.displayName, it.bytes.copyOf()) }

        fun sourceUri(): Uri = DocumentsContract.buildDocumentUri(AUTHORITY, SOURCE_ID)

        fun treeUri(): Uri = DocumentsContract.buildTreeDocumentUri(AUTHORITY, ROOT_ID)
    }
}
