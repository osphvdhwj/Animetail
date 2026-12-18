package eu.kanade.tachiyomi.ui.more

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Separate durable journal for local file operations.
 *
 * It intentionally does not share the anime/manga SQLDelight schema: file operations
 * have a different lifecycle and must remain independently recoverable.
 */
internal class LocalFileOperationStore(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    data class Operation(
        val id: String,
        val type: String,
        val state: String,
        val treeUri: String,
        val sourceUris: String,
        val completed: Int,
        val total: Int,
        val error: String?,
        val createdAt: Long,
        val updatedAt: Long,
    )

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE operations (
                id TEXT PRIMARY KEY NOT NULL,
                type TEXT NOT NULL,
                state TEXT NOT NULL,
                tree_uri TEXT NOT NULL,
                source_uris TEXT NOT NULL,
                completed INTEGER NOT NULL DEFAULT 0,
                total INTEGER NOT NULL DEFAULT 0,
                error TEXT,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE operation_sources (
                operation_id TEXT NOT NULL,
                source_uri TEXT NOT NULL,
                completed INTEGER NOT NULL DEFAULT 0,
                destination_name TEXT,
                PRIMARY KEY (operation_id, source_uri),
                FOREIGN KEY (operation_id) REFERENCES operations(id) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX operations_updated_at_idx ON operations(updated_at DESC)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Version 1 is the first dedicated file-operation journal.
    }

    @Synchronized
    fun ensureOperation(
        id: String,
        type: String,
        treeUri: String,
        sourceUris: List<String>,
    ) {
        require(LocalFileOperationRequest.isValid(treeUri, sourceUris, type, id)) {
            "A file operation requires a valid ID, a content destination, a supported type, and unique content source URIs."
        }
        val normalizedSources = sourceUris
        val serializedSources = normalizedSources.joinToString("\n")
        val now = System.currentTimeMillis()
        val db = writableDatabase
        db.beginTransaction()
        try {
            val values = ContentValues().apply {
                put("id", id)
                put("type", type)
                put("state", "queued")
                put("tree_uri", treeUri)
                put("source_uris", serializedSources)
                put("total", normalizedSources.size)
                put("created_at", now)
                put("updated_at", now)
            }
            val inserted = db.insertWithOnConflict(
                "operations",
                null,
                values,
                SQLiteDatabase.CONFLICT_IGNORE,
            )
            if (inserted == -1L) {
                val existing = db.query(
                    "operations",
                    arrayOf("type", "tree_uri", "source_uris", "total"),
                    "id = ?",
                    arrayOf(id),
                    null,
                    null,
                    null,
                ).use { cursor ->
                    check(cursor.moveToFirst()) {
                        "Could not find the existing file operation in the journal."
                    }
                    listOf(
                        cursor.getString(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getInt(3).toString(),
                    )
                }
                check(
                    existing[0] == type &&
                        existing[1] == treeUri &&
                        existing[2] == serializedSources &&
                        existing[3] == normalizedSources.size.toString(),
                ) {
                    "The operation ID is already associated with different files or a different destination."
                }
            }
            normalizedSources.forEach { uri ->
                val source = ContentValues().apply {
                    put("operation_id", id)
                    put("source_uri", uri)
                }
                db.insertWithOnConflict("operation_sources", null, source, SQLiteDatabase.CONFLICT_IGNORE)
            }
            val journaledSources = buildSet {
                db.query(
                    "operation_sources",
                    arrayOf("source_uri"),
                    "operation_id = ?",
                    arrayOf(id),
                    null,
                    null,
                    null,
                ).use { cursor ->
                    while (cursor.moveToNext()) add(cursor.getString(0))
                }
            }
            check(journaledSources == normalizedSources.toSet()) {
                "The operation journal source rows do not match the operation's source list."
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /**
     * Changes the destination for a permission-blocked operation.
     *
     * Completion markers and reserved names belong to a particular destination. If the
     * user chooses a different folder, reset both in the same transaction so the worker
     * cannot skip files copied only into the old folder or reuse old collision names.
     *
     * @return true when the destination changed and progress was reset.
     */
    @Synchronized
    fun updateDestination(id: String, treeUri: String): Boolean {
        require(Uri.parse(treeUri).scheme == "content") {
            "File operation destination must be a content URI."
        }
        val db = writableDatabase
        db.beginTransaction()
        try {
            val current = db.query(
                "operations",
                arrayOf("tree_uri", "total", "state"),
                "id = ?",
                arrayOf(id),
                null,
                null,
                null,
                "1",
            ).use { cursor ->
                check(cursor.moveToFirst()) {
                    "Cannot update the destination for a missing file operation."
                }
                Triple(cursor.getString(0), cursor.getInt(1), cursor.getString(2))
            }
            check(LocalFileOperationDestinationPolicy.canChangeDestination(current.third)) {
                "Only a permission-blocked file operation can change its destination."
            }
            val resetProgress = LocalFileOperationDestinationPolicy.requiresProgressReset(current.first, treeUri)
            val now = System.currentTimeMillis()
            val values = ContentValues().apply {
                put("tree_uri", treeUri)
                put("updated_at", now)
                if (resetProgress) put("completed", 0)
            }
            val updated = db.update("operations", values, "id = ?", arrayOf(id))
            check(updated == 1) {
                "Cannot update the destination for a missing file operation."
            }
            if (resetProgress) {
                val sourceCount = db.compileStatement(
                    "SELECT COUNT(*) FROM operation_sources WHERE operation_id = ?",
                ).use { statement ->
                    statement.bindString(1, id)
                    statement.simpleQueryForLong().toInt()
                }
                check(sourceCount == current.second) {
                    "Cannot reset progress because the operation source journal is incomplete."
                }
                db.update(
                    "operation_sources",
                    ContentValues().apply {
                        put("completed", 0)
                        putNull("destination_name")
                    },
                    "operation_id = ?",
                    arrayOf(id),
                )
            }
            db.setTransactionSuccessful()
            return resetProgress
        } finally {
            db.endTransaction()
        }
    }

    /** Names reserved by other sources in this operation, used before selecting a new name. */
    @Synchronized
    fun getReservedDestinationNames(id: String, excludingSourceUri: String): Set<String> {
        val names = linkedSetOf<String>()
        readableDatabase.query(
            "operation_sources",
            arrayOf("destination_name"),
            "operation_id = ? AND source_uri != ? AND destination_name IS NOT NULL AND destination_name != ''",
            arrayOf(id, excludingSourceUri),
            null,
            null,
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) names += cursor.getString(0)
        }
        return names
    }

    @Synchronized
    fun getDestinationName(id: String, sourceUri: String): String? {
        readableDatabase.query(
            "operation_sources",
            arrayOf("destination_name"),
            "operation_id = ? AND source_uri = ?",
            arrayOf(id, sourceUri),
            null,
            null,
            null,
        ).use { cursor ->
            if (cursor.moveToFirst()) return cursor.getString(0)
        }
        return null
    }

    @Synchronized
    fun reserveDestinationName(id: String, sourceUri: String, destinationName: String) {
        require(destinationName.isNotBlank()) { "A destination name cannot be blank." }
        val db = writableDatabase
        db.beginTransaction()
        try {
            val existingName = db.query(
                "operation_sources",
                arrayOf("destination_name"),
                "operation_id = ? AND source_uri = ?",
                arrayOf(id, sourceUri),
                null,
                null,
                null,
            ).use { cursor ->
                check(cursor.moveToFirst()) {
                    "Cannot reserve a destination name for a source missing from the operation journal."
                }
                cursor.getString(0)
            }
            check(LocalFileOperationReservationPolicy.canKeepReservation(existingName, destinationName)) {
                "A source cannot change its reserved destination name during an operation."
            }
            val reservations = linkedMapOf<String, String>()
            db.query(
                "operation_sources",
                arrayOf("source_uri", "destination_name"),
                "operation_id = ? AND destination_name IS NOT NULL AND destination_name != ''",
                arrayOf(id),
                null,
                null,
                null,
            ).use { cursor ->
                while (cursor.moveToNext()) reservations[cursor.getString(0)] = cursor.getString(1)
            }
            check(LocalFileOperationReservationPolicy.isAvailable(sourceUri, destinationName, reservations)) {
                "The destination name is already reserved by another source in this operation."
            }
            if (existingName.isNullOrBlank()) {
                val values = ContentValues().apply { put("destination_name", destinationName) }
                val updated = db.update(
                    "operation_sources",
                    values,
                    "operation_id = ? AND source_uri = ? AND (destination_name IS NULL OR destination_name = '')",
                    arrayOf(id, sourceUri),
                )
                check(updated == 1) {
                    "Could not reserve the destination name in the operation journal."
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    @Synchronized
    fun updateDestinationName(id: String, sourceUri: String, destinationName: String) {
        require(destinationName.isNotBlank()) { "A destination name cannot be blank." }
        val db = writableDatabase
        db.beginTransaction()
        try {
            val exists = db.query(
                "operation_sources",
                arrayOf("source_uri"),
                "operation_id = ? AND source_uri = ?",
                arrayOf(id, sourceUri),
                null,
                null,
                null,
            ).use { it.moveToFirst() }
            check(exists) {
                "Cannot update the destination name for a source missing from the operation journal."
            }
            val reservations = linkedMapOf<String, String>()
            db.query(
                "operation_sources",
                arrayOf("source_uri", "destination_name"),
                "operation_id = ? AND destination_name IS NOT NULL AND destination_name != ''",
                arrayOf(id),
                null,
                null,
                null,
            ).use { cursor ->
                while (cursor.moveToNext()) reservations[cursor.getString(0)] = cursor.getString(1)
            }
            check(LocalFileOperationReservationPolicy.isAvailable(sourceUri, destinationName, reservations)) {
                "The provider-assigned destination name conflicts with another source in this operation."
            }
            val values = ContentValues().apply { put("destination_name", destinationName) }
            val updated = db.update(
                "operation_sources",
                values,
                "operation_id = ? AND source_uri = ?",
                arrayOf(id, sourceUri),
            )
            check(updated == 1) {
                "Cannot update the destination name for a source missing from the operation journal."
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    @Synchronized
    fun markSourceCompleted(id: String, sourceUri: String, destinationName: String) {
        require(destinationName.isNotBlank()) { "A completed source must have a destination name." }
        val db = writableDatabase
        db.beginTransaction()
        try {
            val journaled = db.query(
                "operation_sources",
                arrayOf("completed", "destination_name"),
                "operation_id = ? AND source_uri = ?",
                arrayOf(id, sourceUri),
                null,
                null,
                null,
            ).use { cursor ->
                if (!cursor.moveToFirst()) null else cursor.getInt(0) to cursor.getString(1)
            }
            check(
                journaled != null && LocalFileOperationCompletionPolicy.canMarkCompleted(
                    alreadyCompleted = journaled.first == 1,
                    reservedName = journaled.second,
                    completedName = destinationName,
                ),
            ) {
                "Cannot complete a source unless its destination name matches its journaled reservation."
            }
            val source = ContentValues().apply {
                put("completed", 1)
                put("destination_name", destinationName)
            }
            val updated = db.update(
                "operation_sources",
                source,
                "operation_id = ? AND source_uri = ?",
                arrayOf(id, sourceUri),
            )
            check(updated == 1) {
                "Cannot mark a source complete because it is missing from the operation journal."
            }
            refreshProgress(db, id)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    @Synchronized
    fun updateState(id: String, state: String, error: String? = null) {
        require(state in VALID_STATES) { "Unsupported local file operation state: $state" }
        val db = writableDatabase
        db.beginTransaction()
        try {
            val currentState = db.query(
                "operations",
                arrayOf("state"),
                "id = ?",
                arrayOf(id),
                null,
                null,
                null,
                "1",
            ).use { cursor ->
                check(cursor.moveToFirst()) {
                    "Cannot update an operation that is missing from the file-operation journal."
                }
                cursor.getString(0)
            }
            check(LocalFileOperationStateTransitionPolicy.canTransition(currentState, state)) {
                "Invalid local file operation state transition: $currentState -> $state"
            }
            val values = ContentValues().apply {
                put("state", state)
                put("error", error)
                put("updated_at", System.currentTimeMillis())
            }
            val updated = db.update("operations", values, "id = ?", arrayOf(id))
            check(updated == 1) {
                "Cannot update an operation that is missing from the file-operation journal."
            }
            // Keep the operation summary in sync with its source rows in the same commit.
            refreshProgress(db, id)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    @Synchronized
    fun deleteOperation(id: String) {
        require(id.isNotBlank()) { "File operation ID cannot be blank." }
        val db = writableDatabase
        db.beginTransaction()
        try {
            // operation_sources is removed by the declared ON DELETE CASCADE constraint.
            // Treat a stale/missing history entry as an error instead of reporting a
            // successful deletion while leaving the caller's UI out of sync.
            val deleted = db.delete("operations", "id = ?", arrayOf(id))
            check(deleted == 1) {
                "Cannot remove a file operation that is missing from the journal."
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    @Synchronized
    fun getCompletedSources(id: String): MutableSet<String> {
        val completed = linkedSetOf<String>()
        readableDatabase.query(
            "operation_sources",
            arrayOf("source_uri"),
            "operation_id = ? AND completed = 1",
            arrayOf(id),
            null,
            null,
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) completed += cursor.getString(0)
        }
        return completed
    }

    @Synchronized
    fun getOperation(id: String): Operation? {
        if (id.isBlank()) return null
        return readableDatabase.query(
            "operations",
            arrayOf("id", "type", "state", "tree_uri", "source_uris", "completed", "total", "error", "created_at", "updated_at"),
            "id = ?",
            arrayOf(id),
            null,
            null,
            null,
            "1",
        ).use { cursor ->
            if (!cursor.moveToFirst()) null else Operation(
                id = cursor.getString(0),
                type = cursor.getString(1),
                state = cursor.getString(2),
                treeUri = cursor.getString(3),
                sourceUris = cursor.getString(4),
                completed = cursor.getInt(5),
                total = cursor.getInt(6),
                error = cursor.getString(7),
                createdAt = cursor.getLong(8),
                updatedAt = cursor.getLong(9),
            )
        }
    }

    @Synchronized
    fun getOperations(limit: Int = 100): List<Operation> {
        val result = mutableListOf<Operation>()
        readableDatabase.query(
            "operations",
            arrayOf("id", "type", "state", "tree_uri", "source_uris", "completed", "total", "error", "created_at", "updated_at"),
            null,
            null,
            null,
            null,
            "updated_at DESC",
            limit.coerceIn(1, 500).toString(),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += Operation(
                    id = cursor.getString(0),
                    type = cursor.getString(1),
                    state = cursor.getString(2),
                    treeUri = cursor.getString(3),
                    sourceUris = cursor.getString(4),
                    completed = cursor.getInt(5),
                    total = cursor.getInt(6),
                    error = cursor.getString(7),
                    createdAt = cursor.getLong(8),
                    updatedAt = cursor.getLong(9),
                )
            }
        }
        return result
    }

    private fun refreshProgress(db: SQLiteDatabase, id: String) {
        val completed = db.compileStatement(
            "SELECT COUNT(*) FROM operation_sources WHERE operation_id = ? AND completed = 1",
        ).use { statement ->
            statement.bindString(1, id)
            statement.simpleQueryForLong().toInt()
        }
        val values = ContentValues().apply {
            put("completed", completed)
            put("updated_at", System.currentTimeMillis())
        }
        val updated = db.update("operations", values, "id = ?", arrayOf(id))
        check(updated == 1) { "Cannot refresh progress for missing operation: $id" }
    }

    companion object {
        private val VALID_STATES = setOf(
            "queued",
            "running",
            "needs_permission",
            "interrupted",
            "awaiting_delete_consent",
            "deletion_declined",
            "completed",
            "cancelled",
            "failed",
        )

        private const val DATABASE_NAME = "local_file_operations.db"
        private const val DATABASE_VERSION = 1
    }
}
