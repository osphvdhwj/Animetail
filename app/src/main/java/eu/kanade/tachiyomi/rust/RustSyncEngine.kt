package eu.kanade.tachiyomi.rust
import androidx.annotation.Keep
import androidx.annotation.VisibleForTesting
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Domain-focused Rust engine: sync concerns.
 * Delegates native calls to [RustCoreEngine].
 */
object RustSyncEngine {
    /**
     * Orders backup entries with new records first and newest modified records first.
     * Database access remains in Kotlin; Rust receives only primitive arrays.
     */
    fun sortBackupEntryIndices(
        backupSourceIds: LongArray,
        backupUrls: Array<String>,
        backupModifiedAt: LongArray,
        localSourceIds: LongArray,
        localUrls: Array<String>,
    ): IntArray {
        if (backupSourceIds.isEmpty() || backupUrls.isEmpty()) return IntArray(0)
        return RustCoreEngine.nativeSortBackupEntryIndices(
            backupSourceIds, backupUrls, backupModifiedAt, localSourceIds, localUrls,
        )
    }

    @VisibleForTesting
    internal fun sortBackupEntryIndicesKotlin(
        backupSourceIds: LongArray,
        backupUrls: Array<String>,
        backupModifiedAt: LongArray,
        localSourceIds: LongArray,
        localUrls: Array<String>,
    ): IntArray {
        val localKeys = localSourceIds.indices
            .mapNotNull { index -> localUrls.getOrNull(index)?.let { localSourceIds[index] to it } }
            .toHashSet()
        return backupSourceIds.indices
            .filter { it < backupUrls.size }
            .sortedWith(
                compareBy<Int> { (backupSourceIds[it] to backupUrls[it]) in localKeys }
                    .thenByDescending { backupModifiedAt.getOrElse(it) { 0L } },
            )
            .toIntArray()
    }

    /**
     * Returns source-to-database indices followed by a removal flag for each DB row.
     * Native work is pure planning; repository and download side effects remain in Kotlin.
     */
    fun planChapterSync(
        matchSourceUrls: List<String>,
        retainedSourceUrls: List<String>,
        dbUrls: List<String>,
    ): IntArray {
        return RustCoreEngine.nativePlanChapterSync(
            matchSourceUrls.toTypedArray(), retainedSourceUrls.toTypedArray(), dbUrls.toTypedArray(),
        )
    }

    @VisibleForTesting
    internal fun planChapterSyncKotlin(
        matchSourceUrls: List<String>,
        retainedSourceUrls: List<String>,
        dbUrls: List<String>,
    ): IntArray {
        val dbByUrl = HashMap<String, Int>(dbUrls.size)
        dbUrls.forEachIndexed { index, url -> dbByUrl.putIfAbsent(url, index) }
        val retainedSet = retainedSourceUrls.toHashSet()
        return IntArray(matchSourceUrls.size + dbUrls.size).also { plan ->
            matchSourceUrls.forEachIndexed { index, url -> plan[index] = dbByUrl[url] ?: -1 }
            dbUrls.forEachIndexed { index, url -> plan[matchSourceUrls.size + index] = if (url in retainedSet) 0 else 1 }
        }
    }

    /**
     * Returns source-to-database season indices followed by a removal flag for each DB row.
     * Database and source operations remain owned by the Kotlin domain layer.
     */
    fun planSeasonSync(sourceUrls: List<String>, dbUrls: List<String>): IntArray {
        return RustCoreEngine.nativePlanSeasonSync(sourceUrls.toTypedArray(), dbUrls.toTypedArray())
    }

    @VisibleForTesting
    internal fun planSeasonSyncKotlin(sourceUrls: List<String>, dbUrls: List<String>): IntArray {
        val dbByUrl = HashMap<String, Int>(dbUrls.size)
        dbUrls.forEachIndexed { index, url -> dbByUrl.putIfAbsent(url, index) }
        val sourceSet = sourceUrls.toHashSet()
        return IntArray(sourceUrls.size + dbUrls.size).also { plan ->
            sourceUrls.forEachIndexed { index, url -> plan[index] = dbByUrl[url] ?: -1 }
            dbUrls.forEachIndexed { index, url -> plan[sourceUrls.size + index] = if (url in sourceSet) 0 else 1 }
        }
    }

    fun resolveRestoreItemStates(
        localUrls: List<String>,
        localFlags: IntArray,
        localCompHashes: LongArray,
        remoteUrls: List<String>,
        remoteFlags: IntArray,
        remoteCompHashes: LongArray,
        isSync: Boolean,
    ): List<RustCoreEngine.RestoreMergeDecision> {
        val raw = RustCoreEngine.nativeResolveRestoreItemStates(
            localUrls.toTypedArray(), localFlags, localCompHashes,
            remoteUrls.toTypedArray(), remoteFlags, remoteCompHashes, isSync,
        )
        val out = ArrayList<RustCoreEngine.RestoreMergeDecision>(raw.size / 5)
        var i = 0
        while (i + 4 < raw.size) {
            val bmFl = raw[i + 3]
            out.add(
                RustCoreEngine.RestoreMergeDecision(
                    action = raw[i],
                    localIndex = raw[i + 1],
                    nextSeenOrRead = raw[i + 2] == 1,
                    bookmark = (bmFl and 1) != 0,
                    fillermark = (bmFl and 2) != 0,
                    useLocalPos = raw[i + 4] == 1,
                ),
            )
            i += 5
        }
        return out
    }

    @VisibleForTesting
    internal fun resolveRestoreItemStatesKotlin(
        localUrls: List<String>,
        localFlags: IntArray,
        localCompHashes: LongArray,
        remoteUrls: List<String>,
        remoteFlags: IntArray,
        remoteCompHashes: LongArray,
        isSync: Boolean,
    ): IntArray {
        val lByUrl = HashMap<String, Int>(localUrls.size).apply { localUrls.forEachIndexed { i, u -> put(u, i) } }
        val out = IntArray(remoteUrls.size * 5)
        var p = 0
        for (i in remoteUrls.indices) {
            val li = lByUrl[remoteUrls[i]]
            if (li == null) {
                out[p++] = 1; out[p++] = -1; out[p++] = 0; out[p++] = 0; out[p++] = 0
                continue
            }
            val lh = localCompHashes.getOrElse(li) { 0L }
            val rh = remoteCompHashes.getOrElse(i) { 0L }
            if (lh != 0L && lh == rh) {
                out[p++] = 0; out[p++] = li; out[p++] = 0; out[p++] = 0; out[p++] = 0
                continue
            }
            val lf = localFlags.getOrElse(li) { 0 }
            val rf = remoteFlags.getOrElse(i) { 0 }
            val bm = if (((lf or rf) and 2) != 0) 1 else 0
            val fl = if (((lf or rf) and 4) != 0) 2 else 0
            val lSeen = (lf and 1) != 0
            val rSeen = (rf and 1) != 0
            val lPosNz = (lf and 8) != 0
            val rPosNz = (rf and 8) != 0
            val (nextSeen, useLocalPos) = when {
                isSync -> (if (rSeen) 1 else 0) to 0
                lSeen && !rSeen -> 1 to 1
                !rPosNz && lPosNz -> (if (rSeen) 1 else 0) to 1
                else -> (if (rSeen) 1 else 0) to 0
            }
            out[p++] = 2; out[p++] = li; out[p++] = nextSeen; out[p++] = bm or fl; out[p++] = useLocalPos
        }
        return out
    }

    fun evaluateStartupPlan(
        sdkInt: Int,
        packageName: String,
        processName: String,
        isDebugBuild: Boolean,
        verboseLogging: Boolean,
        syncEnabled: Boolean,
        syncOnAppStart: Boolean,
    ): RustCoreEngine.StartupPlan {
        val raw = RustCoreEngine.nativeEvaluateStartupPlan(
            sdkInt, packageName, processName, isDebugBuild, verboseLogging, syncEnabled, syncOnAppStart,
        )
        return RustCoreEngine.StartupPlan(
            useWebviewSuffix = raw.getOrElse(0) { 0 } == 1,
            installConscrypt = raw.getOrElse(1) { 0 } == 1,
            logPriorityCode = raw.getOrElse(2) { 2 },
            shouldSyncOnStart = raw.getOrElse(3) { 0 } == 1,
        )
    }

    @VisibleForTesting
    internal fun evaluateStartupPlanKotlin(
        sdkInt: Int,
        packageName: String,
        processName: String,
        isDebugBuild: Boolean,
        verboseLogging: Boolean,
        syncEnabled: Boolean,
        syncOnAppStart: Boolean,
    ): IntArray {
        val webview = if (sdkInt >= 28 && processName.isNotEmpty() && packageName != processName) 1 else 0
        val conscrypt = if (sdkInt < 29) 1 else 0
        val prio = when {
            verboseLogging -> 0
            isDebugBuild -> 1
            else -> 2
        }
        val sync = if (syncEnabled && syncOnAppStart) 1 else 0
        return intArrayOf(webview, conscrypt, prio, sync)
    }

    fun evaluateLifecycleSyncTrigger(
        isResume: Boolean,
        syncEnabled: Boolean,
        syncOnAppResume: Boolean,
        syncOnAppStart: Boolean,
    ): Boolean {
        return RustCoreEngine.nativeEvaluateLifecycleSyncTrigger(isResume, syncEnabled, syncOnAppResume, syncOnAppStart)
    }

    @VisibleForTesting
    internal fun evaluateLifecycleSyncTriggerKotlin(
        isResume: Boolean,
        syncEnabled: Boolean,
        syncOnAppResume: Boolean,
        syncOnAppStart: Boolean,
    ): Boolean {
        if (!syncEnabled) return false
        return if (isResume) syncOnAppResume else syncOnAppStart
    }

}
