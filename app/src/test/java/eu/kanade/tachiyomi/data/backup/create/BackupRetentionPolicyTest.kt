package eu.kanade.tachiyomi.data.backup.create

import io.kotest.matchers.shouldBe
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
}
