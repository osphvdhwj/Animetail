package mihon.data.extension.repository

import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitAsOne
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.tachiyomi.extension.manga.model.MangaExtension
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.supervisorScope
import logcat.LogPriority
import mihon.data.extension.service.MangaExtensionStoreService
import mihon.domain.extension.manga.repository.MangaExtensionStoreRepository
import mihon.domain.extension.model.ExtensionStore
import tachiyomi.core.common.util.system.logcat
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.data.Database
import tachiyomi.data.subscribeToList
import tachiyomi.data.subscribeToOne

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class MangaExtensionStoreRepositoryImpl(
    private val service: MangaExtensionStoreService,
    private val database: Database,
    private val preferences: SourcePreferences,
) : MangaExtensionStoreRepository {
    override suspend fun insert(indexUrl: String): Result<Unit> {
        val fetched = service.fetch(indexUrl)
        val fetchError = fetched.exceptionOrNull()
        if (fetchError != null) {
            if (fetchError is CancellationException) throw fetchError
            return Result.failure(fetchError)
        }

        return try {
            upsert(fetched.getOrThrow())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    override suspend fun insertFromPreference(indexUrl: String, name: String) {
        database.extension_storeQueries.upsert(
            indexUrl = indexUrl,
            name = name,
            badgeLabel = name,
            signingKey = "NO_SIGNING_KEY",
            contactWebsite = indexUrl,
            contactDiscord = null,
            isLegacy = false,
        )
    }

    override suspend fun refreshAll() = withIOContext {
        try {
            val disabledRepos = preferences.disabledRepos.get()
            getAll()
                .filter { it.indexUrl !in disabledRepos }
                .forEach { store ->
                    service.fetch(store.indexUrl).fold(
                        onSuccess = { refreshedStore ->
                            try {
                                database.transaction {
                                    if (!database.extension_storeQueries.contains(store.indexUrl).awaitAsOne()) {
                                        return@transaction
                                    }
                                    upsert(refreshedStore)
                                    if (store.indexUrl != refreshedStore.indexUrl) {
                                        database.extension_storeQueries.delete(store.indexUrl)
                                    }
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                logcat(LogPriority.ERROR, e) {
                                    "Failed to refresh extension store '${store.name} (${store.indexUrl})'"
                                }
                            }
                        },
                        onFailure = { error ->
                            logcat(LogPriority.ERROR, error) {
                                "Failed to refresh extension store '${store.name} (${store.indexUrl})'"
                            }
                        },
                    )
                }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
        }
    }

    override suspend fun upsert(store: ExtensionStore) {
        database.extension_storeQueries.upsert(
            indexUrl = store.indexUrl,
            name = store.name,
            badgeLabel = store.badgeLabel,
            signingKey = store.signingKey,
            contactWebsite = store.contact.website,
            contactDiscord = store.contact.discord,
            isLegacy = store.isLegacy,
        )
    }

    override suspend fun fetchExtensions(): List<MangaExtension.Available> = withIOContext {
        try {
            val disabledRepos = preferences.disabledRepos.get()
            supervisorScope {
                getAll()
                    .filter { it.indexUrl !in disabledRepos }
                    .map { store ->
                        async {
                            service.getExtensions(store).onFailure {
                                this@MangaExtensionStoreRepositoryImpl.logcat(LogPriority.ERROR, it) {
                                    "Failed to fetch extensions for store '${store.name} (${store.indexUrl})'"
                                }
                            }
                        }
                    }
                    .awaitAll()
                    .flatMap { it.getOrDefault(emptyList()) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            emptyList()
        }
    }

    override suspend fun getAll(): List<ExtensionStore> {
        return database.extension_storeQueries
            .getAll(::extensionStoreMapper)
            .awaitAsList()
    }

    override fun getAllAsFlow(): Flow<List<ExtensionStore>> {
        return database.extension_storeQueries
            .getAll(::extensionStoreMapper)
            .subscribeToList()
    }

    override fun getCountAsFlow(): Flow<Long> {
        return database.extension_storeQueries
            .getCount()
            .subscribeToOne()
    }

    override suspend fun remove(indexUrl: String) {
        database.extension_storeQueries.delete(indexUrl)
    }

    private fun extensionStoreMapper(
        indexUrl: String,
        name: String,
        badgeLabel: String,
        signingKey: String,
        contactWebsite: String,
        contactDiscord: String?,
        isLegacy: Boolean,
    ): ExtensionStore = ExtensionStore(
        indexUrl = indexUrl,
        name = name,
        badgeLabel = badgeLabel,
        signingKey = signingKey,
        contact = ExtensionStore.Contact(
            website = contactWebsite,
            discord = contactDiscord,
        ),
        isLegacy = isLegacy,
    )
}
