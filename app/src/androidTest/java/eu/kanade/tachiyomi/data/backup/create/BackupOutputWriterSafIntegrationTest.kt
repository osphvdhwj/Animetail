package eu.kanade.tachiyomi.data.backup.create

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hippo.unifile.UniFile
import eu.kanade.tachiyomi.data.backup.models.Backup
import eu.kanade.tachiyomi.data.backup.models.BackupPreference
import eu.kanade.tachiyomi.data.backup.models.StringPreferenceValue
import eu.kanade.tachiyomi.ui.more.FakeSafDocumentsProvider
import java.io.IOException
import java.util.zip.GZIPInputStream
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.protobuf.ProtoBuf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupOutputWriterSafIntegrationTest {

    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().context

    @Before
    fun setUp() {
        FakeSafDocumentsProvider.reset()
    }

    @Test
    fun writesAndValidatesCompressedBackupThroughTreeUniFile() {
        val file = createBackupFile()
        var validatedBytes = ByteArray(0)

        val uri = runBlocking {
            writeAndValidateBackupFile(
                openOutputStream = { file.openOutputStream() },
                fileUri = { file.uri },
                parser = ProtoBuf,
                emptyBackupError = "empty backup",
                write = { it.writeMetadata(sampleBackup()) },
                validate = { validatedUri ->
                    val resolved = UniFile.fromUri(context, validatedUri)!!
                    GZIPInputStream(resolved.openInputStream()).use { validatedBytes = it.readBytes() }
                },
            )
        }

        assertEquals(file.uri, uri)
        assertTrue(validatedBytes.isNotEmpty())
        assertTrue(FakeSafDocumentsProvider.destinationDocuments().single().bytes.isNotEmpty())
    }

    @Test
    fun destinationOpenFailureCanBeCleanedFromTheFakeProvider() {
        val file = createBackupFile()
        FakeSafDocumentsProvider.failDestinationOpen = true

        val failure = runCatching {
            runBlocking {
                writeAndValidateBackupFile(
                    openOutputStream = { file.openOutputStream() },
                    fileUri = { file.uri },
                    parser = ProtoBuf,
                    emptyBackupError = "empty backup",
                    write = { it.writeMetadata(sampleBackup()) },
                    validate = {},
                )
            }
        }.exceptionOrNull()

        assertNotNull(failure)
        var cleanupFailure: Exception? = null
        cleanupIncompleteBackup(file, isValidated = false, delete = { it.delete() }) {
            cleanupFailure = it
        }
        assertEquals(null, cleanupFailure)
        assertTrue(FakeSafDocumentsProvider.destinationDocuments().isEmpty())
    }

    @Test
    fun validatorRejectionDeletesOnlyTheUnvalidatedBackup() {
        val file = createBackupFile()

        val failure = runCatching {
            runBlocking {
                writeAndValidateBackupFile(
                    openOutputStream = { file.openOutputStream() },
                    fileUri = { file.uri },
                    parser = ProtoBuf,
                    emptyBackupError = "empty backup",
                    write = { it.writeMetadata(sampleBackup()) },
                    validate = { throw IOException("invalid backup") },
                )
            }
        }.exceptionOrNull()

        assertEquals("invalid backup", failure?.message)
        cleanupIncompleteBackup(file, isValidated = false, delete = { it.delete() }) {}
        assertTrue(FakeSafDocumentsProvider.destinationDocuments().isEmpty())
    }

    @Test
    fun providerDeleteFailureIsReportedAndPreservesTheArtifact() {
        val file = createBackupFile()
        FakeSafDocumentsProvider.failDelete = true
        var cleanupFailure: Exception? = null

        cleanupIncompleteBackup(file, isValidated = false, delete = { it.delete() }) {
            cleanupFailure = it
        }

        assertNotNull(cleanupFailure)
        assertEquals(1, FakeSafDocumentsProvider.destinationDocuments().size)
    }

    @Test
    fun providerCreateFailureDoesNotProduceAFile() {
        FakeSafDocumentsProvider.failCreate = true

        val failure = runCatching { directory().createFile("backup.tachibk") }.exceptionOrNull()

        assertNotNull(failure)
        assertTrue(FakeSafDocumentsProvider.destinationDocuments().isEmpty())
    }

    @Test
    fun validatedBackupSurvivesTimestampFailureDuringRotation() {
        val directory = directory()
        val oldest = directory.createFile("backup-2026-01.tachibk")!!
        val newest = directory.createFile("backup-2026-02.tachibk")!!
        var maintenanceFailure: Exception? = null

        rotateValidatedAutoBackups(
            files = listOf(oldest, newest),
            maxBackups = 1,
            fileName = { it.name },
            delete = { it.delete() },
            updateTimestamp = { throw IOException("timestamp failed") },
            onMaintenanceFailure = { maintenanceFailure = it },
        )

        assertFalse(oldest.exists())
        assertTrue(newest.exists())
        assertEquals("timestamp failed", maintenanceFailure?.message)
    }

    private fun createBackupFile(): UniFile = directory().createFile("backup.tachibk")!!

    private fun directory(): UniFile =
        UniFile.fromUri(context, FakeSafDocumentsProvider.treeUri())
            ?: error("Fake SAF tree could not be opened.")

    private fun sampleBackup() = Backup(
        backupPreferences = listOf(
            BackupPreference("test.preference", StringPreferenceValue("value")),
        ),
        isLegacy = false,
    )
}
