package eu.kanade.tachiyomi.data.backup.create

import io.kotest.matchers.shouldBe
import java.io.IOException
import kotlinx.coroutines.CancellationException
import org.junit.jupiter.api.Test

class BackupRetentionPolicyTest {

    private data class Backup(val name: String)

    @Test
    fun `prunes only the oldest backups beyond the retention limit`() {
        val backups = listOf(
            Backup("backup-2026-01"),
            Backup("backup-2026-03"),
            Backup("backup-2026-02"),
            Backup("backup-2026-04"),
        )

        autoBackupFilesToPrune(backups, maxBackups = 3) { it.name } shouldBe listOf(Backup("backup-2026-01"))
    }

    @Test
    fun `keeps every backup when within the retention limit`() {
        val backups = listOf(Backup("backup-2026-01"), Backup("backup-2026-02"))

        autoBackupFilesToPrune(backups, maxBackups = 3) { it.name } shouldBe emptyList()
    }

    @Test
    fun `failed backup cleanup deletes only an unvalidated file`() {
        shouldDeleteIncompleteBackup(isValidated = false) shouldBe true
        shouldDeleteIncompleteBackup(isValidated = true) shouldBe false
    }

    @Test
    fun `failed cleanup reports a false delete result`() {
        var failure: Exception? = null

        cleanupIncompleteBackup(
            file = "backup.tachibk",
            isValidated = false,
            delete = { false },
            onFailure = { failure = it },
        )

        failure?.message shouldBe "Failed to delete incomplete backup file"
    }

    @Test
    fun `validated backup is never deleted during cleanup`() {
        var deleted = false

        cleanupIncompleteBackup(
            file = "backup.tachibk",
            isValidated = true,
            delete = { deleted = true; true },
            onFailure = {},
        )

        deleted shouldBe false
    }

    @Test
    fun `cleanup forwards thrown delete failures`() {
        val error = IOException("provider delete failed")
        var failure: Exception? = null

        cleanupIncompleteBackup(
            file = "backup.tachibk",
            isValidated = false,
            delete = { throw error },
            onFailure = { failure = it },
        )

        failure shouldBe error
    }

    @Test
    fun `validated backup survives a partial rotation failure`() {
        val backups = listOf(
            Backup("backup-2026-01"),
            Backup("backup-2026-02"),
            Backup("backup-2026-03"),
            Backup("backup-2026-04"),
            Backup("backup-2026-05"),
        )
        val deleted = mutableListOf<String>()
        var failure: Exception? = null

        rotateValidatedAutoBackups(
            files = backups,
            maxBackups = 4,
            fileName = { it.name },
            delete = {
                deleted += it.name
                throw IOException("storage delete failed")
            },
            updateTimestamp = {},
            onMaintenanceFailure = { failure = it },
        )

        deleted shouldBe listOf("backup-2026-01")
        backups.last().name in deleted shouldBe false
        failure?.message shouldBe "storage delete failed"
    }

    @Test
    fun `validated backup survives timestamp persistence failure`() {
        val backups = listOf(
            Backup("backup-2026-01"),
            Backup("backup-2026-02"),
            Backup("backup-2026-03"),
            Backup("backup-2026-04"),
            Backup("backup-2026-05"),
        )
        val deleted = mutableListOf<String>()
        var failure: Exception? = null

        rotateValidatedAutoBackups(
            files = backups,
            maxBackups = 4,
            fileName = { it.name },
            delete = { deleted += it.name },
            updateTimestamp = { throw IOException("timestamp persistence failed") },
            onMaintenanceFailure = { failure = it },
        )

        deleted shouldBe listOf("backup-2026-01")
        backups.last().name in deleted shouldBe false
        failure?.message shouldBe "timestamp persistence failed"
    }

    @Test
    fun `rotation cancellation is not converted into maintenance failure`() {
        var maintenanceFailure: Exception? = null

        org.junit.jupiter.api.Assertions.assertThrows<CancellationException> {
            rotateValidatedAutoBackups(
                files = listOf(Backup("backup-2026-01")),
                maxBackups = 0,
                fileName = { it.name },
                delete = { throw CancellationException("cancelled") },
                updateTimestamp = {},
                onMaintenanceFailure = { maintenanceFailure = it },
            )
        }

        maintenanceFailure shouldBe null
    }
}
