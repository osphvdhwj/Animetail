package eu.kanade.tachiyomi.ui.more

import android.graphics.Bitmap
import android.content.ContentValues
import android.content.Intent
import android.app.Activity
import androidx.activity.result.IntentSenderRequest
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.content.ContentResolver
import android.provider.MediaStore
import android.text.format.DateUtils
import android.text.format.Formatter
import android.util.Size
import dev.icerock.moko.resources.StringResource
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.outlined.SwapHoriz
import eu.kanade.presentation.components.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.saveable.rememberSaveable
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.appearanceSurface
import androidx.compose.runtime.CompositionLocalProvider
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory
import tachiyomi.presentation.core.design.LocalAppearanceSurfaceCategory
import eu.kanade.presentation.more.settings.screen.player.PlayerSettingsLocalMediaScreen
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Settings
import eu.kanade.presentation.components.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.SmallExtendedFloatingActionButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import tachiyomi.presentation.core.components.AppIconButton
import tachiyomi.presentation.core.components.SearchField
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.FloatingTopBarPill
import eu.kanade.presentation.util.Screen
import eu.kanade.tachiyomi.rust.RustCoreEngine
import eu.kanade.tachiyomi.ui.player.PlayerActivity
import eu.kanade.tachiyomi.ui.player.network.NetworkStreamRequest
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import eu.kanade.tachiyomi.ui.player.PlayerPermissionHelper
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.yield
import logcat.LogPriority
import logcat.logcat
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.util.secondaryItemAlpha

internal const val RECENT_FOLDER_FILTER = "\u0000recent"


private fun copyLocalVideoToTree(resolver: ContentResolver, treeUri: Uri, sourceUri: Uri, fallbackName: String): String {
    require(treeUri.scheme == "content" && sourceUri.scheme == "content") { "Only accessible content files can be copied." }
    val parentId = DocumentsContract.getTreeDocumentId(treeUri)
    val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentId)
    val existing = mutableSetOf<String>()
    resolver.query(DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId), arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { cursor ->
        val column = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        while (cursor.moveToNext()) if (column >= 0) existing += cursor.getString(column)
    }
    val originalName = runCatching { resolver.query(sourceUri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } }.getOrNull()?.takeIf { it.isNotBlank() } ?: fallbackName
    val dot = originalName.lastIndexOf('.').takeIf { it > 0 } ?: originalName.length
    val stem = originalName.substring(0, dot)
    val extension = originalName.substring(dot)
    var name = originalName
    var suffix = 1
    while (name in existing) { name = stem + " (" + suffix + ")" + extension; suffix++ }
    val destination = DocumentsContract.createDocument(resolver, parentUri, resolver.getType(sourceUri) ?: "application/octet-stream", name) ?: error("Destination folder refused file creation.")
    try {
        val input = resolver.openInputStream(sourceUri) ?: error("Cannot read source file.")
        val output = resolver.openOutputStream(destination, "w") ?: error("Cannot write destination file.")
        input.use { source -> output.use { target -> source.copyTo(target) } }
        return name
    } catch (error: Exception) {
        runCatching { DocumentsContract.deleteDocument(resolver, destination) }
        throw error
    }
}


private data class LocalTreeEntry(
    val uri: Uri,
    val documentId: String,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val sizeAvailable: Boolean,
    val modifiedSeconds: Long,
) {
    val isDirectory: Boolean get() = mimeType == DocumentsContract.Document.MIME_TYPE_DIR
    val displayType: String
        get() = when {
            isDirectory -> "Folder"
            mimeType != "application/octet-stream" -> mimeType.substringAfter('/').substringBefore(';').uppercase().ifBlank { "File" }
            else -> name.substringAfterLast('.', "").takeIf(String::isNotBlank)?.uppercase() ?: "File"
        }
}

private fun queryLocalTreeDocumentName(resolver: ContentResolver, treeUri: Uri, documentId: String): String? =
    LocalMediaBrowserBreadcrumbCache.getOrLoad(treeUri.toString(), documentId) {
        val documentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
        runCatching {
            resolver.query(documentUri, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { cursor ->
                val nameColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                if (cursor.moveToFirst() && nameColumn >= 0 && !cursor.isNull(nameColumn)) {
                    cursor.getString(nameColumn)?.takeIf(String::isNotBlank)
                } else null
            }
        }.getOrNull()
    }

private suspend fun queryLocalTreeEntries(
    resolver: ContentResolver,
    treeUri: Uri,
    parentDocumentId: String,
    hideDotFiles: Boolean,
): List<LocalTreeEntry> {
    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocumentId)
    val projection = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
        DocumentsContract.Document.COLUMN_SIZE,
        DocumentsContract.Document.COLUMN_LAST_MODIFIED,
    )
    val entries = mutableListOf<LocalTreeEntry>()
    var processedRows = 0
    resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
        val idColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
        val nameColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        val mimeColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
        val sizeColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
        val modifiedColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
        while (cursor.moveToNext()) {
            processedRows++
            if (LocalMediaBrowserScanPolicy.shouldYield(processedRows)) {
                currentCoroutineContext().ensureActive()
                yield()
            }
            if (idColumn < 0 || nameColumn < 0 || mimeColumn < 0) continue
            val name = cursor.getString(nameColumn)?.takeIf(String::isNotBlank) ?: continue
            if (hideDotFiles && name.startsWith('.')) continue
            val documentId = cursor.getString(idColumn) ?: continue
            val mimeType = cursor.getString(mimeColumn) ?: "application/octet-stream"
            entries += LocalTreeEntry(
                uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId),
                documentId = documentId,
                name = name,
                mimeType = mimeType,
                sizeBytes = LocalMediaBrowserMetadataPolicy.normalizeSize(if (sizeColumn >= 0 && !cursor.isNull(sizeColumn)) cursor.getLong(sizeColumn) else null),
                sizeAvailable = sizeColumn >= 0 && !cursor.isNull(sizeColumn) && cursor.getLong(sizeColumn) >= 0L,
                modifiedSeconds = LocalMediaBrowserMetadataPolicy.normalizeModifiedTime(if (modifiedColumn >= 0 && !cursor.isNull(modifiedColumn)) cursor.getLong(modifiedColumn) else null),
            )
        }
    }
    return entries.sortedWith(compareBy<LocalTreeEntry> { !it.isDirectory }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name })
}

private fun readRecentLocalVideos(encoded: String): List<LocalVideoItem> =
    LocalVideoRecentHistoryPolicy.parse(encoded).mapNotNull { entry ->
        runCatching {
            LocalVideoItem(
                uri = Uri.parse(Uri.decode(entry.encodedUri)),
                title = Uri.decode(entry.encodedTitle),
                durationMs = 0L,
                sizeBytes = 0L,
                filePath = null,
                folderName = null,
                dateAddedSeconds = entry.timestampSeconds,
            )
        }.getOrNull()
    }

private fun folderSummaryLabel(context: android.content.Context, summary: LocalMediaBrowserFolderSummaryPolicy.Summary): String {
    val count = "${summary.videoCount} videos"
    val size = Formatter.formatFileSize(context, summary.totalSizeBytes)
    val duration = DateUtils.formatElapsedTime(summary.totalDurationMs / 1000L)
    return listOf(count, size, duration).joinToString("  •  ")
}

private data class LocalMediaPlaylist(val name: String, val items: List<LocalVideoItem>)

private fun readLocalMediaPlaylists(encoded: String): List<LocalMediaPlaylist> =
    RustCoreEngine.normalizeLocalMediaPlaylists(encoded).lineSequence().mapNotNull playlistLine@{ line ->
        val parts = line.split('|')
        if (parts.size != 2) return@playlistLine null
        runCatching {
            val items = parts[1].split(';').mapNotNull itemEntry@{ item ->
                val fields = item.split(',')
                if (fields.size != 2) return@itemEntry null
                LocalVideoItem(
                    uri = Uri.parse(Uri.decode(fields[0])),
                    title = Uri.decode(fields[1]),
                    durationMs = 0L,
                    sizeBytes = 0L,
                    filePath = null,
                    folderName = null,
                    dateAddedSeconds = 0L,
                )
            }
            LocalMediaPlaylist(Uri.decode(parts[0]), items)
        }.getOrNull()
    }.filter { it.name.isNotBlank() && it.items.isNotEmpty() }.toList()

private fun writeLocalMediaPlaylists(preferences: PlayerPreferences, playlists: List<LocalMediaPlaylist>) {
    val normalized = playlists
        .filter { it.name.isNotBlank() }
        .distinctBy { it.name.lowercase() }
        .map { it.copy(items = LocalVideoPlaylistPolicy.deduplicateItems(it.items) { item -> item.uri.toString() }) }
    val encoded = normalized.joinToString("\n") { playlist ->
        "${Uri.encode(playlist.name)}|" + playlist.items.joinToString(";") {
            "${Uri.encode(it.uri.toString())},${Uri.encode(it.title)}"
        }
    }
    preferences.localVideoPlaylists().set(RustCoreEngine.normalizeLocalMediaPlaylists(encoded))
}

internal enum class LocalVideoPage { LIBRARY, FOLDERS, PLAYLISTS, RECENT, FILES }

internal enum class LocalVideoSortOrder(val key: String, val label: String) {
    RECENT("recent", "Recently added"),
    OLDEST("oldest", "Oldest first"),
    NAME("name", "Name (A–Z)"),
    NAME_DESC("name_desc", "Name (Z–A)"),
    FOLDER("folder", "Folder"),
    RECENT_DESC("recent_desc", "Oldest added"),
    OLDEST_DESC("oldest_desc", "Newest first"),
    DURATION("duration", "Longest duration"),
    SHORTEST("shortest", "Shortest duration"),
    SIZE("size", "Largest size"),
    SMALLEST("smallest", "Smallest size"),
}

/** A video (or audio file) indexed by MediaStore that can be opened in the player. */
data class LocalVideoItem(
    val uri: Uri,
    val title: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val filePath: String?,
    val folderName: String?,
    val dateAddedSeconds: Long,
    val widthPx: Int = 0,
    val heightPx: Int = 0,
)

/**
 * Lists video files indexed by MediaStore so they can be played with the built-in
 * player, plus a SAF picker as a fallback for files MediaStore doesn't index.
 */
object LocalVideoScreen : Screen() {

    private val VIDEO_PROJECTION = arrayOf(
        MediaStore.Video.Media._ID,
        MediaStore.Video.Media.DISPLAY_NAME,
        MediaStore.Video.Media.DURATION,
        MediaStore.Video.Media.SIZE,
        MediaStore.Video.Media.DATE_ADDED,
        MediaStore.Video.Media.DATA,
        MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
        MediaStore.MediaColumns.RELATIVE_PATH,
        MediaStore.Video.Media.WIDTH,
        MediaStore.Video.Media.HEIGHT,
    )

    private suspend fun queryLocalVideos(context: android.content.Context): List<LocalVideoItem> {
        val items = mutableListOf<LocalVideoItem>()
        val hiddenPathCache = LocalVideoHiddenPathCache(Environment.getExternalStorageDirectory())
        context.contentResolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            VIDEO_PROJECTION,
            null,
            null,
            "${MediaStore.Video.Media.DATE_ADDED} DESC",
        )?.use { cursor ->
            val idCol = cursor.getColumnIndex(MediaStore.Video.Media._ID)
            val nameCol = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
            val durationCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
            val sizeCol = cursor.getColumnIndex(MediaStore.Video.Media.SIZE)
            val dateCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)
            val dataCol = cursor.getColumnIndex(MediaStore.Video.Media.DATA)
            val folderCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            val relativePathCol = cursor.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
            val widthCol = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
            val heightCol = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
            check(idCol >= 0) { "MediaStore did not return video IDs." }
            var scannedRows = 0
            while (cursor.moveToNext()) {
                scannedRows++
                if (LocalVideoScanPolicy.shouldYield(scannedRows)) {
                    currentCoroutineContext().ensureActive()
                    yield()
                }
                val filePath = if (dataCol >= 0 && !cursor.isNull(dataCol)) cursor.getString(dataCol) else null
                val relativePath = if (relativePathCol >= 0 && !cursor.isNull(relativePathCol)) cursor.getString(relativePathCol) else null
                // MediaStore can briefly retain the old row after a file is moved.
                // Ignore it when its former parent is still accessible but the file is gone.
                if (filePath != null) {
                    val indexedFile = java.io.File(filePath)
                    if (indexedFile.parentFile?.isDirectory == true && !indexedFile.isFile) continue
                }
                // Never request a thumbnail for hidden directories, including folders marked
                // with .nomedia. Filter before creating the MediaStore item.
                if (hiddenPathCache.isHidden(filePath, relativePath)) continue
                val id = cursor.getLong(idCol)
                val uri = android.content.ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                items += LocalVideoItem(
                    uri = uri,
                    title = if (nameCol >= 0 && !cursor.isNull(nameCol)) cursor.getString(nameCol) else "Video $id",
                    durationMs = if (durationCol >= 0 && !cursor.isNull(durationCol)) cursor.getLong(durationCol) else 0L,
                    sizeBytes = if (sizeCol >= 0 && !cursor.isNull(sizeCol)) cursor.getLong(sizeCol) else 0L,
                    filePath = filePath,
                    folderName = if (folderCol >= 0 && !cursor.isNull(folderCol)) cursor.getString(folderCol) else null,
                    dateAddedSeconds = if (dateCol >= 0 && !cursor.isNull(dateCol)) cursor.getLong(dateCol) else 0L,
                    widthPx = if (widthCol >= 0 && !cursor.isNull(widthCol)) cursor.getInt(widthCol).coerceAtLeast(0) else 0,
                    heightPx = if (heightCol >= 0 && !cursor.isNull(heightCol)) cursor.getInt(heightCol).coerceAtLeast(0) else 0,
                )
            }
        }
        return items
    }

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val shareTitle = stringResource(MR.strings.action_share)
        val playerPreferences = remember { Injekt.get<PlayerPreferences>() }
        val localVideoPlaylistsPreference = remember { playerPreferences.localVideoPlaylists() }
        val localVideoRecentHistoryPreference = remember { playerPreferences.localVideoRecentHistory() }
        val rememberLastFolderPreference = remember { playerPreferences.localVideoRememberLastFolder() }
        val lastFolderPathPreference = remember { playerPreferences.localVideoLastFolderPath() }
        val autoScrollLastPlayedPreference = remember { playerPreferences.localVideoAutoScrollLastPlayed() }
        val resumePositionsPreference = remember { playerPreferences.localVideoResumePositions() }
        val localVideoPlaylistsEncoded by produceState(localVideoPlaylistsPreference.defaultValue(), localVideoPlaylistsPreference) {
            localVideoPlaylistsPreference.changes().collect { value = it }
        }
        val localVideoRecentHistoryEncoded by produceState(localVideoRecentHistoryPreference.defaultValue(), localVideoRecentHistoryPreference) {
            localVideoRecentHistoryPreference.changes().collect { value = it }
        }
        val rememberLastFolder by produceState(remember { rememberLastFolderPreference.get() }, rememberLastFolderPreference) {
            rememberLastFolderPreference.changes().collect { value = it }
        }
        val lastFolderPath by produceState(remember { lastFolderPathPreference.get() }, lastFolderPathPreference) {
            lastFolderPathPreference.changes().collect { value = it }
        }
        val autoScrollLastPlayed by produceState(remember { autoScrollLastPlayedPreference.get() }, autoScrollLastPlayedPreference) {
            autoScrollLastPlayedPreference.changes().collect { value = it }
        }
        val resumePositions by produceState(remember { resumePositionsPreference.get() }, resumePositionsPreference) {
            resumePositionsPreference.changes().collect { value = it }
        }
        val blacklistedVideoUris by produceState(initialValue = playerPreferences.blacklistedVideoUris().get()) {
            playerPreferences.blacklistedVideoUris().changes().collect { value = it }
        }
        val blacklistedFolderNamesPreference = remember { playerPreferences.localVideoBlacklistedFolders() }
        val blacklistedFolderNames by produceState(blacklistedFolderNamesPreference.get(), blacklistedFolderNamesPreference) {
            blacklistedFolderNamesPreference.changes().collect { value = it }
        }
        val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
        val permissionRequiredText = stringResource(TLMR.strings.local_video_permission_required)

        var hasPermission by remember {
            mutableStateOf(PlayerPermissionHelper.hasVideoPlaybackPermission(context))
        }
        var refreshKey by remember { mutableStateOf(0) }
        var lastScanAt by remember { mutableLongStateOf(0L) }
        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    val now = System.currentTimeMillis()
                    if (now - lastScanAt >= 15_000L) {
                        lastScanAt = now
                        refreshKey++
                    }
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }
        var pendingPickAfterPermission by remember { mutableStateOf(false) }
        var searchVisible by rememberSaveable { mutableStateOf(false) }
        var searchQuery by rememberSaveable { mutableStateOf("") }
        var treeTypeFilter by rememberSaveable { mutableStateOf("all") }
        var gridView by rememberSaveable { mutableStateOf(playerPreferences.localVideoGridView().get()) }
        val libraryGridState = rememberLazyGridState()
        val libraryListState = rememberLazyListState()
        var sortDialogVisible by remember { mutableStateOf(false) }
        var selectionActionsExpanded by remember { mutableStateOf(false) }
        var folderMenuExpanded by remember { mutableStateOf(false) }
        var playlistDialogVisible by remember { mutableStateOf(false) }
        var addToPlaylistDialogVisible by remember { mutableStateOf(false) }
        var fabMenuExpanded by remember { mutableStateOf(false) }
        var playLinkDialogVisible by remember { mutableStateOf(false) }
        var playLinkInput by rememberSaveable { mutableStateOf("") }
        var folderBlacklistDialogVisible by remember { mutableStateOf(false) }
        var folderToHide by remember { mutableStateOf<String?>(null) }
        var deleteDialogVisible by remember { mutableStateOf(false) }
        var renameDialogVisible by remember { mutableStateOf(false) }
        var detailsDialogVisible by remember { mutableStateOf(false) }
        var blacklistDialogVisible by remember { mutableStateOf(false) }
        var copyDialogVisible by remember { mutableStateOf(false) }
        var copyInProgress by remember { mutableStateOf(false) }
        var moveDialogVisible by remember { mutableStateOf(false) }
        var moveInProgress by remember { mutableStateOf(false) }
        var pendingMoveSources by rememberSaveable { mutableStateOf("") }
        var pendingMoveOperationId by rememberSaveable { mutableStateOf<String?>(null) }
        var pendingMoveDialogVisible by remember { mutableStateOf(false) }
        var operationsDialogVisible by remember { mutableStateOf(false) }
        var operationsRefresh by remember { mutableStateOf(0) }
        var liveOperationProgress by remember { mutableStateOf<Map<String, LocalFileOperationLiveProgress>>(emptyMap()) }
        LaunchedEffect(operationsDialogVisible) {
            if (!operationsDialogVisible) {
                liveOperationProgress = emptyMap()
            } else {
                val workManager = WorkManager.getInstance(context)
                while (operationsDialogVisible) {
                    val snapshot = withContext(Dispatchers.IO) {
                        LocalFileOperationStore(context).getOperations(100)
                            .filter { LocalFileOperationPolicy.isActive(it.state) }
                            .mapNotNull { operation ->
                                val info = runCatching {
                                    workManager.getWorkInfosForUniqueWork("local-file-operation-${operation.id}").get()
                                        .firstOrNull { it.state == androidx.work.WorkInfo.State.RUNNING }
                                }.getOrNull() ?: return@mapNotNull null
                                val data = info.progress
                                val progress = LocalFileOperationLiveProgress.create(
                                    currentBytes = data.getLong(LocalVideoCopyWorker.KEY_CURRENT_BYTES, -1L),
                                    totalBytes = data.getLong(LocalVideoCopyWorker.KEY_TOTAL_BYTES, -1L),
                                    currentSource = data.getString(LocalVideoCopyWorker.KEY_CURRENT_SOURCE),
                                ) ?: return@mapNotNull null
                                operation.id to progress
                            }.toMap()
                    }
                    liveOperationProgress = snapshot
                    operationsRefresh++
                    kotlinx.coroutines.delay(750)
                }
            }
        }
        var renameTargetUri by rememberSaveable { mutableStateOf<String?>(null) }
        var renameValue by rememberSaveable { mutableStateOf("") }
        var playlistRenameDialogVisible by remember { mutableStateOf(false) }
        var playlistDeleteDialogVisible by remember { mutableStateOf(false) }
        var playlistEditDialogVisible by remember { mutableStateOf(false) }
        var playlistMenuExpanded by remember { mutableStateOf(false) }
        var removeUnavailablePlaylistItems by rememberSaveable { mutableStateOf(false) }
        var editingPlaylistUris by rememberSaveable { mutableStateOf<Set<String>>(emptySet()) }
        var playlistName by rememberSaveable { mutableStateOf("") }
        // Selection is intentionally transient: every fresh visit starts in browse mode.
        var selectedVideoUris by remember { mutableStateOf<Set<String>>(emptySet()) }
        var selectedTreeDocumentIds by rememberSaveable { mutableStateOf<Set<String>>(emptySet()) }
        var treeActionMenuExpanded by remember { mutableStateOf(false) }
        var treeRenameDialogVisible by remember { mutableStateOf(false) }
        var treeCreateFolderDialogVisible by remember { mutableStateOf(false) }
        var treeDetailsDialogVisible by remember { mutableStateOf(false) }
        var treeDeleteDialogVisible by remember { mutableStateOf(false) }
        var treePendingOperation by remember { mutableStateOf<String?>(null) }
        var treeOperationInProgress by remember { mutableStateOf(false) }
        var treeClipboardUris by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
        var treeClipboardOperation by rememberSaveable { mutableStateOf<String?>(null) }
        var treeClipboardSourceParent by rememberSaveable { mutableStateOf<String?>(null) }
        var treeNameInput by rememberSaveable { mutableStateOf("") }
        var manageTreeUri by rememberSaveable { mutableStateOf(playerPreferences.localVideoManageTreeUri().get()) }
        val initialTreeRootId = manageTreeUri.takeIf { it.isNotBlank() }
            ?.let { runCatching { DocumentsContract.getTreeDocumentId(it.toUri()) }.getOrNull() }.orEmpty()
        val initialTreePath = remember(manageTreeUri, rememberLastFolder, lastFolderPath) {
            if (initialTreeRootId.isBlank()) emptyList()
            else if (rememberLastFolder) {
                LocalMediaBrowserPath.decode(initialTreeRootId, lastFolderPath)
            } else listOf(initialTreeRootId)
        }
        var treePathIds by rememberSaveable { mutableStateOf(initialTreePath) }
        LaunchedEffect(treePathIds, manageTreeUri, rememberLastFolder) {
            if (rememberLastFolder) {
                val rootId = manageTreeUri.takeIf { it.isNotBlank() }
                    ?.let { runCatching { DocumentsContract.getTreeDocumentId(it.toUri()) }.getOrNull() }.orEmpty()
                playerPreferences.localVideoLastFolderPath().set(LocalMediaBrowserPath.encode(LocalMediaBrowserPath.normalize(rootId, treePathIds)))
            } else {
                playerPreferences.localVideoLastFolderPath().set("")
            }
        }
        var pendingDestinationOperationId by rememberSaveable { mutableStateOf<String?>(null) }
        var selectedPlaylist by rememberSaveable { mutableStateOf<String?>(null) }
        val savedPlaylists = remember(localVideoPlaylistsEncoded) {
            readLocalMediaPlaylists(localVideoPlaylistsEncoded)
        }
        val recentVideos = remember(localVideoRecentHistoryEncoded) {
            readRecentLocalVideos(localVideoRecentHistoryEncoded)
        }
        var selectedFolder by rememberSaveable { mutableStateOf<String?>(null) }
        var selectedPage by rememberSaveable {
            mutableStateOf(if (playerPreferences.localVideoViewMode().get() == LocalVideoViewMode.TREE) LocalVideoPage.FILES else LocalVideoPage.FOLDERS)
        }
        val backAction = LocalMediaBrowserNavigationPolicy.backAction(
            hasVideoSelection = selectedVideoUris.isNotEmpty(),
            hasFileSelection = selectedTreeDocumentIds.isNotEmpty(),
            page = selectedPage,
            hasFolder = selectedFolder != null,
            hasPlaylist = selectedPlaylist != null,
            fileDepth = treePathIds.size,
        )
        BackHandler(enabled = backAction != LocalMediaBrowserNavigationPolicy.BackAction.EXIT_SCREEN) {
            when (backAction) {
                LocalMediaBrowserNavigationPolicy.BackAction.CLEAR_VIDEO_SELECTION -> selectedVideoUris = emptySet()
                LocalMediaBrowserNavigationPolicy.BackAction.CLEAR_FILE_SELECTION -> selectedTreeDocumentIds = emptySet()
                LocalMediaBrowserNavigationPolicy.BackAction.UP_FOLDER -> {
                    selectedFolder = null
                    selectedPage = LocalVideoPage.FOLDERS
                }
                LocalMediaBrowserNavigationPolicy.BackAction.UP_FILE_PATH -> treePathIds = LocalMediaBrowserNavigation.up(treePathIds)
                LocalMediaBrowserNavigationPolicy.BackAction.RETURN_TO_FOLDERS -> {
                    selectedPage = LocalVideoPage.FOLDERS
                    treePathIds = treePathIds.take(1)
                }
                LocalMediaBrowserNavigationPolicy.BackAction.RETURN_TO_PLAYLISTS -> {
                    selectedPlaylist = null
                    selectedPage = LocalVideoPage.PLAYLISTS
                }
                LocalMediaBrowserNavigationPolicy.BackAction.EXIT_SCREEN -> navigator.pop()
            }
        }
        var folderGridColumns by rememberSaveable {
            mutableStateOf(LocalMediaBrowserGridColumns.normalize(playerPreferences.localVideoFolderGridColumns().get()))
        }
        var videoGridColumns by rememberSaveable {
            mutableStateOf(LocalMediaBrowserGridColumns.normalize(playerPreferences.localVideoVideoGridColumns().get()))
        }
        var sortOrder by rememberSaveable {
            mutableStateOf(
                LocalVideoSortOrder.entries.firstOrNull { it.key == playerPreferences.localVideoSortOrder().get() }
                    ?: LocalVideoSortOrder.RECENT,
            )
        }
        var folderSort by rememberSaveable(stateSaver = LocalVideoSortSelection.Saver) {
            mutableStateOf(
                LocalVideoSortSelection.fromPreference(
                    playerPreferences.localVideoFolderSortOrder().get(),
                    sortOrder.key,
                ),
            )
        }
        var videoSort by rememberSaveable(stateSaver = LocalVideoSortSelection.Saver) {
            mutableStateOf(
                LocalVideoSortSelection.fromPreference(
                    playerPreferences.localVideoVideoSortOrder().get(),
                    sortOrder.key,
                ),
            )
        }
        var sortAscending by rememberSaveable { mutableStateOf(folderSort.ascending) }
        var viewMode by rememberSaveable { mutableStateOf(playerPreferences.localVideoViewMode().get()) }
        var folderFields by rememberSaveable { mutableStateOf(playerPreferences.localVideoFolderFields().get()) }
        var videoFields by rememberSaveable { mutableStateOf(playerPreferences.localVideoVideoFields().get()) }

        val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }.onFailure {
                    // Some document providers issue a temporary-only grant. Playback can
                    // still start now; the player must not assume the grant survives reboot.
                    logcat(LogPriority.WARN) { "Could not persist local video access: ${it.message}" }
                }
                val title = runCatching {
                    context.contentResolver.query(
                        uri,
                        arrayOf(OpenableColumns.DISPLAY_NAME),
                        null,
                        null,
                        null,
                    )?.use { cursor ->
                        val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (cursor.moveToFirst() && column >= 0 && !cursor.isNull(column)) cursor.getString(column) else null
                    }
                }.getOrNull()?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment ?: "Local media"
                runCatching {
                    context.startActivity(PlayerActivity.newLocalFileIntent(context, uri).putExtra("video_title", title))
                }.onFailure {
                    context.toast("Could not open this media file")
                    logcat(LogPriority.ERROR) { "Failed to launch local media player: ${it.message}" }
                }
            }
        }

        val manageFolderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                            android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                    )
                }.onSuccess {
                    manageTreeUri = uri.toString()
                    playerPreferences.localVideoManageTreeUri().set(manageTreeUri)
                    val rootDocumentId = DocumentsContract.getTreeDocumentId(uri)
                    if (pendingDestinationOperationId == null) {
                        treePathIds = LocalMediaBrowserNavigation.normalize(rootDocumentId, listOf(rootDocumentId))
                        selectedPage = LocalVideoPage.FILES
                        selectedFolder = null
                        selectedPlaylist = null
                        refreshKey++
                    }
                    val operationId = pendingDestinationOperationId
                    pendingDestinationOperationId = null
                    if (operationId != null) {
                        val store = LocalFileOperationStore(context)
                        val operation = store.getOperation(operationId)
                        if (operation == null) {
                            context.toast("Operation history entry was not found")
                        } else {
                            runCatching {
                                val retry = LocalFileOperationRetryPolicy.prepareDestination(operation, uri.toString())
                                    ?: error("This permission-blocked operation cannot be resumed with the selected folder.")
                                val destinationChanged = store.updateDestination(operationId, retry.treeUri)
                                val request = OneTimeWorkRequestBuilder<LocalVideoCopyWorker>()
                                    .setInputData(
                                        LocalVideoCopyWorker.input(
                                            retry.treeUri,
                                            retry.sourceUris,
                                            retry.operation,
                                            retry.operationId,
                                        ),
                                    )
                                    .addTag("local-file-operation-$operationId")
                                    .build()
                                // Persist queued before WorkManager can start the worker. This
                                // prevents a fast worker's running state from being overwritten.
                                store.updateState(operationId, "queued")
                                WorkManager.getInstance(context).enqueueUniqueWork(
                                    "local-file-operation-$operationId",
                                    ExistingWorkPolicy.REPLACE,
                                    request,
                                )
                                destinationChanged
                            }.onSuccess { destinationChanged ->
                                context.toast(
                                    if (destinationChanged) {
                                        "New destination selected. All files will be copied into this folder."
                                    } else {
                                        "Destination access restored. Remaining files queued."
                                    },
                                )
                            }.onFailure { error ->
                                runCatching {
                                    store.updateState(
                                        operationId,
                                        "failed",
                                        error.message ?: "Could not resume operation",
                                    )
                                }
                                context.toast("Could not resume operation: ${error.message ?: "unknown error"}")
                            }
                            operationsRefresh++
                        }
                    } else {
                        context.toast("Folder access granted")
                    }
                }.onFailure {
                    context.toast("Could not retain folder access")
                }
            }
        }

        val deleteRequestLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.StartIntentSenderForResult(),
        ) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                selectedVideoUris = emptySet()
                refreshKey++
                context.toast("Selected videos deleted")
            } else {
                context.toast("Delete was not approved")
            }
        }

        val moveDeleteRequestLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.StartIntentSenderForResult(),
        ) { result ->
            moveInProgress = false
            pendingMoveOperationId?.let { operationId ->
                LocalFileOperationStore(context).updateState(
                    operationId,
                    if (result.resultCode == Activity.RESULT_OK) "completed" else "deletion_declined",
                )
            }
            context.getSharedPreferences(LocalVideoCopyWorker.PREFS_NAME, android.content.Context.MODE_PRIVATE)
                .edit()
                .putString("state", if (result.resultCode == Activity.RESULT_OK) "completed" else "deletion_declined")
                .putLong("updated_at", System.currentTimeMillis())
                .apply()
            pendingMoveDialogVisible = false
            if (result.resultCode == Activity.RESULT_OK) {
                selectedVideoUris = emptySet()
                refreshKey++
                context.toast("Videos moved")
            } else {
                context.toast("Original files were kept; copied files remain in the destination")
            }
        }

        LaunchedEffect(Unit) {
            val legacyJournal = context.getSharedPreferences(
                LocalVideoCopyWorker.PREFS_NAME,
                android.content.Context.MODE_PRIVATE,
            )
            if (legacyJournal.getString("state", "") == "awaiting_delete_consent") {
                val legacyId = legacyJournal.getString("operation_id", null)
                    ?: "legacy-move-${legacyJournal.getLong("updated_at", 0L)}"
                val legacySourceJournal = legacyJournal.getString("source_uris", "").orEmpty()
                val legacyCompletedJournal = legacyJournal.getString("completed_sources", "").orEmpty()
                val legacySources = LocalFileOperationLegacyMigrationPolicy.completedSources(
                    legacySourceJournal,
                    legacyCompletedJournal,
                )
                val legacyTree = legacyJournal.getString("tree_uri", "").orEmpty()
                if (legacySources != null && legacyTree.isNotBlank()) {
                    val store = LocalFileOperationStore(context)
                    store.ensureOperation(legacyId, LocalVideoCopyWorker.OPERATION_MOVE, legacyTree, legacySources)
                    legacySources.forEach { source ->
                        // The legacy format did not persist destination names. This marker is
                        // only used for an already-copied move awaiting source-delete approval.
                        store.reserveDestinationName(legacyId, source, "Recovered copy")
                        store.markSourceCompleted(legacyId, source, "Recovered copy")
                    }
                    store.updateState(legacyId, "awaiting_delete_consent")
                } else {
                    // Never offer deletion when the old journal cannot prove every source
                    // has a completed copy. Keep originals untouched and require a fresh copy.
                    legacyJournal.edit()
                        .putString("state", "interrupted")
                        .putString("error", "Legacy move progress was incomplete or invalid; originals were kept.")
                        .putLong("updated_at", System.currentTimeMillis())
                        .apply()
                }
            }
            // Reconcile journal entries with WorkManager after process death or a force-stop.
            // The SQLite journal survives independently, so "running" must not remain stale
            // when WorkManager no longer has a corresponding request.
            withContext(Dispatchers.IO) {
                val store = LocalFileOperationStore(context)
                val workManager = WorkManager.getInstance(context)
                store.getOperations(500)
                    .filter { LocalFileOperationPolicy.isActive(it.state) }
                    .forEach { operation ->
                        val workInfos = runCatching {
                            workManager.getWorkInfosForUniqueWork("local-file-operation-${operation.id}").get()
                        }.getOrNull()
                        // A unique-work name can retain prior terminal entries after REPLACE.
                        // Prefer a currently active request so an older terminal entry cannot
                        // incorrectly mark a newly queued/running operation as finished.
                        val workStateName = LocalFileOperationPolicy.latestRelevantWorkState(
                            workInfos.orEmpty().map { it.state.name },
                        )
                        val workState = workStateName?.let { name ->
                            runCatching { androidx.work.WorkInfo.State.valueOf(name) }.getOrNull()
                        }
                        val recoveredState = LocalFileOperationPolicy.stateAfterWorkObserved(workState?.name, operation.type)
                        if (recoveredState != operation.state) {
                            store.updateState(
                                operation.id,
                                recoveredState,
                                if (recoveredState == "interrupted") "WorkManager no longer has this operation. Retry to continue." else null,
                            )
                        }
                    }
            }
            val pendingMove = LocalFileOperationStore(context).getOperations()
                .firstOrNull { it.state == "awaiting_delete_consent" }
            if (pendingMove != null) {
                pendingMoveOperationId = pendingMove.id
                pendingMoveSources = pendingMove.sourceUris
                pendingMoveDialogVisible = pendingMoveSources.isNotBlank()
            }
        }

        val renameRequestLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.StartIntentSenderForResult(),
        ) { result ->
            val target = renameTargetUri?.let(Uri::parse)
            val newName = renameValue.trim()
            if (result.resultCode == Activity.RESULT_OK && target != null && newName.isNotBlank()) {
                runCatching {
                    val values = ContentValues().apply { put(MediaStore.MediaColumns.DISPLAY_NAME, newName) }
                    context.contentResolver.update(target, values, null, null)
                }.onSuccess {
                    selectedVideoUris = emptySet()
                    refreshKey++
                    context.toast("File renamed")
                }.onFailure {
                    logcat(LogPriority.ERROR) { "Failed to rename local video: ${it.message}" }
                    context.toast("Could not rename this file")
                }
            } else if (result.resultCode != Activity.RESULT_OK) {
                context.toast("Rename permission was not approved")
            }
            renameTargetUri = null
            renameValue = ""
        }

        val permissionLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) { permissions ->
            if (permissions.values.any { it }) {
                hasPermission = true
                if (pendingPickAfterPermission) {
                    pendingPickAfterPermission = false
                    filePicker.launch(arrayOf("video/*", "audio/*", "application/octet-stream"))
                }
            } else {
                context.toast(permissionRequiredText)
            }
        }

        val requestPermissions: (pickAfter: Boolean) -> Unit = { pickAfter ->
            pendingPickAfterPermission = pickAfter
            permissionLauncher.launch(PlayerPermissionHelper.getVideoPlaybackPermissions())
        }

        val videos by produceState<List<LocalVideoItem>?>(initialValue = null, hasPermission, refreshKey) {
            if (hasPermission) lastScanAt = System.currentTimeMillis()
            value = if (!hasPermission) {
                emptyList()
            } else {
                withContext(Dispatchers.IO) {
                    runCatching { queryLocalVideos(context) }
                        .onFailure { logcat(LogPriority.ERROR) { "Failed to query local videos: ${it.message}" } }
                        .getOrDefault(emptyList())
                }
            }
        }

        LaunchedEffect(videos) {
            val availableUris = videos.orEmpty().mapTo(mutableSetOf()) { it.uri.toString() }
            selectedVideoUris = selectedVideoUris.intersect(availableUris)
        }

        val activePlaylist = savedPlaylists.firstOrNull { it.name == selectedPlaylist }
        val detailsVideo = videos.orEmpty().firstOrNull { it.uri.toString() in selectedVideoUris }

        if (detailsDialogVisible && detailsVideo != null) {
            val extension = detailsVideo.title.substringAfterLast('.', "").takeIf { it.isNotBlank() }
            val mimeType = runCatching { context.contentResolver.getType(detailsVideo.uri) }.getOrNull()
            val dateAdded = detailsVideo.dateAddedSeconds.takeIf { it > 0 }?.let {
                java.text.DateFormat.getDateTimeInstance().format(java.util.Date(it * 1000L))
            } ?: "Unknown"
            AlertDialog(
                onDismissRequest = { detailsDialogVisible = false },
                title = { Text("File details") },
                text = {
                    Column(modifier = Modifier.heightIn(max = 420.dp)) {
                        val details = buildList {
                            add("Name" to detailsVideo.title)
                            detailsVideo.filePath?.takeIf(String::isNotBlank)?.let { add("Location" to it) }
                            detailsVideo.folderName?.takeIf(String::isNotBlank)?.let { add("Folder" to it) }
                            add("Format" to (extension?.uppercase() ?: mimeType ?: "Unknown"))
                            mimeType?.let { add("MIME type" to it) }
                            detailsVideo.sizeBytes.takeIf { it > 0 }?.let { add("Size" to Formatter.formatShortFileSize(context, it)) }
                            detailsVideo.durationMs.takeIf { it > 0 }?.let { add("Duration" to DateUtils.formatElapsedTime(it / 1000)) }
                            LocalVideoMetadataPolicy.formatResolution(detailsVideo.widthPx, detailsVideo.heightPx)
                                .takeIf { it != "Unknown" }?.let { add("Resolution" to it) }
                            if (dateAdded != "Unknown") add("Date added" to dateAdded)
                            detailsVideo.uri.scheme?.takeIf(String::isNotBlank)?.let { add("Source" to it) }
                        }
                        if (selectedVideoUris.size > 1) {
                            Text(
                                text = "1 of ${selectedVideoUris.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = MaterialTheme.padding.small),
                            )
                        }
                        details.forEach { (label, value) ->
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = MaterialTheme.padding.extraSmall)) {
                                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(value, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { detailsDialogVisible = false }) { Text("Close") }
                },
            )
        }

        if (blacklistDialogVisible) {
            AlertDialog(
                onDismissRequest = { blacklistDialogVisible = false },
                title = { Text(stringResource(MR.strings.action_manage_blacklist)) },
                text = {
                    if (blacklistedVideoUris.isEmpty()) {
                        Text("No blacklisted videos")
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                            items(blacklistedVideoUris.sorted(), key = { it }) { uri ->
                                val displayTitle = videos.orEmpty().firstOrNull { it.uri.toString() == uri }?.title ?: uri
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = displayTitle,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    TextButton(
                                        onClick = {
                                            val preference = playerPreferences.blacklistedVideoUris()
                                            preference.set(preference.get() - uri)
                                        },
                                    ) {
                                        Text(stringResource(MR.strings.action_unblacklist))
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = blacklistedVideoUris.isNotEmpty(),
                        onClick = { playerPreferences.blacklistedVideoUris().set(emptySet()) },
                    ) {
                        Text(stringResource(MR.strings.action_clear_blacklist))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { blacklistDialogVisible = false }) { Text("Close") }
                },
            )
        }

        if (copyDialogVisible) {
            AlertDialog(
                onDismissRequest = { if (!copyInProgress) copyDialogVisible = false },
                title = { Text("Copy selected videos") },
                text = { Text(if (manageTreeUri.isBlank()) "Grant access to a destination folder using the folder icon first." else "Copy " + selectedVideoUris.size + " selected item(s)? Original files will remain unchanged.") },
                confirmButton = {
                    TextButton(enabled = !copyInProgress && manageTreeUri.isNotBlank() && selectedVideoUris.isNotEmpty(), onClick = {
                        val destination = runCatching { Uri.parse(manageTreeUri) }.getOrNull()
                        val sources = videos.orEmpty().filter { it.uri.toString() in selectedVideoUris }
                        if (destination == null || sources.isEmpty()) { context.toast("Choose a destination and select accessible videos"); return@TextButton }
                        if (sources.size > 50) {
                            context.toast("Select up to 50 files per background copy")
                            return@TextButton
                        }
                        val operationId = java.util.UUID.randomUUID().toString()
                        runCatching {
                            val operationStore = LocalFileOperationStore(context)
                            operationStore.ensureOperation(
                                operationId,
                                LocalVideoCopyWorker.OPERATION_COPY,
                                destination.toString(),
                                sources.map { it.uri.toString() },
                            )
                            val request = OneTimeWorkRequestBuilder<LocalVideoCopyWorker>()
                                .setInputData(
                                    LocalVideoCopyWorker.input(
                                        destination.toString(),
                                        sources.map { it.uri.toString() },
                                        LocalVideoCopyWorker.OPERATION_COPY,
                                        operationId,
                                    ),
                                )
                                .addTag("local-file-operation-$operationId")
                                .build()
                            WorkManager.getInstance(context).enqueueUniqueWork(
                                "local-file-operation-$operationId",
                                ExistingWorkPolicy.KEEP,
                                request,
                            )
                        }.onSuccess {
                            copyInProgress = false
                            copyDialogVisible = false
                            selectedVideoUris = emptySet()
                            context.toast("Copy started. Progress will appear in notifications.")
                        }.onFailure { error ->
                            copyInProgress = false
                            logcat(LogPriority.ERROR) { "Failed to enqueue local video copy: " + error.message }
                            context.toast("Could not start copy: " + (error.message ?: "unknown error"))
                        }
                    }) { Text(if (copyInProgress) "Copying…" else "Copy") }
                },
                dismissButton = { TextButton(enabled = !copyInProgress, onClick = { copyDialogVisible = false }) { Text(stringResource(TLMR.strings.local_video_cancel)) } },
            )
        }
        if (operationsDialogVisible) {
            val operations = remember(operationsRefresh) {
                LocalFileOperationStore(context).getOperations()
            }
            AlertDialog(
                onDismissRequest = { operationsDialogVisible = false },
                title = { Text("File operations") },
                text = {
                    LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                        if (operations.isEmpty()) {
                            item { Text("No recorded operations yet.") }
                        }
                        items(operations, key = { it.id }) { operation ->
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                Text(
                                    LocalFileOperationPolicy.title(operation.type) + " • " +
                                        operation.state.replace('_', ' '),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                val liveProgress = liveOperationProgress[operation.id]
                                if (liveProgress != null) {
                                    Text(
                                        liveProgress.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (liveProgress.totalBytes == null) {
                                        LinearProgressIndicator(
                                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                        )
                                    } else {
                                        LinearProgressIndicator(
                                            progress = { liveProgress.fraction },
                                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                        )
                                    }
                                }
                                Text(
                                    LocalFileOperationProgress.summary(operation.completed, operation.total),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                val operationProgress = LocalFileOperationProgress.fraction(operation.completed, operation.total)
                                LinearProgressIndicator(
                                    progress = { operationProgress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                )
                                if (!operation.error.isNullOrBlank()) {
                                    Text(operation.error, color = MaterialTheme.colorScheme.error)
                                }
                                if (LocalFileOperationPolicy.awaitsDeleteApproval(operation.state)) {
                                    Text(
                                        "Copied successfully. Originals are still kept until you approve deletion.",
                                        color = MaterialTheme.colorScheme.primary,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    TextButton(onClick = {
                                        pendingMoveOperationId = operation.id
                                        pendingMoveSources = operation.sourceUris
                                        pendingMoveDialogVisible = pendingMoveSources.isNotBlank()
                                    }) { Text("Review move") }
                                }
                                val activeOperation = LocalFileOperationPolicy.isActive(operation.state)
                                val retryableOperation = LocalFileOperationPolicy.canRetry(operation.state)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (activeOperation) {
                                        TextButton(onClick = {
                                            coroutineScope.launch {
                                                val workManager = WorkManager.getInstance(context)
                                                val uniqueName = "local-file-operation-${operation.id}"
                                                runCatching {
                                                    withContext(Dispatchers.IO) {
                                                        // Wait for WorkManager to accept cancellation, then wait for
                                                        // the worker to reach a terminal state before changing SQLite.
                                                        workManager.cancelUniqueWork(uniqueName).result.get()
                                                        repeat(40) {
                                                            val infos = workManager.getWorkInfosForUniqueWork(uniqueName).get()
                                                            if (infos.isNotEmpty() && infos.all { it.state.isFinished }) {
                                                                val terminal = infos.last().state
                                                                val recoveredState = LocalFileOperationPolicy.stateAfterWorkFinished(terminal.name, operation.type)
                                                                if (recoveredState != null) {
                                                                    LocalFileOperationStore(context).updateState(operation.id, recoveredState)
                                                                }
                                                                return@withContext true
                                                            }
                                                            Thread.sleep(250)
                                                        }
                                                        false
                                                    }
                                                }.onSuccess { stopped ->
                                                    if (!stopped) {
                                                        context.toast("Cancellation requested; waiting for the worker to stop")
                                                    }
                                                }.onFailure { error ->
                                                    context.toast("Could not cancel operation: ${error.message ?: "unknown error"}")
                                                }
                                                operationsRefresh++
                                            }
                                        }) { Text("Cancel") }
                                    }
                                    if (LocalFileOperationPolicy.needsDestination(operation.state)) {
                                        TextButton(onClick = {
                                            pendingDestinationOperationId = operation.id
                                            manageFolderPicker.launch(null)
                                        }) { Text("Choose folder") }
                                    }
                                    if (retryableOperation && operation.state != "needs_permission") {
                                        TextButton(onClick = {
                                            runCatching {
                                                val retry = LocalFileOperationRetryPolicy.prepare(operation)
                                                    ?: error("This operation record is invalid or cannot be retried.")
                                                val request = OneTimeWorkRequestBuilder<LocalVideoCopyWorker>()
                                                    .setInputData(
                                                        LocalVideoCopyWorker.input(
                                                            retry.treeUri,
                                                            retry.sourceUris,
                                                            retry.operation,
                                                            retry.operationId,
                                                        ),
                                                    )
                                                    .addTag("local-file-operation-${retry.operationId}")
                                                    .build()
                                                // Commit the queued state before enqueueing: a fast worker must
                                                // never have its newer "running" state overwritten by this UI.
                                                LocalFileOperationStore(context).updateState(retry.operationId, "queued")
                                                WorkManager.getInstance(context).enqueueUniqueWork(
                                                    "local-file-operation-${retry.operationId}",
                                                    ExistingWorkPolicy.REPLACE,
                                                    request,
                                                )
                                            }.onFailure { error ->
                                                runCatching {
                                                    LocalFileOperationStore(context).updateState(
                                                        operation.id,
                                                        "failed",
                                                        error.message ?: "Could not retry operation",
                                                    )
                                                }
                                                context.toast("Could not retry: ${error.message ?: "unknown error"}")
                                            }
                                            operationsRefresh++
                                        }) { Text("Retry") }
                                    }
                                    if (LocalFileOperationPolicy.canRemoveHistory(operation.state)) {
                                        TextButton(onClick = {
                                            LocalFileOperationStore(context).deleteOperation(operation.id)
                                            operationsRefresh++
                                        }) { Text("Remove history") }
                                    }
                                }
                                Text(
                                    java.text.DateFormat.getDateTimeInstance().format(java.util.Date(operation.updatedAt)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { operationsRefresh++ }) { Text("Refresh") }
                },
                dismissButton = {
                    TextButton(onClick = { operationsDialogVisible = false }) { Text("Close") }
                },
            )
        }

        if (pendingMoveDialogVisible) {
            val pendingUris = pendingMoveSources.lineSequence().mapNotNull { raw ->
                runCatching { Uri.parse(raw) }.getOrNull()
            }.filter { it.scheme == "content" && it.authority == MediaStore.AUTHORITY }.toList()
            AlertDialog(
                onDismissRequest = { },
                title = { Text("Finish interrupted move?") },
                text = {
                    Text(
                        "The videos were copied, but Animetail did not finish deleting the originals. " +
                            "The originals are still kept. Review and approve Android's deletion request to finish the move, " +
                            "or keep both sets of files."
                    )
                },
                confirmButton = {
                    TextButton(
                        enabled = pendingUris.isNotEmpty() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R,
                        onClick = {
                            runCatching {
                                val request = MediaStore.createDeleteRequest(context.contentResolver, pendingUris)
                                moveDeleteRequestLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
                            }.onFailure {
                                context.toast("Could not request deletion approval; originals remain safe")
                            }
                        },
                    ) { Text("Review deletion") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        pendingMoveOperationId?.let { operationId ->
                            LocalFileOperationStore(context).updateState(operationId, "deletion_declined")
                        }
                        context.getSharedPreferences(LocalVideoCopyWorker.PREFS_NAME, android.content.Context.MODE_PRIVATE)
                            .edit().putString("state", "deletion_declined")
                            .putLong("updated_at", System.currentTimeMillis()).apply()
                        pendingMoveDialogVisible = false
                        context.toast("Kept original files")
                    }) { Text("Keep originals") }
                },
            )
        }

        if (moveDialogVisible) {
            val moveSources = videos.orEmpty().filter { it.uri.toString() in selectedVideoUris }
            val supportedMove = moveSources.isNotEmpty() && moveSources.size == selectedVideoUris.size && moveSources.all { it.uri.scheme == "content" && it.uri.authority == MediaStore.AUTHORITY }
            AlertDialog(
                onDismissRequest = { if (!moveInProgress) moveDialogVisible = false },
                title = { Text("Move selected videos") },
                text = { Text(if (manageTreeUri.isBlank()) "Grant destination-folder access first." else if (!supportedMove) "Move is currently supported only for selected MediaStore videos. Use Copy for other content sources." else "Files will be copied first. Android will then ask permission to delete the originals. If you decline, originals stay and the copies remain.") },
                confirmButton = {
                    TextButton(enabled = !moveInProgress && manageTreeUri.isNotBlank() && supportedMove, onClick = {
                        val destination = runCatching { Uri.parse(manageTreeUri) }.getOrNull()
                        if (destination == null) { context.toast("Choose a valid destination folder"); return@TextButton }
                        if (moveSources.size > 50) {
                            context.toast("Select up to 50 files per background move")
                            return@TextButton
                        }
                        val operationId = java.util.UUID.randomUUID().toString()
                        runCatching {
                            val operationStore = LocalFileOperationStore(context)
                            operationStore.ensureOperation(
                                operationId,
                                LocalVideoCopyWorker.OPERATION_MOVE,
                                destination.toString(),
                                moveSources.map { it.uri.toString() },
                            )
                            val request = OneTimeWorkRequestBuilder<LocalVideoCopyWorker>()
                                .setInputData(
                                    LocalVideoCopyWorker.input(
                                        destination.toString(),
                                        moveSources.map { it.uri.toString() },
                                        LocalVideoCopyWorker.OPERATION_MOVE,
                                        operationId,
                                    ),
                                )
                                .addTag("local-file-operation-$operationId")
                                .build()
                            WorkManager.getInstance(context).enqueueUniqueWork(
                                "local-file-operation-$operationId",
                                ExistingWorkPolicy.KEEP,
                                request,
                            )
                        }.onSuccess {
                            moveInProgress = false
                            moveDialogVisible = false
                            context.toast("Move copy started. Originals are retained until deletion is approved.")
                        }.onFailure { error ->
                            logcat(LogPriority.ERROR) { "Failed to enqueue local video move: " + error.message }
                            context.toast("Could not start move: " + (error.message ?: "unknown error"))
                        }
                    }) { Text(if (moveInProgress) "Moving…" else "Copy, then delete originals") }
                },
                dismissButton = { TextButton(enabled = !moveInProgress, onClick = { moveDialogVisible = false }) { Text(stringResource(TLMR.strings.local_video_cancel)) } },
            )
        }
        if (renameDialogVisible) {
            AlertDialog(
                onDismissRequest = { renameDialogVisible = false },
                title = { Text("Rename video") },
                text = {
                    OutlinedTextField(
                        value = renameValue,
                        onValueChange = { renameValue = it },
                        singleLine = true,
                        label = { Text("File name") },
                    )
                },
                confirmButton = {
                    TextButton(
                        enabled = renameValue.isNotBlank() && renameValue.trim() != renameTargetUri?.let { raw ->
                            videos.orEmpty().firstOrNull { it.uri.toString() == raw }?.title
                        } && !renameValue.contains('/') && !renameValue.contains('\\'),
                        onClick = {
                            val target = renameTargetUri?.let(Uri::parse)
                            val newName = renameValue.trim()
                            renameDialogVisible = false
                            if (target != null) {
                                runCatching {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                        val request = MediaStore.createWriteRequest(context.contentResolver, listOf(target))
                                        renameRequestLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
                                    } else {
                                        val values = ContentValues().apply { put(MediaStore.MediaColumns.DISPLAY_NAME, newName) }
                                        context.contentResolver.update(target, values, null, null)
                                        selectedVideoUris = emptySet()
                                        refreshKey++
                                        context.toast("File renamed")
                                    }
                                }.onFailure {
                                    logcat(LogPriority.ERROR) { "Failed to request local video rename: ${it.message}" }
                                    context.toast("Could not rename this file")
                                }
                            }
                        },
                    ) { Text(stringResource(TLMR.strings.local_video_save)) }
                },
                dismissButton = {
                    TextButton(onClick = { renameDialogVisible = false }) {
                        Text(stringResource(TLMR.strings.local_video_cancel))
                    }
                },
            )
        }

        if (deleteDialogVisible) {
            val deletableUris = selectedVideoUris.mapNotNull { raw ->
                runCatching { Uri.parse(raw) }.getOrNull()?.takeIf {
                    it.scheme == "content" && it.authority == MediaStore.AUTHORITY
                }
            }
            AlertDialog(
                onDismissRequest = { deleteDialogVisible = false },
                title = { Text("Delete selected videos?") },
                text = {
                    Text(
                        if (deletableUris.isEmpty()) {
                            "No supported MediaStore videos are selected."
                        } else {
                            "Delete ${deletableUris.size} selected video(s) from this device? Android may ask you to confirm."
                        },
                    )
                },
                confirmButton = {
                    TextButton(
                        enabled = deletableUris.isNotEmpty(),
                        onClick = {
                            deleteDialogVisible = false
                            runCatching {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                    val request = MediaStore.createDeleteRequest(context.contentResolver, deletableUris)
                                    deleteRequestLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
                                } else {
                                    val deleted = deletableUris.count { context.contentResolver.delete(it, null, null) > 0 }
                                    selectedVideoUris = emptySet()
                                    refreshKey++
                                    context.toast("Deleted $deleted video(s)")
                                }
                            }.onFailure {
                                logcat(LogPriority.ERROR) { "Failed to delete local videos: ${it.message}" }
                                context.toast("Could not delete selected videos")
                            }
                        },
                    ) { Text(stringResource(TLMR.strings.local_video_delete)) }
                },
                dismissButton = {
                    TextButton(onClick = { deleteDialogVisible = false }) {
                        Text(stringResource(TLMR.strings.local_video_cancel))
                    }
                },
            )
        }

        if (playlistRenameDialogVisible && activePlaylist != null) {
            AlertDialog(
                onDismissRequest = { playlistRenameDialogVisible = false },
                title = { Text(stringResource(TLMR.strings.local_video_rename_playlist)) },
                text = {
                    OutlinedTextField(
                        value = playlistName,
                        onValueChange = { playlistName = it },
                        singleLine = true,
                        label = { Text(stringResource(TLMR.strings.local_video_playlist_name)) },
                    )
                },
                confirmButton = {
                    TextButton(
                        enabled = RustCoreEngine.normalizeLocalMediaPlaylistName(playlistName).isNotBlank() &&
                            !savedPlaylists.any {
                                it.name != activePlaylist.name &&
                                    it.name.equals(RustCoreEngine.normalizeLocalMediaPlaylistName(playlistName), ignoreCase = true)
                            },
                        onClick = {
                            val newName = RustCoreEngine.normalizeLocalMediaPlaylistName(playlistName)
                            val renamed = LocalVideoPlaylistPolicy.rename(
                                savedPlaylists,
                                activePlaylist.name,
                                newName,
                                { it.name },
                            ) { playlist, name -> playlist.copy(name = name) } ?: return@TextButton
                            writeLocalMediaPlaylists(playerPreferences, renamed)
                            selectedPlaylist = newName
                            playlistName = ""
                            playlistRenameDialogVisible = false
                            refreshKey++
                        },
                    ) { Text(stringResource(TLMR.strings.local_video_save)) }
                },
                dismissButton = {
                    TextButton(onClick = { playlistRenameDialogVisible = false }) {
                        Text(stringResource(TLMR.strings.local_video_cancel))
                    }
                },
            )
        }

        if (playlistDeleteDialogVisible && activePlaylist != null) {
            AlertDialog(
                onDismissRequest = { playlistDeleteDialogVisible = false },
                title = { Text(stringResource(TLMR.strings.local_video_delete_playlist)) },
                text = { Text(activePlaylist.name) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            writeLocalMediaPlaylists(playerPreferences, LocalVideoPlaylistPolicy.delete(savedPlaylists, activePlaylist.name) { it.name })
                            selectedPlaylist = null
                            playlistDeleteDialogVisible = false
                            refreshKey++
                        },
                    ) { Text(stringResource(TLMR.strings.local_video_delete)) }
                },
                dismissButton = {
                    TextButton(onClick = { playlistDeleteDialogVisible = false }) {
                        Text(stringResource(TLMR.strings.local_video_cancel))
                    }
                },
            )
        }

        if (playlistEditDialogVisible && activePlaylist != null) {
            val availableVideos = videos.orEmpty()
            val availableUris = availableVideos.mapTo(mutableSetOf()) { it.uri.toString() }
            val unavailableItems = activePlaylist.items.filter { it.uri.toString() !in availableUris }
            AlertDialog(
                onDismissRequest = {
                    playlistEditDialogVisible = false
                    editingPlaylistUris = emptySet()
                    removeUnavailablePlaylistItems = false
                },
                title = { Text(stringResource(TLMR.strings.local_video_edit_playlist) + ": " + activePlaylist.name) },
                text = {
                    Column {
                        Text(
                            text = "${editingPlaylistUris.size} selected",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                            items(availableVideos, key = { it.uri.toString() }) { video ->
                                val uri = video.uri.toString()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .toggleable(
                                            value = uri in editingPlaylistUris,
                                            role = Role.Checkbox,
                                            onValueChange = { checked ->
                                                editingPlaylistUris = if (checked) editingPlaylistUris + uri else editingPlaylistUris - uri
                                            },
                                        )
                                        .padding(vertical = MaterialTheme.padding.small),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = uri in editingPlaylistUris,
                                        onCheckedChange = null,
                                    )
                                    Text(text = video.title, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        if (unavailableItems.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .toggleable(
                                        value = removeUnavailablePlaylistItems,
                                        role = Role.Checkbox,
                                        onValueChange = { removeUnavailablePlaylistItems = it },
                                    )
                                    .padding(vertical = MaterialTheme.padding.small),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = removeUnavailablePlaylistItems,
                                    onCheckedChange = null,
                                )
                                Text(
                                    text = "Remove ${unavailableItems.size} unavailable item(s)",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val selectedItems = availableVideos.filter { it.uri.toString() in editingPlaylistUris }
                            val updatedItems = LocalVideoPlaylistPolicy.mergeSelection(
                                activePlaylist.items,
                                selectedItems,
                                availableUris,
                                removeUnavailablePlaylistItems,
                            ) { it.uri.toString() }
                            writeLocalMediaPlaylists(playerPreferences, savedPlaylists.map { if (it.name == activePlaylist.name) it.copy(items = updatedItems) else it })
                            playlistEditDialogVisible = false
                            editingPlaylistUris = emptySet()
                            removeUnavailablePlaylistItems = false
                            refreshKey++
                        },
                    ) { Text(stringResource(TLMR.strings.local_video_save_changes)) }
                },
                dismissButton = {
                    TextButton(onClick = {
                        playlistEditDialogVisible = false
                        editingPlaylistUris = emptySet()
                        removeUnavailablePlaylistItems = false
                    }) {
                        Text(stringResource(TLMR.strings.local_video_cancel))
                    }
                },
            )
        }
        if (playlistDialogVisible) {
            AlertDialog(
                onDismissRequest = { playlistDialogVisible = false },
                title = { Text(stringResource(TLMR.strings.local_video_save_playlist)) },
                text = {
                    OutlinedTextField(
                        value = playlistName,
                        onValueChange = { playlistName = it },
                        singleLine = true,
                        label = { Text(stringResource(TLMR.strings.local_video_playlist_name)) },
                    )
                },
                confirmButton = {
                    TextButton(
                        enabled = RustCoreEngine.normalizeLocalMediaPlaylistName(playlistName).isNotBlank() &&
                            (if (selectedVideoUris.isEmpty()) videos.orEmpty().isNotEmpty() else videos.orEmpty().any { it.uri.toString() in selectedVideoUris }),
                        onClick = {
                            val name = RustCoreEngine.normalizeLocalMediaPlaylistName(playlistName)
                            val selectedItems = if (selectedVideoUris.isEmpty()) videos.orEmpty() else
                                videos.orEmpty().filter { it.uri.toString() in selectedVideoUris }
                            val updated = LocalVideoPlaylistPolicy.replace(
                                savedPlaylists,
                                LocalMediaPlaylist(name, selectedItems),
                            ) { it.name }
                            writeLocalMediaPlaylists(playerPreferences, updated)
                            selectedPlaylist = name
                            selectedVideoUris = emptySet()
                            playlistName = ""
                            playlistDialogVisible = false
                            refreshKey++
                        },
                    ) { Text(stringResource(TLMR.strings.local_video_save)) }
                },
                dismissButton = {
                    TextButton(onClick = { playlistDialogVisible = false }) {
                        Text(stringResource(TLMR.strings.local_video_cancel))
                    }
                },
            )
        }

        if (playLinkDialogVisible) {
            val trimmedLink = playLinkInput.trim()
            val linkValid = trimmedLink.isBlank() || LocalMediaBrowserQuickActionsPolicy.isPlayableLink(trimmedLink)
            AlertDialog(
                onDismissRequest = { playLinkDialogVisible = false },
                title = { Text("Play Link") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = playLinkInput,
                            onValueChange = { playLinkInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Enter URL") },
                            placeholder = { Text("https://example.com/video.mp4") },
                            singleLine = true,
                            isError = !linkValid,
                        )
                        if (!linkValid) {
                            Text(
                                "Invalid URL protocol",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = trimmedLink.isNotBlank() && linkValid,
                        onClick = {
                            val title = trimmedLink.toUri().lastPathSegment?.substringAfterLast('/')?.ifBlank { trimmedLink } ?: trimmedLink
                            val request = NetworkStreamRequest(url = trimmedLink, title = title)
                            playLinkDialogVisible = false
                            playLinkInput = ""
                            context.startActivity(PlayerActivity.newStreamIntent(context, request))
                        },
                    ) { Text("Play") }
                },
                dismissButton = {
                    TextButton(onClick = { playLinkDialogVisible = false }) {
                        Text(stringResource(TLMR.strings.local_video_cancel))
                    }
                },
            )
        }
        if (addToPlaylistDialogVisible) {
            val selectedItems = videos.orEmpty().filter { it.uri.toString() in selectedVideoUris }
            AlertDialog(
                onDismissRequest = { addToPlaylistDialogVisible = false },
                title = { Text("Add to playlist") },
                text = {
                    if (savedPlaylists.isEmpty()) {
                        Text("No playlists yet.")
                    } else {
                        Column(modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                            savedPlaylists.forEach { playlist ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        playlist.name,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    TextButton(
                                        enabled = selectedItems.isNotEmpty(),
                                        onClick = {
                                            val updated = savedPlaylists.map { existing ->
                                                if (existing.name == playlist.name) {
                                                    existing.copy(
                                                        items = LocalVideoPlaylistPolicy.append(existing.items, selectedItems) { it.uri.toString() },
                                                    )
                                                } else {
                                                    existing
                                                }
                                            }
                                            writeLocalMediaPlaylists(playerPreferences, updated)
                                            selectedVideoUris = emptySet()
                                            addToPlaylistDialogVisible = false
                                            context.toast("Added to ${playlist.name}")
                                            refreshKey++
                                        },
                                    ) { Text("Add") }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        addToPlaylistDialogVisible = false
                        playlistName = ""
                        playlistDialogVisible = true
                    }) { Text("New playlist") }
                },
                dismissButton = {
                    TextButton(onClick = { addToPlaylistDialogVisible = false }) {
                        Text(stringResource(TLMR.strings.local_video_cancel))
                    }
                },
            )
        }
        folderToHide?.let { folder ->
            AlertDialog(
                onDismissRequest = { folderToHide = null },
                title = { Text("Hide folder") },
                text = { Text("\"$folder\" will be hidden from Home. Restore it later from More > Hidden folders.") },
                confirmButton = {
                    TextButton(onClick = {
                        val preference = playerPreferences.localVideoBlacklistedFolders()
                        preference.set(preference.get() + folder)
                        if (selectedFolder == folder) selectedFolder = null
                        folderToHide = null
                        context.toast("Folder hidden")
                    }) { Text("Hide") }
                },
                dismissButton = {
                    TextButton(onClick = { folderToHide = null }) {
                        Text(stringResource(TLMR.strings.local_video_cancel))
                    }
                },
            )
        }
        if (folderBlacklistDialogVisible) {
            AlertDialog(
                onDismissRequest = { folderBlacklistDialogVisible = false },
                title = { Text("Hidden folders") },
                text = {
                    if (blacklistedFolderNames.isEmpty()) {
                        Text("No hidden folders. Long-press a folder on Home to hide it.")
                    } else {
                        Column(modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                            blacklistedFolderNames.sorted().forEach { folder ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        folder,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    TextButton(onClick = {
                                        val preference = playerPreferences.localVideoBlacklistedFolders()
                                        preference.set(preference.get() - folder)
                                    }) { Text("Restore") }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = blacklistedFolderNames.isNotEmpty(),
                        onClick = { playerPreferences.localVideoBlacklistedFolders().set(emptySet()) },
                    ) { Text("Show all") }
                },
                dismissButton = {
                    TextButton(onClick = { folderBlacklistDialogVisible = false }) {
                        Text(stringResource(MR.strings.action_close))
                    }
                },
            )
        }

        Scaffold(
            containerColor = Color.Transparent,
            topBarScrollBehavior = scrollBehavior,
            floatingActionButton = {
                if (selectedVideoUris.isEmpty() && selectedTreeDocumentIds.isEmpty()) {
                    when (selectedPage) {
                        LocalVideoPage.LIBRARY -> {
                            val scopeVideos = videos.orEmpty()
                                .filterNot { it.uri.toString() in blacklistedVideoUris }
                                .filter { selectedPlaylist != null || selectedFolder == null || selectedFolder == RECENT_FOLDER_FILTER || it.folderName == selectedFolder }
                                .filter { it.title.contains(searchQuery, ignoreCase = true) }
                            val targetUri = LocalMediaBrowserQuickActionsPolicy.playTarget(
                                recentlyPlayedUris = recentVideos.map { it.uri.toString() },
                                visibleUris = scopeVideos.map { it.uri.toString() },
                            )
                            val target = scopeVideos.firstOrNull { it.uri.toString() == targetUri }
                            if (target != null) {
                                FloatingActionButton(onClick = {
                                    val queue = LocalVideoPlaybackQueue.build(
                                        target.uri.toString(),
                                        scopeVideos.map { it.uri.toString() },
                                        playerPreferences.localVideoPlayVisibleQueue().get(),
                                    ).map(Uri::parse)
                                    context.startActivity(PlayerActivity.newFileIntent(context, target.uri, target.title, queue))
                                }) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = "Play recently played or first video")
                                }
                            }
                        }
                        LocalVideoPage.FOLDERS, LocalVideoPage.RECENT, LocalVideoPage.PLAYLISTS -> {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AnimatedVisibility(visible = fabMenuExpanded) {
                                    Column(
                                        horizontalAlignment = Alignment.End,
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        SmallExtendedFloatingActionButton(
                                            text = { Text("Open File") },
                                            icon = { Icon(Icons.Outlined.VideoFile, contentDescription = null) },
                                            onClick = {
                                                fabMenuExpanded = false
                                                filePicker.launch(arrayOf("video/*", "audio/*", "application/octet-stream"))
                                            },
                                            expanded = true,
                                        )
                                        SmallExtendedFloatingActionButton(
                                            text = { Text("Open Link") },
                                            icon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                                            onClick = {
                                                fabMenuExpanded = false
                                                playLinkInput = ""
                                                playLinkDialogVisible = true
                                            },
                                            expanded = true,
                                        )
                                        SmallExtendedFloatingActionButton(
                                            text = { Text("Recently Played") },
                                            icon = { Icon(Icons.Outlined.History, contentDescription = null) },
                                            onClick = {
                                                fabMenuExpanded = false
                                                val video = recentVideos.firstOrNull()?.let { recent ->
                                                    videos.orEmpty().firstOrNull { it.uri == recent.uri }
                                                }
                                                if (video != null) {
                                                    context.startActivity(PlayerActivity.newFileIntent(context, video.uri, video.title, listOf(video.uri)))
                                                } else {
                                                    context.toast("No recently played videos")
                                                }
                                            },
                                            expanded = true,
                                        )
                                    }
                                }
                                FloatingActionButton(onClick = { fabMenuExpanded = !fabMenuExpanded }) {
                                    Icon(
                                        if (fabMenuExpanded) Icons.Outlined.Close else Icons.Outlined.PlayArrow,
                                        contentDescription = if (fabMenuExpanded) "Close menu" else "Open menu",
                                    )
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            },
            bottomBar = {
                if (selectedVideoUris.isEmpty() && selectedTreeDocumentIds.isEmpty()) {
                    LocalMediaBrowserBottomNavigation(
                        selectedPage = selectedPage,
                        onNavigate = { page ->
                            selectedFolder = null
                            selectedPlaylist = null
                            selectedPage = page
                            if (page == LocalVideoPage.FILES && manageTreeUri.isBlank()) {
                                manageFolderPicker.launch(null)
                            }
                        },
                    )
                }
            },
            topBar = { behavior ->
                if (selectedVideoUris.isNotEmpty()) {
                    val selectedItem = videos.orEmpty().singleOrNull { it.uri.toString() in selectedVideoUris }
                    val actions = LocalMediaBrowserUiPolicy.selectionActions(
                        selectedCount = selectedVideoUris.size,
                        renameSupported = selectedItem?.uri?.authority == MediaStore.AUTHORITY,
                    )
                    val visibleUris = LocalMediaBrowserUiPolicy.visibleVideoUris(videos.orEmpty(), selectedFolder, searchQuery)
                    val allVisibleSelected = LocalMediaBrowserSelection.isAllSelected(selectedVideoUris, visibleUris)
                    CompositionLocalProvider(
                        LocalAppearanceSurfaceCategory provides AppearanceSurfaceCategory.TOP_BAR,
                    ) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                        title = {
                            FloatingTopBarPill { Text("${selectedVideoUris.size} selected") }
                        },
                        navigationIcon = {
                            AppIconButton(onClick = { selectedVideoUris = emptySet() }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear selection")
                            }
                        },
                        actions = {
                            AppIconButton(onClick = {
                                val ordered = visibleUris.asSequence()
                                    .filter { it in selectedVideoUris }
                                    .mapNotNull { selectedUri -> videos.orEmpty().firstOrNull { it.uri.toString() == selectedUri } }
                                    .toList()
                                val first = ordered.firstOrNull()
                                if (first != null) {
                                    val queue = ordered.map { it.uri }
                                    context.startActivity(PlayerActivity.newFileIntent(context, first.uri, first.title, queue))
                                }
                            }) { Icon(Icons.Outlined.PlayArrow, contentDescription = "Play") }
                            AppIconButton(onClick = { detailsDialogVisible = true }) {
                                Icon(Icons.Outlined.Info, contentDescription = stringResource(MR.strings.action_info))
                            }
                            AppIconButton(onClick = {
                                val shareUris = selectedVideoUris.mapNotNull { encodedUri ->
                                    runCatching { Uri.parse(encodedUri) }.getOrNull()
                                        ?.takeIf { it.scheme == ContentResolver.SCHEME_CONTENT }
                                }
                                if (shareUris.isNotEmpty()) {
                                    val shareIntent = if (shareUris.size == 1) {
                                        Intent(Intent.ACTION_SEND).apply {
                                            type = "video/*"
                                            putExtra(Intent.EXTRA_STREAM, shareUris.single())
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                    } else {
                                        Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                                            type = "video/*"
                                            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(shareUris))
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, shareTitle))
                                }
                            }) { Icon(Icons.Outlined.Share, contentDescription = stringResource(MR.strings.action_share)) }
                            AppIconButton(onClick = {
                                val preference = playerPreferences.blacklistedVideoUris()
                                preference.set(preference.get() + selectedVideoUris)
                                selectedVideoUris = emptySet()
                            }) { Icon(Icons.Outlined.Block, contentDescription = stringResource(MR.strings.action_blacklist)) }
                            if (actions.canDelete) {
                                AppIconButton(onClick = { deleteDialogVisible = true }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete")
                                }
                            }
                            Box {
                                AppIconButton(onClick = { selectionActionsExpanded = true }) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = "More selection actions")
                                }
                                DropdownMenu(
                                    offset = androidx.compose.ui.unit.DpOffset.Zero,
                                    expanded = selectionActionsExpanded,
                                    onDismissRequest = { selectionActionsExpanded = false },
                                ) {
                                    if (actions.canCopy) DropdownMenuItem(
                                        text = { Text("Copy") },
                                        leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                                        onClick = { selectionActionsExpanded = false; copyDialogVisible = true },
                                    )
                                    if (actions.canRename) DropdownMenuItem(
                                        text = { Text("Rename") },
                                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                                        onClick = {
                                            selectionActionsExpanded = false
                                            selectedItem?.let { selected ->
                                                renameTargetUri = selected.uri.toString()
                                                renameValue = selected.title
                                                renameDialogVisible = true
                                            }
                                        },
                                    )
                                    if (actions.canMove) DropdownMenuItem(
                                        text = { Text("Move") },
                                        leadingIcon = { Icon(Icons.Outlined.DriveFileMove, contentDescription = null) },
                                        onClick = { selectionActionsExpanded = false; moveDialogVisible = true },
                                    )
                                    if (actions.canEditPlaylist) DropdownMenuItem(
                                        text = { Text("Playlist") },
                                        leadingIcon = { Icon(Icons.Outlined.PlaylistAdd, contentDescription = null) },
                                        onClick = { selectionActionsExpanded = false; playlistDialogVisible = true },
                                    )
                                    if (actions.canEditPlaylist) DropdownMenuItem(
                                        text = { Text("Add to playlist") },
                                        leadingIcon = { Icon(Icons.Outlined.PlaylistAdd, contentDescription = null) },
                                        onClick = { selectionActionsExpanded = false; addToPlaylistDialogVisible = true },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("All") },
                                        leadingIcon = { Icon(Icons.Outlined.CheckCircle, contentDescription = null) },
                                        enabled = !allVisibleSelected && visibleUris.isNotEmpty(),
                                        onClick = {
                                            selectionActionsExpanded = false
                                            selectedVideoUris = selectedVideoUris + LocalMediaBrowserSelection.selectAll(visibleUris)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Invert") },
                                        leadingIcon = { Icon(Icons.Outlined.SwapHoriz, contentDescription = null) },
                                        enabled = visibleUris.isNotEmpty(),
                                        onClick = {
                                            selectionActionsExpanded = false
                                            selectedVideoUris = LocalMediaBrowserSelection.invertSelection(selectedVideoUris, visibleUris)
                                        },
                                    )
                                }
                            }
                        },
                        scrollBehavior = behavior,
                    )
                    }
                } else {
                AppBar(
                    title = LocalMediaBrowserUiPolicy.browserTitle(
                        page = selectedPage,
                        selectedCount = if (selectedVideoUris.isNotEmpty()) selectedVideoUris.size else selectedTreeDocumentIds.size,
                        selectedFolder = selectedFolder,
                        selectedPlaylist = selectedPlaylist,
                        defaultTitle = stringResource(TLMR.strings.local_video_title),
                    ),
                    navigateUp = {
                        when {
                            selectedPage == LocalVideoPage.FILES && selectedTreeDocumentIds.isNotEmpty() -> selectedTreeDocumentIds = emptySet()
                            selectedPage == LocalVideoPage.LIBRARY && selectedFolder != null -> {
                                selectedFolder = null
                                selectedPage = LocalVideoPage.FOLDERS
                            }
                            selectedPage == LocalVideoPage.FILES && treePathIds.size > 1 -> treePathIds = LocalMediaBrowserNavigation.up(treePathIds)
                            selectedPage == LocalVideoPage.FILES -> { selectedPage = LocalVideoPage.FOLDERS; treePathIds = treePathIds.take(1) }
                            selectedPage == LocalVideoPage.LIBRARY && selectedPlaylist != null -> {
                                selectedPlaylist = null
                                selectedPage = LocalVideoPage.PLAYLISTS
                            }
                            else -> navigator.pop()
                        }
                    },
                    scrollBehavior = behavior,
                    actions = {
                        if (selectedTreeDocumentIds.isNotEmpty()) {
                            AppIconButton(onClick = { selectedTreeDocumentIds = emptySet() }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear selection")
                            }
                        }
                        AppIconButton(onClick = { searchVisible = !searchVisible; if (!searchVisible) searchQuery = "" }) {
                            Icon(Icons.Outlined.Search, contentDescription = stringResource(TLMR.strings.local_video_search))
                        }
                        AppIconButton(onClick = { sortDialogVisible = true }) {
                            Icon(Icons.Rounded.Sort, contentDescription = stringResource(TLMR.strings.local_video_sort_view_options))
                        }
                        if (sortDialogVisible) {
                            LocalVideoSortDialog(
                                folderSort = folderSort,
                                videoSort = videoSort,
                                ascending = sortAscending,
                                viewMode = viewMode,
                                gridView = gridView,
                                folderGridColumns = folderGridColumns,
                                videoGridColumns = videoGridColumns,
                                folderFields = folderFields,
                                videoFields = videoFields,
                                onFolderSortChange = { field ->
                                    folderSort = LocalVideoSortSelection(field, sortAscending)
                                    playerPreferences.localVideoFolderSortOrder().set(folderSort.toPreferenceValue())
                                },
                                onVideoSortChange = { field ->
                                    videoSort = LocalVideoSortSelection(field, sortAscending)
                                    playerPreferences.localVideoVideoSortOrder().set(videoSort.toPreferenceValue())
                                },
                                onDirectionChange = { ascending ->
                                    sortAscending = ascending
                                    folderSort = folderSort.copy(ascending = ascending)
                                    videoSort = videoSort.copy(ascending = ascending)
                                    playerPreferences.localVideoFolderSortOrder().set(folderSort.toPreferenceValue())
                                    playerPreferences.localVideoVideoSortOrder().set(videoSort.toPreferenceValue())
                                },
                                onViewModeChange = { mode ->
                                    viewMode = mode
                                    playerPreferences.localVideoViewMode().set(mode)
                                    selectedFolder = null
                                    selectedPlaylist = null
                                    selectedPage = if (mode == LocalVideoViewMode.ALBUM) LocalVideoPage.FOLDERS else LocalVideoPage.FILES
                                },
                                onLayoutChange = { grid ->
                                    gridView = grid
                                    playerPreferences.localVideoGridView().set(grid)
                                },
                                onFolderGridColumnsChange = {
                                    folderGridColumns = LocalMediaBrowserGridColumns.normalize(it)
                                    playerPreferences.localVideoFolderGridColumns().set(folderGridColumns)
                                },
                                onVideoGridColumnsChange = {
                                    videoGridColumns = LocalMediaBrowserGridColumns.normalize(it)
                                    playerPreferences.localVideoVideoGridColumns().set(videoGridColumns)
                                },
                                onFolderFieldsChange = {
                                    folderFields = it
                                    playerPreferences.localVideoFolderFields().set(it)
                                },
                                onVideoFieldsChange = {
                                    videoFields = it
                                    playerPreferences.localVideoVideoFields().set(it)
                                },
                                onDismiss = { sortDialogVisible = false },
                            )
                        }
                        var moreMenuExpanded by remember { mutableStateOf(false) }
                        Box {
                            AppIconButton(onClick = { moreMenuExpanded = true }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "More actions")
                            }
                            DropdownMenu(
                                    offset = androidx.compose.ui.unit.DpOffset.Zero,
                                    expanded = moreMenuExpanded, onDismissRequest = { moreMenuExpanded = false }) {
                                DropdownMenuItem(
                                    text = { Text("Browser settings") },
                                    leadingIcon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                                    onClick = { moreMenuExpanded = false; navigator.push(PlayerSettingsLocalMediaScreen) },
                                )
                                DropdownMenuItem(
                                    text = { Text(if (gridView) "Use list view" else "Use grid view") },
                                    leadingIcon = {
                                        Icon(
                                            if (gridView) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                                            contentDescription = null,
                                        )
                                    },
                                    onClick = {
                                        gridView = !gridView
                                        playerPreferences.localVideoGridView().set(gridView)
                                    },
                                )
                                if (gridView) {
                                    val folderDestination = selectedPage == LocalVideoPage.FOLDERS || selectedPage == LocalVideoPage.FILES
                                    val columns = if (folderDestination) folderGridColumns else videoGridColumns
                                    DropdownMenuItem(
                                        text = { Text("Grid columns: $columns") },
                                        leadingIcon = { Icon(Icons.Outlined.GridView, contentDescription = null) },
                                        onClick = {
                                            if (folderDestination) {
                                                folderGridColumns = LocalMediaBrowserGridColumns.next(folderGridColumns)
                                                playerPreferences.localVideoFolderGridColumns().set(folderGridColumns)
                                            } else {
                                                videoGridColumns = LocalMediaBrowserGridColumns.next(videoGridColumns)
                                                playerPreferences.localVideoVideoGridColumns().set(videoGridColumns)
                                            }
                                        },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Open media file") },
                                    leadingIcon = { Icon(Icons.Outlined.VideoFile, contentDescription = null) },
                                    onClick = { moreMenuExpanded = false; filePicker.launch(arrayOf("video/*", "audio/*", "application/octet-stream")) },
                                )
                                DropdownMenuItem(
                                    text = { Text("Open link") },
                                    leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                                    onClick = { moreMenuExpanded = false; playLinkInput = ""; playLinkDialogVisible = true },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(TLMR.strings.network_stream)) },
                                    leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                                    onClick = {
                                        moreMenuExpanded = false
                                        navigator.push(NetworkStreamScreen)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Choose managed folder") },
                                    leadingIcon = { Icon(Icons.Outlined.FolderSpecial, contentDescription = null) },
                                    onClick = { moreMenuExpanded = false; manageFolderPicker.launch(manageTreeUri.takeIf { it.isNotBlank() }?.toUri()) },
                                )
                                DropdownMenuItem(
                                    text = { Text("File operations") },
                                    leadingIcon = { Icon(Icons.Outlined.History, contentDescription = null) },
                                    onClick = { moreMenuExpanded = false; operationsRefresh++; operationsDialogVisible = true },
                                )
                                DropdownMenuItem(
                                    text = { Text("Save playlist") },
                                    leadingIcon = { Icon(Icons.Outlined.PlaylistAdd, contentDescription = null) },
                                    onClick = { moreMenuExpanded = false; playlistDialogVisible = true },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(MR.strings.action_manage_blacklist)) },
                                    leadingIcon = { Icon(Icons.Outlined.Block, contentDescription = null) },
                                    onClick = { moreMenuExpanded = false; blacklistDialogVisible = true },
                                )
                                DropdownMenuItem(
                                    text = { Text("Hidden folders") },
                                    leadingIcon = { Icon(Icons.Outlined.FolderSpecial, contentDescription = null) },
                                    onClick = { moreMenuExpanded = false; folderBlacklistDialogVisible = true },
                                )
                                if (selectedVideoUris.size == 1) {
                                    DropdownMenuItem(
                                        text = { Text("File details") },
                                        leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                                        onClick = { moreMenuExpanded = false; detailsDialogVisible = true },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Rename") },
                                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                                        onClick = {
                                            moreMenuExpanded = false
                                            val selected = videos.orEmpty().firstOrNull { it.uri.toString() in selectedVideoUris }
                                            if (selected != null && selected.uri.authority == MediaStore.AUTHORITY) {
                                                renameTargetUri = selected.uri.toString()
                                                renameValue = selected.title
                                                renameDialogVisible = true
                                            } else context.toast("Select one MediaStore video to rename")
                                        },
                                    )
                                }
                                if (selectedVideoUris.isNotEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("Copy selected") },
                                        leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                                        onClick = { moreMenuExpanded = false; copyDialogVisible = true },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Move selected") },
                                        leadingIcon = { Icon(Icons.Outlined.DriveFileMove, contentDescription = null) },
                                        onClick = { moreMenuExpanded = false; moveDialogVisible = true },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Delete selected") },
                                        leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                                        onClick = { moreMenuExpanded = false; deleteDialogVisible = true },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Clear selection") },
                                        leadingIcon = { Icon(Icons.Outlined.Close, contentDescription = null) },
                                        onClick = { moreMenuExpanded = false; selectedVideoUris = emptySet() },
                                    )
                                }
                                val visibleVideoUris = LocalMediaBrowserUiPolicy.visibleVideoUris(
                                    videos = videos.orEmpty(),
                                    selectedFolder = selectedFolder,
                                    searchQuery = searchQuery,
                                )
                                DropdownMenuItem(
                                    text = { Text("Select all visible") },
                                    leadingIcon = { Icon(Icons.Outlined.CheckCircle, contentDescription = null) },
                                    enabled = visibleVideoUris.isNotEmpty() && !LocalMediaBrowserSelection.isAllSelected(selectedVideoUris, visibleVideoUris),
                                    onClick = {
                                        moreMenuExpanded = false
                                        selectedVideoUris = selectedVideoUris + LocalMediaBrowserSelection.selectAll(visibleVideoUris)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Invert visible selection") },
                                    leadingIcon = { Icon(Icons.Outlined.SwapHoriz, contentDescription = null) },
                                    enabled = visibleVideoUris.isNotEmpty(),
                                    onClick = {
                                        moreMenuExpanded = false
                                        selectedVideoUris = LocalMediaBrowserSelection.invertSelection(selectedVideoUris, visibleVideoUris)
                                    },
                                )
                                if (selectedVideoUris.isNotEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("Deselect all") },
                                        leadingIcon = { Icon(Icons.Outlined.Close, contentDescription = null) },
                                        onClick = { moreMenuExpanded = false; selectedVideoUris = emptySet() },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Refresh library") },
                                    leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                                    onClick = {
                                        moreMenuExpanded = false
                                        lastScanAt = System.currentTimeMillis()
                                        refreshKey++
                                    },
                                )
                            }
                        }
                    },
                )
                }
            },
        ) { contentPadding ->
            Column(modifier = Modifier.fillMaxSize().padding(contentPadding)) {
            if (manageTreeUri.isNotBlank() && selectedPage == LocalVideoPage.FOLDERS) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = MaterialTheme.padding.medium, vertical = MaterialTheme.padding.small)
                        .appearanceSurface(shape = DS.radiusMedium, containerColor = DS.Surface.raised())
                        .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Folder access enabled",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { manageFolderPicker.launch(manageTreeUri.toUri()) }) {
                        Text("Change folder")
                    }
                }
            }
            AnimatedVisibility(visible = searchVisible && (hasPermission || selectedPage == LocalVideoPage.FILES)) {
                SearchField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    modifier = Modifier.padding(horizontal = MaterialTheme.padding.medium, vertical = MaterialTheme.padding.small),
                    placeholder = stringResource(TLMR.strings.local_video_search),
                )
            }
            when {
                !hasPermission && selectedPage != LocalVideoPage.FILES -> {
                    LocalMediaBrowserEmptyState(
                        icon = Icons.Outlined.VideoLibrary,
                        title = stringResource(TLMR.strings.local_video_permission_required),
                        description = "Allow access to your device videos to browse folders, recents, playlists, and files.",
                        actionLabel = stringResource(TLMR.strings.local_video_grant_permission),
                        onAction = { requestPermissions(false) },
                    )
                }

                videos == null -> {
                    LoadingScreen()
                }

                videos!!.isEmpty() && selectedFolder != RECENT_FOLDER_FILTER && selectedPage != LocalVideoPage.FILES -> {
                    LocalMediaBrowserEmptyState(
                        icon = Icons.Outlined.VideoLibrary,
                        title = stringResource(TLMR.strings.local_video_empty),
                        description = "Open a video file or choose a folder to see videos here.",
                        actionLabel = stringResource(TLMR.strings.local_video_pick_file),
                        onAction = { filePicker.launch(arrayOf("video/*", "audio/*", "application/octet-stream")) },
                    )
                }

                else -> {
                    val libraryVideos = videos.orEmpty()
                    val videoByUri = remember(videos, refreshKey) {
                        libraryVideos.associateBy { it.uri }
                    }
                    val videosByFolder = remember(videos, refreshKey) {
                        libraryVideos.mapNotNull { video ->
                            video.folderName?.takeIf(String::isNotBlank)?.let { folder -> folder to video }
                        }.groupBy({ it.first }, { it.second })
                    }
                    val recentlyPlayedUris = remember(recentVideos) {
                        recentVideos.mapTo(mutableSetOf()) { it.uri.toString() }
                    }
                    val selectedPlaylistItems = savedPlaylists.firstOrNull { it.name == selectedPlaylist }?.items
                    val sourceVideos = when {
                        selectedPage == LocalVideoPage.RECENT || selectedFolder == RECENT_FOLDER_FILTER ->
                            recentVideos.mapNotNull { recent -> videoByUri[recent.uri] }
                        selectedPlaylistItems != null ->
                            selectedPlaylistItems.mapNotNull { saved -> videoByUri[saved.uri] }
                        else -> libraryVideos
                    }
                    val preparedVideoSearch = remember(searchQuery) { LocalVideoLibraryQuery.prepare(searchQuery) }
                    val preparedFileSearch = remember(searchQuery) { LocalMediaBrowserQuery.prepare(searchQuery) }
                    val filteredVideos = sourceVideos
                        .filter { selectedPlaylist != null || selectedFolder == null || selectedFolder == RECENT_FOLDER_FILTER || it.folderName == selectedFolder }
                        .filter { preparedVideoSearch.matches(it.title, it.folderName) }
                    val visibleVideos = (if (selectedPlaylist != null) {
                        // Playlist order is user-authored and must never be re-sorted.
                        filteredVideos
                    } else {
                        LocalVideoLibrarySort.sort(
                            filteredVideos,
                            LocalMediaBrowserSortPolicy.effectiveOrder(
                                requestedOrder = videoSort.toLibraryOrderKey(),
                                isRecentDestination = selectedPage == LocalVideoPage.RECENT || selectedFolder == RECENT_FOLDER_FILTER,
                            ),
                            LocalVideoItem::title,
                            LocalVideoItem::durationMs,
                            LocalVideoItem::sizeBytes,
                            LocalVideoItem::dateAddedSeconds,
                            LocalVideoItem::folderName,
                        )
                    }).filterNot { it.uri.toString() in blacklistedVideoUris }
                    LaunchedEffect(
                        selectedPage,
                        selectedFolder,
                        selectedPlaylist,
                        visibleVideos,
                        gridView,
                        autoScrollLastPlayed,
                        resumePositions,
                    ) {
                        if (
                            autoScrollLastPlayed &&
                            selectedPage == LocalVideoPage.LIBRARY &&
                            selectedPlaylist == null &&
                            selectedFolder != RECENT_FOLDER_FILTER
                        ) {
                            val lastPlayedUri = LocalVideoResumePolicy.lastUpdatedUri(
                                resumePositions,
                            )
                            val targetIndex = visibleVideos.indexOfFirst { it.uri == lastPlayedUri }
                            if (targetIndex >= 0) {
                                if (gridView) libraryGridState.animateScrollToItem(targetIndex)
                                else libraryListState.animateScrollToItem(targetIndex)
                            }
                        }
                    }
                    if (selectedPage == LocalVideoPage.FILES) {
                        val treeUri = manageTreeUri.takeIf { it.isNotBlank() }?.toUri()
                        val currentDocumentId = treePathIds.lastOrNull()
                        val treeBreadcrumbs by produceState<List<Pair<String, String>>>(emptyList(), treeUri, treePathIds) {
                            value = if (treeUri == null) emptyList() else withContext(Dispatchers.IO) {
                                treePathIds.mapIndexed { index, documentId ->
                                    documentId to (queryLocalTreeDocumentName(context.contentResolver, treeUri, documentId) ?: if (index == 0) "Storage" else "Folder")
                                }
                            }
                        }
                        val treeEntries by produceState<List<LocalTreeEntry>?>(null, treeUri, currentDocumentId, refreshKey) {
                            value = if (treeUri == null || currentDocumentId == null) emptyList() else withContext(Dispatchers.IO) {
                                try {
                                    queryLocalTreeEntries(context.contentResolver, treeUri, currentDocumentId, playerPreferences.localVideoHideDotFolders().get())
                                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                    throw cancelled
                                } catch (error: Exception) {
                                    logcat(LogPriority.ERROR) { "Failed to browse selected folder: ${error.message}" }
                                    emptyList()
                                }
                            }
                        }
                        val selectedTreeEntries = remember(treeEntries, selectedTreeDocumentIds) {
                            treeEntries.orEmpty().filter { it.documentId in selectedTreeDocumentIds }
                        }
                        val destinationFolders = selectedTreeEntries.filter { it.isDirectory }
                        val operationSources = selectedTreeEntries.filterNot { it.documentId == destinationFolders.singleOrNull()?.documentId }
                        val visibleTreeEntries = remember(treeEntries, treeTypeFilter, preparedFileSearch, folderSort, videoSort) {
                            treeEntries.orEmpty()
                                .filter { entry ->
                                    LocalMediaBrowserFilter.matches(treeTypeFilter, entry.mimeType, entry.isDirectory, entry.name) &&
                                        preparedFileSearch.matches(entry.name, entry.mimeType, entry.isDirectory)
                                }
                                .sortedWith { left, right ->
                                    val directoryOrder = (!left.isDirectory).compareTo(!right.isDirectory)
                                    if (directoryOrder != 0) {
                                        directoryOrder
                                    } else {
                                        val selection = if (left.isDirectory) folderSort else videoSort
                                        val comparison = when (selection.field) {
                                            LocalVideoSortField.TITLE -> left.name.compareTo(right.name, ignoreCase = true)
                                            LocalVideoSortField.DATE -> left.modifiedSeconds.compareTo(right.modifiedSeconds)
                                            LocalVideoSortField.SIZE -> left.sizeBytes.compareTo(right.sizeBytes)
                                        }
                                        if (selection.ascending) comparison else -comparison
                                    }
                                }
                        }
                        val currentTreeParent = currentDocumentId?.let { DocumentsContract.buildDocumentUriUsingTree(treeUri!!, it) }
                        Column(Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = MaterialTheme.padding.medium, end = MaterialTheme.padding.small, top = MaterialTheme.padding.small),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
                            ) {
                                LocalMediaBrowserBreadcrumbs(
                                    breadcrumbs = treeBreadcrumbs,
                                    enabled = !treeOperationInProgress,
                                    onNavigate = { index ->
                                        treePathIds = LocalMediaBrowserNavigation.toBreadcrumb(treePathIds, index)
                                        selectedTreeDocumentIds = emptySet()
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                AppIconButton(enabled = !treeOperationInProgress, onClick = { manageFolderPicker.launch(treeUri) }) { Icon(Icons.Outlined.FolderSpecial, contentDescription = "Change storage folder") }
                                AppIconButton(enabled = !treeOperationInProgress, onClick = { refreshKey++; selectedTreeDocumentIds = emptySet() }) { Icon(Icons.Rounded.Refresh, contentDescription = "Refresh files") }
                                AppIconButton(enabled = !treeOperationInProgress, onClick = { treeNameInput = ""; treeCreateFolderDialogVisible = true }) { Icon(Icons.Outlined.CreateNewFolder, contentDescription = "Create folder") }
                                if (selectedTreeDocumentIds.isNotEmpty()) {
                                    AppIconButton(enabled = !treeOperationInProgress, onClick = { treeActionMenuExpanded = true }) { Icon(Icons.Rounded.MoreVert, contentDescription = "File actions") }
                                    DropdownMenu(
                                    offset = androidx.compose.ui.unit.DpOffset.Zero,
                                    expanded = treeActionMenuExpanded, onDismissRequest = { treeActionMenuExpanded = false }) {
                                    DropdownMenuItem(
                                        text = { Text("Share files") },
                                        leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                                        enabled = selectedTreeEntries.any { !it.isDirectory } && !treeOperationInProgress,
                                        onClick = {
                                            treeActionMenuExpanded = false
                                            val shareUris = selectedTreeEntries.filterNot { it.isDirectory }.map { it.uri }
                                            runCatching {
                                                context.startActivity(
                                                    LocalMediaBrowserSharing.createChooserIntent(context.contentResolver, shareUris),
                                                )
                                            }.onFailure { error ->
                                                context.toast("Could not share selected files: ${error.message ?: "no compatible app"}")
                                            }
                                        },
                                    )
                                        DropdownMenuItem(text = { Text("Rename") }, leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) }, enabled = selectedTreeEntries.size == 1, onClick = { treeActionMenuExpanded = false; treeNameInput = selectedTreeEntries.firstOrNull()?.name.orEmpty(); treeRenameDialogVisible = true })
                                        val validDestination = destinationFolders.size == 1 &&
                                            operationSources.isNotEmpty() &&
                                            operationSources.none { it.documentId == destinationFolders.single().documentId } &&
                                            operationSources.none { it.documentId.startsWith(destinationFolders.single().documentId + "/") }
                                        DropdownMenuItem(
                                            text = { Text("Copy items into selected folder") },
                                            leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                                            enabled = validDestination,
                                            onClick = {
                                                treeActionMenuExpanded = false
                                                treeClipboardUris = operationSources.map { it.uri.toString() }
                                                treeClipboardOperation = "copy"
                                                treeClipboardSourceParent = currentTreeParent?.toString()
                                                selectedTreeDocumentIds = emptySet()
                                                context.toast("Choose a destination folder, then tap Paste")
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Move items into selected folder") },
                                            leadingIcon = { Icon(Icons.Outlined.DriveFileMove, contentDescription = null) },
                                            enabled = validDestination,
                                            onClick = {
                                                treeActionMenuExpanded = false
                                                treeClipboardUris = operationSources.map { it.uri.toString() }
                                                treeClipboardOperation = "move"
                                                treeClipboardSourceParent = currentTreeParent?.toString()
                                                selectedTreeDocumentIds = emptySet()
                                                context.toast("Choose a destination folder, then tap Paste")
                                            },
                                        )
                                        DropdownMenuItem(text = { Text("Details") }, leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null) }, onClick = { treeActionMenuExpanded = false; treeDetailsDialogVisible = true })
                                        DropdownMenuItem(text = { Text("Delete") }, leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) }, onClick = {
                                            treeActionMenuExpanded = false
                                            treeDeleteDialogVisible = true
                                        })
                                        DropdownMenuItem(text = { Text("Select all") }, leadingIcon = { Icon(Icons.Outlined.CheckCircle, contentDescription = null) }, onClick = { treeActionMenuExpanded = false; selectedTreeDocumentIds = LocalMediaBrowserSelection.selectAll(treeEntries.orEmpty().map { it.documentId }) })
                                        DropdownMenuItem(text = { Text("Clear selection") }, leadingIcon = { Icon(Icons.Outlined.Close, contentDescription = null) }, onClick = { treeActionMenuExpanded = false; selectedTreeDocumentIds = emptySet() })
                                    }
                                }
                            }
                            LocalMediaBrowserTypeFilterChips(
                                selectedFilter = treeTypeFilter,
                                enabled = !treeOperationInProgress,
                                onSelect = { filter ->
                                    treeTypeFilter = filter
                                    selectedTreeDocumentIds = emptySet()
                                },
                            )
                            if (treeClipboardUris.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = MaterialTheme.padding.medium, vertical = MaterialTheme.padding.extraSmall)
                                        .appearanceSurface(shape = DS.radiusMedium, containerColor = DS.Surface.raised())
                                        .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "${treeClipboardUris.size} item${if (treeClipboardUris.size == 1) "" else "s"} ready to ${treeClipboardOperation ?: "paste"}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(enabled = !treeOperationInProgress, onClick = { treePendingOperation = "paste" }) {
                                        Text("Paste ${treeClipboardUris.size}")
                                    }
                                    AppIconButton(enabled = !treeOperationInProgress, onClick = { treeClipboardUris = emptyList(); treeClipboardOperation = null; treeClipboardSourceParent = null; context.toast("Clipboard cleared") }) { Icon(Icons.Outlined.Close, contentDescription = "Clear clipboard") }
                                }
                            }
                            if (treeOperationInProgress) LinearProgressIndicator(Modifier.fillMaxWidth())
                            if (treePendingOperation == "paste" && !treeOperationInProgress) AlertDialog(
                                onDismissRequest = { treePendingOperation = null },
                                title = { Text(if (treeClipboardOperation == "move") "Move items here?" else "Copy items here?") },
                                text = { Text("${treeClipboardUris.size} item(s) will be ${if (treeClipboardOperation == "move") "moved" else "copied"} into this folder.") },
                                confirmButton = { TextButton(onClick = {
                                    treePendingOperation = null
                                    val destinationParent = currentTreeParent
                                    val sourceParent = treeClipboardSourceParent?.toUri()
                                    val clipboardUris = treeClipboardUris.toList()
                                    val sourceUris = clipboardUris.mapNotNull { runCatching { it.toUri() }.getOrNull() }
                                    val operation = treeClipboardOperation
                                    if (
                                        destinationParent == null ||
                                        sourceUris.isEmpty() ||
                                        sourceUris.size != clipboardUris.size ||
                                        operation !in setOf("copy", "move") ||
                                        (operation == "move" && sourceParent == null)
                                    ) {
                                        context.toast("Clipboard contains an invalid source or destination. Clear it and select the items again.")
                                    } else {
                                        treeOperationInProgress = true
                                        coroutineScope.launch {
                                            try {
                                                val result = withContext(Dispatchers.IO) {
                                                    LocalMediaBrowserDocumentOperations.execute(
                                                        resolver = context.contentResolver,
                                                        sources = sourceUris,
                                                        sourceParent = sourceParent,
                                                        destinationParent = destinationParent,
                                                        destinationDocumentUri = destinationParent,
                                                        operation = operation.orEmpty(),
                                                        destinationDocumentId = currentDocumentId,
                                                    )
                                                }
                                                if (operation == "move") {
                                                    treeClipboardUris = result.failedSources.map(Uri::toString)
                                                    if (treeClipboardUris.isEmpty()) {
                                                        treeClipboardOperation = null
                                                        treeClipboardSourceParent = null
                                                    }
                                                }
                                                selectedTreeDocumentIds = emptySet()
                                                refreshKey++
                                                context.toast("${if (operation == "move") "Moved" else "Copied"} ${result.succeeded} of ${sourceUris.size} items" + if (result.failed > 0) " (${result.failed} failed; clipboard kept)" else "")
                                            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                                throw cancelled
                                            } catch (error: Exception) {
                                                context.toast("File operation failed: ${error.message ?: "unknown error"}")
                                            } finally {
                                                treeOperationInProgress = false
                                            }
                                        }
                                    }
                                }) { Text(if (treeClipboardOperation == "move") "Move here" else "Copy here") } },
                                dismissButton = { TextButton(onClick = { treePendingOperation = null }) { Text("Cancel") } },
                            )
                            if (treePendingOperation != null && treePendingOperation != "paste" && !treeOperationInProgress) AlertDialog(
                                onDismissRequest = { treePendingOperation = null },
                                title = { Text(if (treePendingOperation == "move") "Move selected files?" else "Copy selected files?") },
                                text = { Text("${operationSources.size} item(s), including folders when supported by the storage provider, will be ${if (treePendingOperation == "move") "moved" else "copied"} into ${destinationFolders.firstOrNull()?.name.orEmpty()}.") },
                                confirmButton = { TextButton(onClick = {
                                    val destination = destinationFolders.singleOrNull()
                                    val sources = operationSources.toList()
                                    val operation = treePendingOperation
                                    treePendingOperation = null
                                    if (destination == null || currentTreeParent == null || operation == null) {
                                        context.toast("Choose exactly one destination folder and at least one file")
                                    } else {
                                        treeOperationInProgress = true
                                        coroutineScope.launch {
                                            try {
                                                val result = withContext(Dispatchers.IO) {
                                                    LocalMediaBrowserDocumentOperations.execute(
                                                        resolver = context.contentResolver,
                                                        sources = sources.map { it.uri },
                                                        sourceParent = currentTreeParent,
                                                        destinationParent = destination.uri,
                                                        destinationDocumentUri = destination.uri,
                                                        operation = operation,
                                                        destinationDocumentId = destination.documentId,
                                                    )
                                                }
                                                selectedTreeDocumentIds = emptySet()
                                                refreshKey++
                                                context.toast("${if (operation == "move") "Moved" else "Copied"} ${result.succeeded} of ${sources.size} files" + if (result.failed > 0) " (${result.failed} failed)" else "")
                                            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                                throw cancelled
                                            } catch (error: Exception) {
                                                context.toast("File operation failed: ${error.message ?: "unknown error"}")
                                            } finally {
                                                treeOperationInProgress = false
                                            }
                                        }
                                    }
                                }) { Text(if (treePendingOperation == "move") "Move" else "Copy") } },
                                dismissButton = { TextButton(onClick = { treePendingOperation = null }) { Text("Cancel") } },
                            )
                            if (treeDeleteDialogVisible && !treeOperationInProgress) AlertDialog(
                                onDismissRequest = { treeDeleteDialogVisible = false },
                                title = { Text("Delete ${selectedTreeEntries.size} item(s)?") },
                                text = { Text("This permanently deletes the selected files and folders. This action cannot be undone.") },
                                confirmButton = { TextButton(enabled = selectedTreeEntries.isNotEmpty(), onClick = {
                                    val targets = selectedTreeEntries.toList()
                                    treeDeleteDialogVisible = false
                                    if (!treeOperationInProgress && targets.isNotEmpty()) {
                                        treeOperationInProgress = true
                                        coroutineScope.launch {
                                            try {
                                                val result = withContext(Dispatchers.IO) {
                                                    LocalMediaBrowserDocumentOperations.delete(
                                                        resolver = context.contentResolver,
                                                        sources = targets.map { it.uri },
                                                    )
                                                }
                                                selectedTreeDocumentIds = result.failedSources.mapNotNull { failedUri ->
                                                    runCatching { DocumentsContract.getDocumentId(failedUri) }.getOrNull()
                                                }.toSet()
                                                refreshKey++
                                                context.toast(
                                                    "Deleted ${result.succeeded} of ${targets.size} items" +
                                                        if (result.failed > 0) " (${result.failed} failed; failed items remain selected)" else "",
                                                )
                                            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                                throw cancelled
                                            } catch (error: Exception) {
                                                context.toast("Delete failed: ${error.message ?: "unknown error"}")
                                            } finally {
                                                treeOperationInProgress = false
                                            }
                                        }
                                    }
                                }) { Text("Delete") } },
                                dismissButton = { TextButton(onClick = { treeDeleteDialogVisible = false }) { Text("Cancel") } },
                            )
                            if (treeCreateFolderDialogVisible) AlertDialog(
                                onDismissRequest = { if (!treeOperationInProgress) treeCreateFolderDialogVisible = false }, title = { Text("Create folder") },
                                text = { OutlinedTextField(value = treeNameInput, onValueChange = { treeNameInput = it }, singleLine = true, label = { Text("Folder name") }) },
                                confirmButton = { TextButton(enabled = treeNameInput.isNotBlank() && currentTreeParent != null && !treeOperationInProgress, onClick = {
                                    val parent = currentTreeParent
                                    val name = treeNameInput.trim()
                                    if (parent != null && name.isNotBlank() && !treeOperationInProgress) {
                                        treeOperationInProgress = true
                                        coroutineScope.launch {
                                            try {
                                                val created = withContext(Dispatchers.IO) {
                                                    LocalMediaBrowserDocumentOperations.createFolder(context.contentResolver, parent, name)
                                                }
                                                treeCreateFolderDialogVisible = false
                                                treeNameInput = ""
                                                refreshKey++
                                                context.toast("Folder created")
                                            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                                throw cancelled
                                            } catch (error: Exception) {
                                                context.toast("Could not create folder: ${error.message ?: "unknown error"}")
                                            } finally {
                                                treeOperationInProgress = false
                                            }
                                        }
                                    }
                                }) { Text(if (treeOperationInProgress) "Creating…" else "Create") } },
                                dismissButton = { TextButton(enabled = !treeOperationInProgress, onClick = { treeCreateFolderDialogVisible = false }) { Text("Cancel") } },
                            )
                            if (treeRenameDialogVisible) AlertDialog(
                                onDismissRequest = { if (!treeOperationInProgress) treeRenameDialogVisible = false }, title = { Text("Rename item") },
                                text = { OutlinedTextField(value = treeNameInput, onValueChange = { treeNameInput = it }, singleLine = true, label = { Text("New name") }) },
                                confirmButton = { TextButton(enabled = treeNameInput.isNotBlank() && selectedTreeEntries.size == 1 && !treeOperationInProgress, onClick = {
                                    val target = selectedTreeEntries.singleOrNull()?.uri
                                    val name = treeNameInput.trim()
                                    if (target != null && name.isNotBlank() && !treeOperationInProgress) {
                                        treeOperationInProgress = true
                                        coroutineScope.launch {
                                            try {
                                                withContext(Dispatchers.IO) {
                                                    LocalMediaBrowserDocumentOperations.rename(context.contentResolver, target, name)
                                                }
                                                treeRenameDialogVisible = false
                                                treeNameInput = ""
                                                selectedTreeDocumentIds = emptySet()
                                                refreshKey++
                                                context.toast("Renamed")
                                            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                                throw cancelled
                                            } catch (error: Exception) {
                                                context.toast("Could not rename item: ${error.message ?: "unknown error"}")
                                            } finally {
                                                treeOperationInProgress = false
                                            }
                                        }
                                    }
                                }) { Text(if (treeOperationInProgress) "Renaming…" else "Rename") } },
                                dismissButton = { TextButton(enabled = !treeOperationInProgress, onClick = { treeRenameDialogVisible = false }) { Text("Cancel") } },
                            )
                            if (treeDetailsDialogVisible) AlertDialog(
                                onDismissRequest = { treeDetailsDialogVisible = false },
                                title = { Text("File details") },
                                text = {
                                    LocalMediaBrowserDetails(
                                        items = selectedTreeEntries.map { entry ->
                                            LocalMediaBrowserDetailItem(
                                                name = entry.name,
                                                mimeType = entry.mimeType,
                                                isDirectory = entry.isDirectory,
                                                sizeBytes = entry.sizeBytes,
                                                sizeAvailable = entry.sizeAvailable,
                                                modifiedSeconds = entry.modifiedSeconds,
                                                uri = entry.uri.toString(),
                                            )
                                        },
                                        location = treeBreadcrumbs.joinToString(" / ") { it.second },
                                    )
                                },
                                confirmButton = { TextButton(onClick = { treeDetailsDialogVisible = false }) { Text("Close") } },
                            )
                            when {
                                treeUri == null -> LocalMediaBrowserEmptyState(
                                    icon = Icons.Outlined.FolderOpen,
                                    title = "Choose a folder",
                                    description = "Pick a storage folder to browse files and play local media.",
                                    actionLabel = "Choose folder",
                                    onAction = { manageFolderPicker.launch(null) },
                                )
                                treeEntries == null -> LoadingScreen()
                                treeEntries!!.isEmpty() -> LocalMediaBrowserEmptyState(
                                    icon = Icons.Outlined.FolderOpen,
                                    title = "This folder is empty",
                                    description = "Copy media into this folder, or go back to open another folder.",
                                )
                                visibleTreeEntries.isEmpty() -> LocalMediaBrowserEmptyState(
                                    icon = Icons.Outlined.Search,
                                    title = when {
                                        searchQuery.isNotBlank() && treeTypeFilter != "all" -> "No files match your search and type filter"
                                        searchQuery.isNotBlank() -> "No files match your search"
                                        else -> "No files match this type filter"
                                    },
                                    description = "Change the search text or choose another file type.",
                                    actionLabel = "Clear filters",
                                    onAction = {
                                        searchQuery = ""
                                        treeTypeFilter = "all"
                                        selectedTreeDocumentIds = emptySet()
                                    },
                                )
                                else -> {
                                    val onEntryClick: (LocalTreeEntry) -> Unit = { entry ->
                                        if (!treeOperationInProgress && selectedTreeDocumentIds.isNotEmpty()) {
                                            selectedTreeDocumentIds = LocalMediaBrowserSelection.toggle(selectedTreeDocumentIds, entry.documentId)
                                        } else if (!treeOperationInProgress && entry.isDirectory) {
                                            treePathIds = LocalMediaBrowserNavigation.enter(treePathIds, entry.documentId)
                                            selectedTreeDocumentIds = emptySet()
                                        } else if (!treeOperationInProgress && (entry.mimeType.startsWith("video/") || entry.mimeType.startsWith("audio/"))) {
                                            runCatching { context.startActivity(PlayerActivity.newLocalFileIntent(context, entry.uri).putExtra("video_title", entry.name)) }
                                                .onFailure { context.toast("Could not open this media file") }
                                        } else {
                                            context.toast("This file type cannot be played in Animetail")
                                        }
                                    }
                                    val onEntryLongClick: (LocalTreeEntry) -> Unit = { entry ->
                                        if (!treeOperationInProgress) {
                                            selectedTreeDocumentIds = LocalMediaBrowserSelection.toggle(selectedTreeDocumentIds, entry.documentId)
                                        }
                                    }
                                    if (gridView) {
                                        LazyVerticalGrid(
                                            columns = GridCells.Fixed(folderGridColumns),
                                            modifier = Modifier.fillMaxSize(),
                                            contentPadding = androidx.compose.foundation.layout.PaddingValues(MaterialTheme.padding.medium),
                                            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
                                            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
                                        ) {
                                            items(
                                                items = visibleTreeEntries,
                                                key = { it.documentId },
                                                contentType = { if (it.isDirectory) "directory" else "file" },
                                            ) { entry ->
                                                LocalTreeEntryGridCard(
                                                    entry = entry,
                                                    selected = entry.documentId in selectedTreeDocumentIds,
                                                    onClick = { onEntryClick(entry) },
                                                    onLongClick = { onEntryLongClick(entry) },
                                                )
                                            }
                                        }
                                    } else {
                                        LazyColumn(
                                            modifier = Modifier.fillMaxSize(),
                                            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = MaterialTheme.padding.small),
                                        ) {
                                            items(
                                                items = visibleTreeEntries,
                                                key = { it.documentId },
                                                contentType = { if (it.isDirectory) "directory" else "file" },
                                            ) { entry ->
                                                val isSelected = entry.documentId in selectedTreeDocumentIds
                                                val modifiedLabel = entry.modifiedSeconds.takeIf { it > 0 && playerPreferences.localVideoShowDate().get() }?.let {
                                                    java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT).format(java.util.Date(it * 1000L))
                                                }
                                                val sizeLabel = if (playerPreferences.localVideoShowFileSize().get() && !entry.isDirectory && entry.sizeAvailable) {
                                                    Formatter.formatShortFileSize(context, entry.sizeBytes)
                                                } else null
                                                LocalMediaBrowserFileRow(
                                                    title = entry.name,
                                                    metadata = LocalMediaBrowserFileMetadataPolicy.labels(entry.displayType, sizeLabel, modifiedLabel),
                                                    selected = isSelected,
                                                    onClick = { onEntryClick(entry) },
                                                    onLongClick = { onEntryLongClick(entry) },
                                                    thumbnail = { modifier ->
                                                        if (playerPreferences.localVideoShowThumbnails().get()) {
                                                            LocalTreeEntryThumbnail(entry, modifier)
                                                        } else {
                                                            Icon(
                                                                if (entry.isDirectory) Icons.Outlined.FolderOpen else if (entry.mimeType.startsWith("video/")) Icons.Outlined.VideoFile else Icons.Outlined.InsertDriveFile,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier.align(Alignment.Center).size(25.dp),
                                                            )
                                                        }
                                                    },
                                                    trailingContent = {
                                                        when {
                                                            isSelected -> Icon(Icons.Outlined.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                                                            entry.isDirectory -> Icon(Icons.AutoMirrored.Outlined.ViewList, contentDescription = "Open folder", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                            entry.mimeType.startsWith("video/") || entry.mimeType.startsWith("audio/") ->
                                                                Icon(Icons.Outlined.PlayArrow, contentDescription = "Play media", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                        }
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else if (selectedPage == LocalVideoPage.FOLDERS) {
                        val preparedFolderSearch = LocalMediaBrowserQuery.prepare(searchQuery)
                        val folders = videosByFolder.keys
                            .filterNot { it in blacklistedFolderNames }
                            .filter { folder ->
                                preparedFolderSearch.matches(folder, "inode/directory", true) ||
                                    videosByFolder[folder].orEmpty().any { preparedFolderSearch.matches(it.title, "video/*", false) }
                            }
                            .sortedWith { left, right ->
                            val leftVideos = videosByFolder[left].orEmpty()
                            val rightVideos = videosByFolder[right].orEmpty()
                            val comparison = when (folderSort.field) {
                                LocalVideoSortField.TITLE -> left.compareTo(right, ignoreCase = true)
                                LocalVideoSortField.DATE -> {
                                    val leftDate = leftVideos.maxOfOrNull { it.dateAddedSeconds } ?: 0L
                                    val rightDate = rightVideos.maxOfOrNull { it.dateAddedSeconds } ?: 0L
                                    leftDate.compareTo(rightDate)
                                }
                                LocalVideoSortField.SIZE -> {
                                    leftVideos.sumOf { it.sizeBytes }.compareTo(rightVideos.sumOf { it.sizeBytes })
                                }
                            }
                            if (folderSort.ascending) comparison else -comparison
                        }
                        if (folders.isEmpty()) {
                            LocalMediaBrowserEmptyState(
                                icon = if (searchQuery.isNotBlank()) Icons.Outlined.Search else Icons.Outlined.FolderOpen,
                                title = if (searchQuery.isNotBlank()) "No folders match your search" else "No folders to show",
                                description = if (searchQuery.isNotBlank()) {
                                    "Try another folder or video name."
                                } else {
                                    "Unhide folders from Hidden folders in the menu to see them here."
                                },
                                actionLabel = if (searchQuery.isNotBlank()) "Clear search" else null,
                                onAction = if (searchQuery.isNotBlank()) {
                                    { searchQuery = ""; searchVisible = false }
                                } else null,
                            )
                        } else if (gridView) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(folderGridColumns),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(MaterialTheme.padding.medium),
                                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
                                verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
                            ) {
                                items(folders, key = { it }) { folder ->
                                    val folderVideos = videosByFolder[folder].orEmpty()
                                    val summary = LocalMediaBrowserFolderSummaryPolicy.summarize(folderVideos)
                                    val selectedFolderFields = folderFields
                                    val folderPath = folderVideos.firstOrNull()?.filePath?.let { java.io.File(it).parent }.orEmpty()
                                    val folderDate = folderVideos.maxOfOrNull { it.dateAddedSeconds }?.takeIf { it > 0L }?.let {
                                        DateUtils.getRelativeTimeSpanString(it * 1000L, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
                                    }
                                    val folderMetadata = buildList {
                                        if (playerPreferences.localVideoShowFolderPath().get() && folderPath.isNotBlank()) add(folderPath)
                                        if ("total_videos" in selectedFolderFields) add("${summary.videoCount} videos")
                                        if (playerPreferences.localVideoShowDuration().get() && summary.totalDurationMs > 0L) add(DateUtils.formatElapsedTime(summary.totalDurationMs / 1000L))
                                        if (playerPreferences.localVideoShowFileSize().get() && summary.totalSizeBytes > 0L) add(Formatter.formatShortFileSize(context, summary.totalSizeBytes))
                                        if (playerPreferences.localVideoShowDate().get() && folderDate != null) add(folderDate)
                                    }.joinToString("  •  ")
                                    LocalMediaBrowserFolderItem(
                                        title = folder.takeIf { "full_name" in selectedFolderFields } ?: "",
                                        subtitle = folderMetadata,
                                        thumbnailBadge = LocalMediaBrowserFolderBadgePolicy.durationLabel(summary.totalDurationMs).takeIf { playerPreferences.localVideoShowDuration().get() },
                                        grid = true,
                                        showThumbnail = playerPreferences.localVideoShowThumbnails().get() && folderVideos.isNotEmpty(),
                                        onClick = { selectedFolder = folder; selectedPage = LocalVideoPage.LIBRARY },
                                        onLongClick = { folderToHide = folder },
                                        thumbnail = { modifier -> VideoThumbnail(folderVideos.first(), modifier) },
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = MaterialTheme.padding.small),
                            ) {
                                items(folders, key = { it }) { folder ->
                                    val folderVideos = videosByFolder[folder].orEmpty()
                                    val summary = LocalMediaBrowserFolderSummaryPolicy.summarize(folderVideos)
                                    val selectedFolderFields = folderFields
                                    val folderPath = folderVideos.firstOrNull()?.filePath?.let { java.io.File(it).parent }.orEmpty()
                                    val folderDate = folderVideos.maxOfOrNull { it.dateAddedSeconds }?.takeIf { it > 0L }?.let {
                                        DateUtils.getRelativeTimeSpanString(it * 1000L, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
                                    }
                                    val folderMetadata = buildList {
                                        if (playerPreferences.localVideoShowFolderPath().get() && folderPath.isNotBlank()) add(folderPath)
                                        if ("total_videos" in selectedFolderFields) add("${summary.videoCount} videos")
                                        if (playerPreferences.localVideoShowDuration().get() && summary.totalDurationMs > 0L) add(DateUtils.formatElapsedTime(summary.totalDurationMs / 1000L))
                                        if (playerPreferences.localVideoShowFileSize().get() && summary.totalSizeBytes > 0L) add(Formatter.formatShortFileSize(context, summary.totalSizeBytes))
                                        if (playerPreferences.localVideoShowDate().get() && folderDate != null) add(folderDate)
                                    }.joinToString("  •  ")
                                    LocalMediaBrowserFolderItem(
                                        title = folder.takeIf { "full_name" in selectedFolderFields } ?: "",
                                        subtitle = folderMetadata,
                                        thumbnailBadge = LocalMediaBrowserFolderBadgePolicy.durationLabel(summary.totalDurationMs).takeIf { playerPreferences.localVideoShowDuration().get() },
                                        grid = false,
                                        showThumbnail = playerPreferences.localVideoShowThumbnails().get() && folderVideos.isNotEmpty(),
                                        onClick = { selectedFolder = folder; selectedPage = LocalVideoPage.LIBRARY },
                                        onLongClick = { folderToHide = folder },
                                        thumbnail = { modifier -> VideoThumbnail(folderVideos.first(), modifier) },
                                    )
                                }
                            }
                        }
                    } else if (selectedPage == LocalVideoPage.PLAYLISTS) {
                        val preparedPlaylistSearch = LocalMediaBrowserQuery.prepare(searchQuery)
                        val visiblePlaylists = savedPlaylists.filter { playlist ->
                            preparedPlaylistSearch.matches(playlist.name, "", false) ||
                                playlist.items.any { preparedPlaylistSearch.matches(it.title, "video/*", false) }
                        }
                        if (savedPlaylists.isEmpty()) {
                            LocalMediaBrowserEmptyState(
                                icon = Icons.Outlined.PlaylistAdd,
                                title = "No playlists yet",
                                description = "Save a playlist from the menu or create one to group your videos.",
                                actionLabel = "Create playlist",
                                onAction = { playlistName = ""; playlistDialogVisible = true },
                            )
                        } else if (visiblePlaylists.isEmpty()) {
                            LocalMediaBrowserEmptyState(
                                icon = Icons.Outlined.Search,
                                title = "No playlists match your search",
                                description = "Try another playlist or video name.",
                                actionLabel = "Clear search",
                                onAction = { searchQuery = ""; searchVisible = false },
                            )
                        } else LazyColumn(modifier = Modifier.fillMaxSize()) {
                            item(key = "playlist-section-header") {
                                LocalMediaBrowserSectionHeader(
                                    title = "Your playlists",
                                    supportingText = "${visiblePlaylists.size} total",
                                )
                            }
                            items(visiblePlaylists, key = { it.name }) { playlist ->
                                val available = LocalVideoPlaylistPolicy.availableInStoredOrder(
                                    playlist.items,
                                    videos.orEmpty(),
                                ) { it.uri.toString() }
                                LocalMediaBrowserPlaylistRow(
                                    name = playlist.name,
                                    itemCount = playlist.items.size,
                                    availableItemCount = available.size,
                                    canPlay = available.isNotEmpty(),
                                    onOpen = {
                                        selectedPlaylist = playlist.name
                                        selectedPage = LocalVideoPage.LIBRARY
                                    },
                                    onPlay = {
                                        val first = available.firstOrNull()
                                        if (first != null) {
                                            val queue = LocalVideoPlaybackQueue.build(
                                                first.uri.toString(),
                                                available.map { it.uri.toString() },
                                                playerPreferences.localVideoPlayVisibleQueue().get(),
                                            ).map(Uri::parse)
                                            context.startActivity(PlayerActivity.newFileIntent(context, first.uri, first.title, queue))
                                        }
                                    },
                                    onMore = {
                                        selectedPlaylist = playlist.name
                                        playlistMenuExpanded = true
                                    },
                                    menuExpanded = playlistMenuExpanded && selectedPlaylist == playlist.name,
                                    onDismissMenu = { playlistMenuExpanded = false },
                                    menuContent = {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(TLMR.strings.local_video_edit_playlist)) },
                                            onClick = {
                                                selectedPlaylist = playlist.name
                                                editingPlaylistUris = playlist.items.mapNotNull { saved ->
                                                    videos.orEmpty().firstOrNull { it.uri == saved.uri }?.uri?.toString()
                                                }.toSet()
                                                removeUnavailablePlaylistItems = false
                                                playlistMenuExpanded = false
                                                playlistEditDialogVisible = true
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(TLMR.strings.local_video_rename_playlist)) },
                                            onClick = {
                                                selectedPlaylist = playlist.name
                                                playlistName = playlist.name
                                                playlistMenuExpanded = false
                                                playlistRenameDialogVisible = true
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(TLMR.strings.local_video_delete_playlist)) },
                                            onClick = {
                                                selectedPlaylist = playlist.name
                                                playlistMenuExpanded = false
                                                playlistDeleteDialogVisible = true
                                            },
                                        )
                                    },
                                )
                            }
                            item {
                                TextButton(onClick = { playlistName = ""; playlistDialogVisible = true }, modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Outlined.PlaylistAdd, contentDescription = null)
                                    Text("Create playlist")
                                }
                            }
                        }
                    } else if (visibleVideos.isEmpty()) {
                        LocalMediaBrowserEmptyState(
                            icon = Icons.Outlined.VideoLibrary,
                            title = if (searchQuery.isBlank()) {
                                stringResource(TLMR.strings.local_video_empty)
                            } else {
                                stringResource(TLMR.strings.local_video_no_matches)
                            },
                            description = if (searchQuery.isBlank()) {
                                "Videos on this device will appear here when they are available."
                            } else {
                                "Try another title or clear your search to see the full library."
                            },
                            actionLabel = if (searchQuery.isNotBlank()) "Clear search" else null,
                            onAction = if (searchQuery.isNotBlank()) {
                                { searchQuery = ""; searchVisible = false }
                            } else null,
                        )
                    } else if (gridView) {
                        LazyVerticalGrid(
                            state = libraryGridState,
                            columns = GridCells.Fixed(videoGridColumns),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(MaterialTheme.padding.medium),
                            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
                            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
                        ) {
                            items(visibleVideos, key = { it.uri.toString() }) { video ->
                                LocalVideoGridCard(
                                    columns = videoGridColumns,
                                    video = video,
                                    queueUris = LocalVideoPlaybackQueue.build(
                                        video.uri.toString(),
                                        visibleVideos.map { it.uri.toString() },
                                        playerPreferences.localVideoPlayVisibleQueue().get(),
                                    ).map(Uri::parse),
                                    hasSelection = selectedVideoUris.isNotEmpty(),
                                    selected = video.uri.toString() in selectedVideoUris,
                                    recentlyPlayed = LocalMediaBrowserRecentPlaybackPolicy.isRecentlyPlayed(video.uri.toString(), recentlyPlayedUris),
                                    onSelect = {
                                        val key = video.uri.toString()
                                        selectedVideoUris = if (key in selectedVideoUris) selectedVideoUris - key else selectedVideoUris + key
                                    },
                                )
                            }
                        }
                    } else {
                        LazyColumn(state = libraryListState, modifier = Modifier.fillMaxSize()) {
                            items(visibleVideos, key = { it.uri.toString() }) { video ->
                                LocalVideoRow(
                                    video = video,
                                    queueUris = LocalVideoPlaybackQueue.build(
                                        video.uri.toString(),
                                        visibleVideos.map { it.uri.toString() },
                                        playerPreferences.localVideoPlayVisibleQueue().get(),
                                    ).map(Uri::parse),
                                    hasSelection = selectedVideoUris.isNotEmpty(),
                                    selected = video.uri.toString() in selectedVideoUris,
                                    recentlyPlayed = LocalMediaBrowserRecentPlaybackPolicy.isRecentlyPlayed(video.uri.toString(), recentlyPlayedUris),
                                    onSelect = {
                                        val key = video.uri.toString()
                                        selectedVideoUris = if (key in selectedVideoUris) selectedVideoUris - key else selectedVideoUris + key
                                    },
                                )
                            }
                        }
                    }
                }
            }
            }
        }
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    private fun LocalVideoRow(video: LocalVideoItem, queueUris: List<Uri>, hasSelection: Boolean, selected: Boolean, recentlyPlayed: Boolean, onSelect: () -> Unit) {
        val context = LocalContext.current
        val preferences = remember { Injekt.get<PlayerPreferences>() }
        val showThumbnails = preferences.localVideoShowThumbnails().get()
        val selectedVideoFields = preferences.localVideoVideoFields().get()
        val showDuration = preferences.localVideoShowDuration().get()
        val showFileSize = preferences.localVideoShowFileSize().get()
        val showResolution = preferences.localVideoShowResolution().get()
        val showDate = preferences.localVideoShowDate().get()
        val showFolderPath = preferences.localVideoShowFolderPath().get()
        val style = LocalMediaBrowserListRowPolicy.style()
        val resumeProgress = if (preferences.localVideoShowProgress().get()) {
            val encodedUri = Uri.encode(video.uri.toString())
            val position = LocalVideoResumePolicy.read(preferences.localVideoResumePositions().get(), encodedUri)
            LocalVideoResumeProgressPolicy.fraction(position, video.durationMs)
        } else null
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .appearanceSurface(shape = DS.radiusMedium, containerColor = DS.Surface.raised())
                .background(
                    if (selected) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f) else Color.Transparent,
                )
                .combinedClickable(
                    onClick = {
                        if (selected || hasSelection) onSelect() else {
                            context.startActivity(PlayerActivity.newFileIntent(context, video.uri, video.title, queueUris))
                        }
                    },
                    onLongClick = onSelect,
                )
                .semantics { this.selected = selected; role = Role.Button }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier.width(128.dp).aspectRatio(16f / 9f)
                    .clip(DS.radiusMedium)
                    .background(DS.Surface.raised()),
            ) {
                if (showThumbnails) {
                    VideoThumbnail(video = video, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.align(Alignment.Center).size(48.dp))
                }
                if (showDuration && video.durationMs > 0L) {
                    Text(
                        DateUtils.formatElapsedTime(video.durationMs / 1000L),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black.copy(alpha = 0.65f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                if (resumeProgress != null) {
                    Box(
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(4.dp),
                    ) {
                        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)))
                        Box(
                            Modifier.fillMaxHeight().fillMaxWidth(resumeProgress)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                }
                LocalMediaBrowserCardStatusOverlay(selected = selected, isFolder = false)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                if ("full_name" in selectedVideoFields) Text(
                    text = video.title,
                    style = if (recentlyPlayed) MaterialTheme.typography.titleSmall.copy(fontStyle = FontStyle.Italic)
                        else MaterialTheme.typography.titleSmall,
                    color = if (recentlyPlayed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
                    maxLines = style.titleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                )
                val metadata = listOfNotNull(
                    video.sizeBytes.takeIf { showFileSize && it > 0L }?.let { Formatter.formatShortFileSize(context, it) },
                    if (showResolution) {
                        LocalVideoMetadataPolicy.formatResolution(video.widthPx, video.heightPx).takeIf { it != "Unknown" }
                    } else null,
                    if (showDate) {
                        LocalVideoMetadataPolicy.dateAddedMillis(video.dateAddedSeconds)?.let {
                            DateUtils.getRelativeTimeSpanString(it, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
                        }
                    } else null,
                )
                val visibleMetadata = LocalMediaBrowserCardMetadataPolicy.normalize(metadata, maxItems = 4)
                if (visibleMetadata.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        visibleMetadata.forEach { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                    .background(DS.Surface.raised())
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                if (showFolderPath && !video.filePath.isNullOrBlank()) {
                    Text(java.io.File(video.filePath).parent.orEmpty(), style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    private fun LocalVideoGridCard(
        columns: Int,
        video: LocalVideoItem,
        queueUris: List<Uri>,
        hasSelection: Boolean,
        selected: Boolean,
        recentlyPlayed: Boolean,
        onSelect: () -> Unit,
    ) {
        val context = LocalContext.current
        val preferences = remember { Injekt.get<PlayerPreferences>() }
        val showThumbnails = preferences.localVideoShowThumbnails().get()
        val selectedVideoFields = preferences.localVideoVideoFields().get()
        val showDuration = preferences.localVideoShowDuration().get()
        val showFileSize = preferences.localVideoShowFileSize().get()
        val showResolution = preferences.localVideoShowResolution().get()
        val showDate = preferences.localVideoShowDate().get()
        val showFolderPath = preferences.localVideoShowFolderPath().get()
        val resumeProgress = if (preferences.localVideoShowProgress().get()) {
            val encodedUri = Uri.encode(video.uri.toString())
            val position = LocalVideoResumePolicy.read(preferences.localVideoResumePositions().get(), encodedUri)
            LocalVideoResumeProgressPolicy.fraction(position, video.durationMs)
        } else null
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .appearanceSurface(shape = DS.radiusMedium, containerColor = DS.Surface.raised())
                .background(
                    if (selected) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f) else Color.Transparent,
                )
                .combinedClickable(
                    onClick = {
                        if (selected || hasSelection) onSelect() else {
                            context.startActivity(PlayerActivity.newFileIntent(context, video.uri, video.title, queueUris))
                        }
                    },
                    onLongClick = onSelect,
                )
                .semantics { this.selected = selected; role = Role.Button },
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                    .clip(DS.radiusMedium)
                    .background(DS.Surface.raised()),
            ) {
                if (showThumbnails) {
                    VideoThumbnail(video = video, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.align(Alignment.Center).size(48.dp))
                }
                if (showDuration && video.durationMs > 0L) {
                    Text(
                        DateUtils.formatElapsedTime(video.durationMs / 1000L),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black.copy(alpha = 0.65f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                if (resumeProgress != null) {
                    Box(
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(4.dp),
                    ) {
                        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)))
                        Box(
                            Modifier.fillMaxHeight().fillMaxWidth(resumeProgress)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                }
                LocalMediaBrowserCardStatusOverlay(selected = selected, isFolder = false)
            }
            Column(
                modifier = Modifier.padding(horizontal = MaterialTheme.padding.small, vertical = MaterialTheme.padding.small),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                if ("full_name" in selectedVideoFields) Text(
                    text = video.title,
                    style = if (recentlyPlayed) MaterialTheme.typography.titleSmall.copy(fontStyle = FontStyle.Italic)
                        else MaterialTheme.typography.titleSmall,
                    color = if (recentlyPlayed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    textAlign = if (columns == 1) TextAlign.Start else TextAlign.Center,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
                val metadata = listOfNotNull(
                    video.durationMs.takeIf { showDuration && it > 0L }?.let { DateUtils.formatElapsedTime(it / 1000L) },
                    video.sizeBytes.takeIf { showFileSize && it > 0L }?.let { Formatter.formatShortFileSize(context, it) },
                    if (showResolution) {
                        LocalVideoMetadataPolicy.formatResolution(video.widthPx, video.heightPx).takeIf { it != "Unknown" }
                    } else null,
                    if (showDate) {
                        LocalVideoMetadataPolicy.dateAddedMillis(video.dateAddedSeconds)?.let {
                            DateUtils.getRelativeTimeSpanString(it, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
                        }
                    } else null,
                )
                val visibleMetadata = LocalMediaBrowserCardMetadataPolicy.normalize(metadata, maxItems = 4)
                if (visibleMetadata.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        visibleMetadata.forEach { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                    .background(DS.Surface.raised())
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                if (showFolderPath && !video.filePath.isNullOrBlank()) {
                    Text(java.io.File(video.filePath).parent.orEmpty(), style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    private fun LocalTreeEntryGridCard(
        entry: LocalTreeEntry,
        selected: Boolean,
        onClick: () -> Unit,
        onLongClick: () -> Unit,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(DS.radiusMedium)
                .background(
                    if (selected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                )
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .semantics { this.selected = selected; role = Role.Button },
        ) {
            Box {
                if (Injekt.get<PlayerPreferences>().localVideoShowThumbnails().get()) {
                    LocalTreeEntryThumbnail(entry, Modifier.fillMaxWidth().aspectRatio(16f / 9f))
                } else {
                    Box(
                        Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (entry.isDirectory) Icons.Outlined.FolderOpen else if (entry.mimeType.startsWith("video/")) Icons.Outlined.VideoFile else Icons.Outlined.InsertDriveFile,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }
                LocalMediaBrowserCardStatusOverlay(selected = selected, isFolder = entry.isDirectory)
            }
            Column(Modifier.padding(MaterialTheme.padding.small)) {
                Text(entry.name, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val detail = buildList {
                    add(entry.displayType)
                    if (Injekt.get<PlayerPreferences>().localVideoShowFileSize().get() && !entry.isDirectory && entry.sizeBytes > 0) {
                        add(Formatter.formatShortFileSize(LocalContext.current, entry.sizeBytes))
                    }
                    entry.modifiedSeconds.takeIf { it > 0L && Injekt.get<PlayerPreferences>().localVideoShowDate().get() }?.let {
                        add(java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT).format(java.util.Date(it * 1000L)))
                    }
                }
                LocalMediaBrowserMetadataChips(
                    items = LocalMediaBrowserCardMetadataPolicy.normalize(detail),
                    maxItems = 3,
                )
            }
        }
    }

    @Composable
    private fun LocalTreeEntryThumbnail(
        entry: LocalTreeEntry,
        modifier: Modifier = Modifier.size(width = 76.dp, height = 56.dp),
    ) {
        val context = LocalContext.current
        val showThumbnails = remember { Injekt.get<PlayerPreferences>().localVideoShowThumbnails() }.get()
        val supportsPreview = showThumbnails && !entry.isDirectory &&
            (entry.mimeType.startsWith("video/") || entry.mimeType.startsWith("image/"))
        val thumbnail by produceState<Bitmap?>(
            initialValue = if (supportsPreview) LocalVideoThumbnailCache.get(entry.uri, 320, 180) else null,
            entry.uri,
            supportsPreview,
        ) {
            value = if (!supportsPreview || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                null
            } else {
                withContext(Dispatchers.IO) {
                    LocalVideoThumbnailCache.get(entry.uri, 320, 180) ?: try {
                        context.contentResolver.loadThumbnail(
                            entry.uri,
                            Size(
                                LocalVideoThumbnailPolicy.normalizeDimension(320),
                                LocalVideoThumbnailPolicy.normalizeDimension(180),
                            ),
                            null,
                        ).also { bitmap ->
                            if (!bitmap.isRecycled) {
                                LocalVideoThumbnailCache.put(entry.uri, 320, 180, bitmap)
                            }
                        }
                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        null
                    }
                }
            }
        }
        Box(
            modifier = modifier
                .clip(DS.radiusSmall)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            if (thumbnail != null) {
                androidx.compose.foundation.Image(
                    bitmap = thumbnail!!.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                val icon = when {
                    entry.isDirectory -> Icons.Outlined.FolderOpen
                    entry.mimeType.startsWith("video/") -> Icons.Outlined.VideoFile
                    entry.mimeType.startsWith("audio/") -> Icons.Outlined.AudioFile
                    entry.mimeType.startsWith("image/") -> Icons.Outlined.Image
                    else -> Icons.Outlined.InsertDriveFile
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (entry.isDirectory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
    }

    @Composable
    private fun VideoThumbnail(video: LocalVideoItem, modifier: Modifier = Modifier.size(width = 96.dp, height = 54.dp)) {
        val context = LocalContext.current
        val thumbnail by produceState<Bitmap?>(initialValue = LocalVideoThumbnailCache.get(video.uri, 640, 360), video.uri) {
            value = withContext(Dispatchers.IO) {
                LocalVideoThumbnailCache.get(video.uri, 640, 360) ?: runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        context.contentResolver.loadThumbnail(video.uri, Size(640, 360), null)
                    } else {
                        null
                    }
                }.getOrNull()?.also { LocalVideoThumbnailCache.put(video.uri, 640, 360, it) }
            }
        }

        Box(
            modifier = modifier.appearanceSurface(
                shape = DS.radiusMedium,
                containerColor = DS.Surface.raised(),
            ),
            contentAlignment = Alignment.Center,
        ) {
            val bitmap = thumbnail
            if (bitmap != null) {
                androidx.compose.foundation.Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.PlayArrow,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(48.dp),
                )
            }
        }
    }
}
