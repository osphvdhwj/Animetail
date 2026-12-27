package mihon.data.database

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import mihon.domain.database.repository.DatabaseRepository

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class DatabaseRepositoryImpl(
    // Lazy since the driver reports its migration state here
    private val driver: Lazy<SqlDriver>,
) : DatabaseRepository {

    override val isMigrating = MutableStateFlow(false)

    private val openMutex = Mutex()
    private var isOpen = false

    override suspend fun awaitOpen() = openMutex.withLock {
        if (isOpen) return@withLock

        isMigrating.value = true
        try {
            withContext(Dispatchers.IO) {
                driver.value.executeQuery(null, "SELECT 1", { QueryResult.Value(Unit) }, 0).await()
            }
            isOpen = true
        } finally {
            isMigrating.value = false
        }
    }
}
