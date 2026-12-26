package eu.kanade.tachiyomi.data.backup.create

import android.net.Uri
import eu.kanade.tachiyomi.data.backup.models.Backup
import eu.kanade.tachiyomi.data.backup.models.BackupPreference
import eu.kanade.tachiyomi.data.backup.models.StringPreferenceValue
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.protobuf.ProtoBuf
import org.junit.jupiter.api.Test

class BackupOutputWriterTest {

    @Test
    fun `null output stream fails before resolving or validating the file`() = runTest {
        var fileUriResolved = false
        var validated = false

        val failure = runCatching {
            writeAndValidateBackupFile(
                openOutputStream = { null },
                fileUri = { fileUriResolved = true; mockk<Uri>() },
                parser = ProtoBuf,
                emptyBackupError = "empty backup",
                write = { it.writeMetadata(sampleBackup()) },
                validate = { validated = true },
            )
        }.exceptionOrNull()

        failure?.message shouldBe "Cannot open backup output stream."
        fileUriResolved shouldBe false
        validated shouldBe false
    }

    @Test
    fun `output stream open exception prevents validation`() = runTest {
        var validated = false

        val failure = runCatching {
            writeAndValidateBackupFile(
                openOutputStream = { throw IOException("provider open failed") },
                fileUri = { mockk<Uri>() },
                parser = ProtoBuf,
                emptyBackupError = "empty backup",
                write = { it.writeMetadata(sampleBackup()) },
                validate = { validated = true },
            )
        }.exceptionOrNull()

        failure?.message shouldBe "provider open failed"
        validated shouldBe false
    }

    @Test
    fun `partial write closes stream and skips validation`() = runTest {
        val output = TrackingOutputStream()
        var validated = false

        val failure = runCatching {
            writeAndValidateBackupFile(
                openOutputStream = { output },
                fileUri = { mockk<Uri>() },
                parser = ProtoBuf,
                emptyBackupError = "empty backup",
                write = {
                    it.writeMetadata(sampleBackup())
                    throw IOException("partial write failed")
                },
                validate = { validated = true },
            )
        }.exceptionOrNull()

        failure?.message shouldBe "partial write failed"
        output.closed shouldBe true
        validated shouldBe false
    }

    @Test
    fun `empty backup closes stream and is rejected before validation`() = runTest {
        val output = TrackingOutputStream()
        var validated = false

        val failure = runCatching {
            writeAndValidateBackupFile(
                openOutputStream = { output },
                fileUri = { mockk<Uri>() },
                parser = ProtoBuf,
                emptyBackupError = "empty backup",
                write = {},
                validate = { validated = true },
            )
        }.exceptionOrNull()

        failure?.message shouldBe "empty backup"
        output.closed shouldBe true
        validated shouldBe false
    }

    @Test
    fun `validator runs only after the compressed stream is closed`() = runTest {
        val output = TrackingOutputStream()
        var validatedAfterClose = false

        val failure = runCatching {
            writeAndValidateBackupFile(
                openOutputStream = { output },
                fileUri = { mockk<Uri>() },
                parser = ProtoBuf,
                emptyBackupError = "empty backup",
                write = { it.writeMetadata(sampleBackup()) },
                validate = {
                    validatedAfterClose = output.closed
                    throw IOException("validation rejected backup")
                },
            )
        }.exceptionOrNull()

        failure?.message shouldBe "validation rejected backup"
        validatedAfterClose shouldBe true
        output.closed shouldBe true
    }

    private fun sampleBackup() = Backup(
        backupPreferences = listOf(
            BackupPreference("test.preference", StringPreferenceValue("value")),
        ),
        isLegacy = false,
    )

    private class TrackingOutputStream : ByteArrayOutputStream() {
        var closed = false
            private set

        override fun close() {
            closed = true
            super.close()
        }
    }
}
