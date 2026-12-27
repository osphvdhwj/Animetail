package eu.kanade.tachiyomi.data.discover.tracking

import android.content.Context
import android.content.ContextWrapper
import android.os.StrictMode
import android.util.AtomicFile
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocalTrackingStoreAtomicFileTest {

    @Test
    fun `store snapshot transactions do not perform disk IO on main`() = withStoreContext { context, _ ->
        val store = LocalTrackingStore(context)
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val previousPolicy = StrictMode.getThreadPolicy()
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder(previousPolicy)
                    .detectDiskReads()
                    .detectDiskWrites()
                    .penaltyDeath()
                    .build(),
            )
            try {
                runBlocking {
                    store.addLocalEntry(entry("strict-mode", "Strict mode"))
                    store.refresh()
                    store.pendingChanges()
                }
            } finally {
                StrictMode.setThreadPolicy(previousPolicy)
            }
        }
    }

    @Test
    fun `provider imports merge unique cross service title matches without losing local progress`() = withStoreContext { context, _ ->
        runBlocking {
            val store = LocalTrackingStore(context)
            val incoming = (1L..3L).map { trackerId ->
                LocalTrackerEntry(
                    id = "",
                    mediaType = "ANIME",
                    title = "Shared title",
                    progress = trackerId.toDouble(),
                    providers = listOf(
                        ProviderTrackingState(
                            trackerId = trackerId,
                            providerName = "Provider $trackerId",
                            remoteId = trackerId * 100L,
                            progress = trackerId.toDouble(),
                        ),
                    ),
                )
            }

            val snapshot = store.mergeProviderEntries(incoming)

            assertEquals(1, snapshot.entries.size)
            assertEquals(1.0, snapshot.entries.single().progress, 0.0)
            assertEquals(setOf(1L, 2L, 3L), snapshot.entries.single().providers.map { it.trackerId }.toSet())
        }
    }

    @Test
    fun `local store writes a snapshot that a separate instance can read`() = withStoreContext { context, _ ->
        runBlocking {
            val writer = LocalTrackingStore(context)
            val written = writer.addLocalEntry(entry("round-trip", "Round trip title"))

            val reader = LocalTrackingStore(context)
            val restored = reader.refresh()

            assertEquals(written.entries, restored.entries)
            assertEquals("Round trip title", restored.entries.single().title)
        }
    }

    @Test
    fun `interrupted AtomicFile startWrite restores the previous snapshot`() = withStoreContext { context, filesDir ->
        runBlocking {
            val store = LocalTrackingStore(context)
            store.addLocalEntry(entry("interrupted", "Previous snapshot"))

            val baseFile = File(filesDir, SNAPSHOT_FILE)
            val atomicFile = AtomicFile(baseFile)
            val output = atomicFile.startWrite()
            output.write("{\"partial\":".encodeToByteArray())
            output.close()

            assertTrue(File("${baseFile.path}.bak").exists())
            val restored = store.refresh()
            assertEquals("Previous snapshot", restored.entries.single().title)
        }
    }

    @Test
    fun `AtomicFile failWrite rolls back a partial replacement`() = withStoreContext { context, filesDir ->
        runBlocking {
            val store = LocalTrackingStore(context)
            store.addLocalEntry(entry("rollback", "Committed snapshot"))

            val baseFile = File(filesDir, SNAPSHOT_FILE)
            val originalBytes = baseFile.readBytes()
            val atomicFile = AtomicFile(baseFile)
            val output = atomicFile.startWrite()
            output.write("partial replacement".encodeToByteArray())
            atomicFile.failWrite(output)

            val restored = store.refresh()
            assertEquals("Committed snapshot", restored.entries.single().title)
            assertArrayEquals(originalBytes, baseFile.readBytes())
        }
    }

    @Test
    fun `corrupt primary recovers from a valid AtomicFile backup`() = withStoreContext { context, filesDir ->
        runBlocking {
            val store = LocalTrackingStore(context)
            store.addLocalEntry(entry("backup", "Backup snapshot"))

            val baseFile = File(filesDir, SNAPSHOT_FILE)
            val backupFile = File("${baseFile.path}.bak")
            backupFile.writeBytes(baseFile.readBytes())
            baseFile.writeText("{corrupt primary")

            val restored = store.refresh()
            assertEquals("Backup snapshot", restored.entries.single().title)
            assertTrue(baseFile.readText().startsWith("{"))
        }
    }

    @Test
    fun `separate store instances serialize concurrent writes and share the snapshot`() = withStoreContext { context, _ ->
        runBlocking {
            val first = LocalTrackingStore(context)
            val second = LocalTrackingStore(context)
            first.refresh()

            coroutineScope {
                listOf(
                    async(Dispatchers.IO) { first.addLocalEntry(entry("first", "First title")) },
                    async(Dispatchers.IO) { second.addLocalEntry(entry("second", "Second title")) },
                ).awaitAll()
            }

            val restored = first.refresh()
            assertEquals(setOf("first", "second"), restored.entries.map { it.id }.toSet())
            assertEquals(restored, second.snapshot.value)
        }
    }

    private fun entry(id: String, title: String) = LocalTrackerEntry(
        id = id,
        mediaType = "ANIME",
        title = title,
    )

    private fun withStoreContext(block: (Context, File) -> Unit) {
        val applicationContext = ApplicationProvider.getApplicationContext<Context>()
        val filesDir = File(applicationContext.cacheDir, "local-tracking-store-${UUID.randomUUID()}")
        check(filesDir.mkdirs())
        val context = object : ContextWrapper(applicationContext) {
            override fun getApplicationContext(): Context = this

            override fun getFilesDir(): File = filesDir
        }

        try {
            block(context, filesDir)
        } finally {
            filesDir.deleteRecursively()
        }
    }

    private companion object {
        const val SNAPSHOT_FILE = "tracker_library_v1.json"
    }
}
