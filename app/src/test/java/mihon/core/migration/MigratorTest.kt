package mihon.core.migration

import io.mockk.slot
import io.mockk.spyk
import io.mockk.verify
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.newSingleThreadContext
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.concurrent.atomic.AtomicInteger

class MigratorTest {

    lateinit var migrationCompletedListener: MigrationCompletedListener
    lateinit var migrationContext: MigrationContext
    lateinit var migrationJobFactory: MigrationJobFactory
    lateinit var migrationStrategyFactory: MigrationStrategyFactory

    @BeforeEach
    fun initialize() {
        migrationContext = MigrationContext(false, 0)
        migrationJobFactory = spyk(MigrationJobFactory(migrationContext, CoroutineScope(Dispatchers.Main + Job())))
        migrationCompletedListener = spyk<MigrationCompletedListener>(block = {})
        migrationStrategyFactory = spyk(MigrationStrategyFactory(migrationJobFactory, migrationCompletedListener))
    }

    @Test
    fun initialVersion() = runBlocking {
        val strategy = migrationStrategyFactory.create(0, 1)
        assertInstanceOf(InitialMigrationStrategy::class.java, strategy)

        val migrations = slot<List<Migration>>()
        val execute = strategy(listOf(Migration.of(Migration.ALWAYS) { true }, Migration.of(2f) { false }))

        execute.await()

        verify { migrationJobFactory.create(capture(migrations)) }
        assertEquals(1, migrations.captured.size)
        verify(timeout = 3000) { migrationCompletedListener() }
    }

    @Test
    fun sameVersion() = runBlocking {
        val strategy = migrationStrategyFactory.create(1, 1)
        assertInstanceOf(NoopMigrationStrategy::class.java, strategy)

        val execute = strategy(listOf(Migration.of(Migration.ALWAYS) { true }, Migration.of(2f) { false }))

        val result = execute.await()
        assertFalse(result)

        verify(exactly = 0) { migrationJobFactory.create(any()) }
    }

    @Test
    fun noMigrations() = runBlocking {
        val strategy = migrationStrategyFactory.create(1, 2)
        assertInstanceOf(VersionRangeMigrationStrategy::class.java, strategy)

        val execute = strategy(emptyList())

        val result = execute.await()
        assertFalse(result)

        verify(exactly = 0) { migrationJobFactory.create(any()) }
    }

    @Test
    fun smallMigration() = runBlocking {
        val strategy = migrationStrategyFactory.create(1, 2)
        assertInstanceOf(VersionRangeMigrationStrategy::class.java, strategy)

        val migrations = slot<List<Migration>>()
        val execute = strategy(listOf(Migration.of(Migration.ALWAYS) { true }, Migration.of(2f) { true }))

        execute.await()

        verify { migrationJobFactory.create(capture(migrations)) }
        assertEquals(2, migrations.captured.size)
        verify(timeout = 3000) { migrationCompletedListener() }
    }

    @Test
    fun largeMigration() = runBlocking {
        val input = listOf(
            Migration.of(Migration.ALWAYS) { true },
            Migration.of(2f) { true },
            Migration.of(3f) { true },
            Migration.of(4f) { true },
            Migration.of(5f) { true },
            Migration.of(6f) { true },
            Migration.of(7f) { true },
            Migration.of(8f) { true },
            Migration.of(9f) { true },
            Migration.of(10f) { true },
        )

        val strategy = migrationStrategyFactory.create(1, 10)
        assertInstanceOf(VersionRangeMigrationStrategy::class.java, strategy)

        val migrations = slot<List<Migration>>()
        val execute = strategy(input)

        execute.await()

        verify { migrationJobFactory.create(capture(migrations)) }
        assertEquals(10, migrations.captured.size)
        verify(timeout = 3000) { migrationCompletedListener() }
    }

    @Test
    fun withinRangeMigration() = runBlocking {
        val strategy = migrationStrategyFactory.create(1, 2)
        assertInstanceOf(VersionRangeMigrationStrategy::class.java, strategy)

        val migrations = slot<List<Migration>>()
        val execute = strategy(
            listOf(
                Migration.of(Migration.ALWAYS) { true },
                Migration.of(2f) { true },
                Migration.of(3f) { false },
            ),
        )

        execute.await()

        verify { migrationJobFactory.create(capture(migrations)) }
        assertEquals(2, migrations.captured.size)
        verify(timeout = 3000) { migrationCompletedListener() }
    }


    @Test
    fun `failed migrations before and after success complete the batch without replay`() = runBlocking {
        migrationContext = MigrationContext(false, 1)
        migrationJobFactory = spyk(MigrationJobFactory(migrationContext, CoroutineScope(Dispatchers.Main + Job())))
        migrationStrategyFactory = spyk(MigrationStrategyFactory(migrationJobFactory, migrationCompletedListener))

        val attemptedVersions = mutableListOf<Float>()
        val execute = migrationStrategyFactory.create(1, 4)(
            listOf(
                Migration.of(3f) {
                    attemptedVersions += 3f
                    true
                },
                Migration.of(2f) {
                    attemptedVersions += 2f
                    throw IllegalStateException("expected failure before a successful migration")
                },
                Migration.of(4f) {
                    attemptedVersions += 4f
                    throw IllegalStateException("expected failure after a successful migration")
                },
            ),
        )

        assertTrue(execute.await())
        assertEquals(listOf(2f, 3f, 4f), attemptedVersions)
        verify(timeout = 3000, exactly = 1) { migrationCompletedListener() }

        // Simulate the completion listener having advanced last_version_code to 4.
        val sameVersion = migrationStrategyFactory.create(4, 4)
        assertFalse(
            sameVersion(
                listOf(
                    Migration.of(2f) {
                        attemptedVersions += 2f
                        true
                    },
                ),
            ).await(),
        )
        assertEquals(listOf(2f, 3f, 4f), attemptedVersions)
        verify(exactly = 1) { migrationJobFactory.create(any()) }
    }

    @Test
    fun `false migration result is a no-op but still completes the selected batch`() = runBlocking {
        migrationContext = MigrationContext(false, 1)
        migrationJobFactory = spyk(MigrationJobFactory(migrationContext, CoroutineScope(Dispatchers.Main + Job())))
        migrationStrategyFactory = spyk(MigrationStrategyFactory(migrationJobFactory, migrationCompletedListener))

        val attemptedVersions = mutableListOf<Float>()
        val execute = migrationStrategyFactory.create(1, 3)(
            listOf(
                Migration.of(2f) {
                    attemptedVersions += 2f
                    false
                },
                Migration.of(3f) {
                    attemptedVersions += 3f
                    true
                },
            ),
        )

        assertTrue(execute.await())
        assertEquals(listOf(2f, 3f), attemptedVersions)
        verify(timeout = 3000, exactly = 1) { migrationCompletedListener() }
    }

    @Test
    fun `cancelled batch leaves version callback untouched and replays the full selected range`() = runBlocking {
        val firstMigrationRuns = AtomicInteger()
        val secondMigrationRuns = AtomicInteger()
        val secondMigrationStarted = CompletableDeferred<Unit>()
        val releaseSecondMigration = CompletableDeferred<Unit>()
        val migrations = listOf(
            Migration.of(2f) {
                firstMigrationRuns.incrementAndGet()
                true
            },
            Migration.of(3f) {
                secondMigrationRuns.incrementAndGet()
                secondMigrationStarted.complete(Unit)
                releaseSecondMigration.await()
                true
            },
        )

        val firstJob = Job()
        val firstScope = CoroutineScope(Dispatchers.Main + firstJob)
        val firstListener = spyk<MigrationCompletedListener>(block = {})
        val firstStrategy = VersionRangeMigrationStrategy(
            versions = 2..3,
            strategy = DefaultMigrationStrategy(
                MigrationJobFactory(MigrationContext(false, 1), firstScope),
                firstListener,
                firstScope,
            ),
        )

        val interrupted = firstStrategy(migrations)
        secondMigrationStarted.await()
        firstJob.cancel()

        var wasCancelled = false
        try {
            interrupted.await()
        } catch (_: CancellationException) {
            wasCancelled = true
        }
        assertTrue(wasCancelled)
        assertEquals(1, firstMigrationRuns.get())
        assertEquals(1, secondMigrationRuns.get())
        verify(exactly = 0) { firstListener() }

        releaseSecondMigration.complete(Unit)
        val replayJob = Job()
        val replayScope = CoroutineScope(Dispatchers.Main + replayJob)
        val replayListener = spyk<MigrationCompletedListener>(block = {})
        val replayStrategy = VersionRangeMigrationStrategy(
            versions = 2..3,
            strategy = DefaultMigrationStrategy(
                MigrationJobFactory(MigrationContext(false, 1), replayScope),
                replayListener,
                replayScope,
            ),
        )

        assertTrue(replayStrategy(migrations).await())
        assertEquals(2, firstMigrationRuns.get())
        assertEquals(2, secondMigrationRuns.get())
        verify(timeout = 3000, exactly = 1) { replayListener() }

        replayJob.cancel()
    }

    companion object {

        val mainThreadSurrogate = newSingleThreadContext("UI thread")

        @BeforeAll
        @JvmStatic
        fun setUp() {
            Dispatchers.setMain(mainThreadSurrogate)
        }

        @AfterAll
        @JvmStatic
        fun tearDown() {
            Dispatchers.resetMain() // reset the main dispatcher to the original Main dispatcher
            mainThreadSurrogate.close()
        }
    }
}
