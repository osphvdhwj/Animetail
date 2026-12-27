package eu.kanade.tachiyomi.ui.more

import android.content.Context
import eu.kanade.tachiyomi.ui.player.network.redactUriUserInfo
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.hierynomus.msfscc.FileAttributes
import com.hierynomus.smbj.SMBClient
import com.hierynomus.smbj.auth.AuthenticationContext
import com.hierynomus.smbj.share.DiskShare
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import org.apache.commons.net.ftp.FTP
import org.apache.commons.net.ftp.FTPClient
import org.json.JSONArray
import org.json.JSONObject
import org.w3c.dom.Element
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.UnrecoverableKeyException
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties

internal fun containsNetworkControlCharacters(value: String): Boolean =
    value.any { it.code < 0x20 || it.code == 0x7F }

internal enum class NetworkProtocol(val defaultPort: Int, val label: String) {
    SMB(445, "SMB"),
    FTP(21, "FTP"),
    WEBDAV(80, "WebDAV"),
}

internal data class NetworkConnection(
    val id: String,
    val name: String,
    val protocol: NetworkProtocol,
    val host: String,
    val port: Int,
    val path: String,
    val username: String,
    val useAnonymous: Boolean,
    val passwordEncrypted: String,
) {
    override fun toString(): String =
        "NetworkConnection(id=$id, name=$name, protocol=$protocol, host=$host, port=$port, path=$path, " +
            "useAnonymous=$useAnonymous, credentials=[redacted])"
}

internal data class NetworkRemoteEntry(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val size: Long? = null,
)

internal fun decodeNetworkConnections(
    primaryRaw: String?,
    fallbackRaw: () -> String?,
    preferFallback: Boolean = false,
): List<NetworkConnection> {
    fun parse(raw: String): List<NetworkConnection>? = runCatching {
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val protocol = runCatching { NetworkProtocol.valueOf(item.optString("protocol")) }.getOrNull()
                ?: return@mapNotNull null
            NetworkConnection(
                id = item.optString("id"),
                name = item.optString("name"),
                protocol = protocol,
                host = item.optString("host"),
                port = item.optInt("port", protocol.defaultPort),
                path = item.optString("path", "/"),
                username = item.optString("username"),
                useAnonymous = item.optBoolean("useAnonymous"),
                passwordEncrypted = item.optString("passwordEncrypted"),
            )
        }
    }.getOrNull()

    val fallback = lazy { fallbackRaw()?.let(::parse) }
    if (preferFallback) fallback.value?.let { return it }
    return primaryRaw?.let(::parse) ?: fallback.value.orEmpty()
}

private class NetworkConnectionStorage(context: Context) {
    private val appContext = context.applicationContext
    private val keyAlias = "animetail_network_connections_aes"
    private val preferenceKey = "pref_local_video_network_connections"
    private val fallbackActiveKey = "pref_local_video_network_connections_fallback_active"
    private val encryptedPreferences by lazy {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            appContext,
            "local_network_connections",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    fun load(): List<NetworkConnection> {
        val fallbackPreferences = appContext.getSharedPreferences(
            "local_network_connections_fallback",
            Context.MODE_PRIVATE,
        )
        val fallbackIsAuthoritative = runCatching {
            fallbackPreferences.getBoolean(fallbackActiveKey, false)
        }.getOrDefault(false)
        val primaryRaw = runCatching { encryptedPreferences.getString(preferenceKey, null) }.getOrNull()
        return decodeNetworkConnections(
            primaryRaw = primaryRaw,
            fallbackRaw = {
                runCatching {
                    fallbackPreferences.getString(preferenceKey, null)?.let(::decryptBlob)
                }.getOrNull()
            },
            preferFallback = fallbackIsAuthoritative,
        )
    }

    fun save(connections: List<NetworkConnection>) {
        val array = JSONArray()
        connections.forEach { connection ->
            array.put(
                JSONObject()
                    .put("id", connection.id)
                    .put("name", connection.name)
                    .put("protocol", connection.protocol.name)
                    .put("host", connection.host)
                    .put("port", connection.port)
                    .put("path", connection.path)
                    .put("username", connection.username)
                    .put("useAnonymous", connection.useAnonymous)
                    .put("passwordEncrypted", connection.passwordEncrypted),
            )
        }
        val json = array.toString()
        val fallbackPreferences = appContext.getSharedPreferences(
            "local_network_connections_fallback",
            Context.MODE_PRIVATE,
        )
        val encrypted = encryptBlob(json)
        check(
            fallbackPreferences.edit()
                .putString(preferenceKey, encrypted)
                .putBoolean(fallbackActiveKey, true)
                .commit(),
        ) { "Unable to save encrypted network connections." }

        val primarySaved = runCatching {
            encryptedPreferences.edit().putString(preferenceKey, json).commit()
        }.getOrDefault(false)
        if (primarySaved) {
            // If cleanup fails, the backup is still current and remains authoritative.
            fallbackPreferences.edit()
                .remove(preferenceKey)
                .remove(fallbackActiveKey)
                .commit()
            return
        }

        // The backup is written first and marked authoritative before touching the primary.
        // This also protects recovery if clearing a stale primary value fails.
        val existingPrimary = runCatching { encryptedPreferences.getString(preferenceKey, null) }.getOrNull()
        if (existingPrimary != null) {
            check(encryptedPreferences.edit().remove(preferenceKey).commit()) {
                "Unable to activate encrypted network connection fallback."
            }
        }
    }

    fun encryptPassword(password: String): String = encryptBlob(password)
    fun decryptPassword(password: String): String = if (password.isBlank()) "" else decryptBlob(password)

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existingKey = try {
            keyStore.getKey(keyAlias, null) as? SecretKey
        } catch (_: UnrecoverableKeyException) {
            keyStore.deleteEntry(keyAlias)
            null
        }
        existingKey?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build(),
        )
        return generator.generateKey()
    }

    private fun encryptBlob(value: String): String = try {
        NetworkCredentialCipher.encrypt(value, secretKey())
    } catch (_: KeyPermanentlyInvalidatedException) {
        resetSecretKey()
        NetworkCredentialCipher.encrypt(value, secretKey())
    }

    private fun decryptBlob(value: String): String = try {
        NetworkCredentialCipher.decrypt(value, secretKey())
    } catch (error: KeyPermanentlyInvalidatedException) {
        resetSecretKey()
        throw error
    }

    private fun resetSecretKey() {
        KeyStore.getInstance("AndroidKeyStore").apply {
            load(null)
            deleteEntry(keyAlias)
        }
    }
}

private object NetworkRemoteBrowser {
    private val httpClient by lazy { OkHttpClient.Builder().followRedirects(true).build() }

    suspend fun list(connection: NetworkConnection, password: String, path: String): List<NetworkRemoteEntry> =
        withContext(Dispatchers.IO) {
            when (connection.protocol) {
                NetworkProtocol.SMB -> listSmb(connection, password, path)
                NetworkProtocol.FTP -> listFtp(connection, password, path)
                NetworkProtocol.WEBDAV -> listWebDav(connection, password, path)
            }
        }

    private fun listSmb(connection: NetworkConnection, password: String, path: String): List<NetworkRemoteEntry> {
        val segments = path.trim('/').split('/').filter(String::isNotBlank)
        require(segments.isNotEmpty()) { "Enter an SMB share name in the Path field (for example: media)." }
        val shareName = segments.first()
        val directory = segments.drop(1).joinToString("/")
        val client = SMBClient()
        client.use { smbClient ->
            smbClient.connect(normalizeNetworkHost(connection.host), connection.port).use { smbConnection ->
                val auth = if (connection.useAnonymous || connection.username.isBlank()) {
                    AuthenticationContext.anonymous()
                } else {
                    AuthenticationContext(connection.username, password.toCharArray(), null)
                }
                val session = smbConnection.authenticate(auth)
                session.use {
                    val share = session.connectShare(shareName) as DiskShare
                    share.use {
                        val entries = share.list(directory)
                        return entries
                            .filterNot { it.fileName == "." || it.fileName == ".." }
                            .map { item ->
                                val folder = (item.fileAttributes and FileAttributes.FILE_ATTRIBUTE_DIRECTORY.value) != 0L
                                NetworkRemoteEntry(
                                    name = item.fileName,
                                    path = (path.trimEnd('/') + "/" + item.fileName).trimStart('/'),
                                    isDirectory = folder,
                                )
                            }
                            .sortedWith(compareByDescending<NetworkRemoteEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
                    }
                }
            }
        }
    }

    private fun listFtp(connection: NetworkConnection, password: String, path: String): List<NetworkRemoteEntry> {
        require(!containsNetworkControlCharacters(path)) { "FTP path contains unsupported control characters." }
        if (!connection.useAnonymous && connection.username.isNotBlank()) {
            require(!containsNetworkControlCharacters(connection.username)) {
                "FTP username contains unsupported control characters."
            }
            require(!containsNetworkControlCharacters(password)) {
                "FTP password contains unsupported control characters."
            }
        }
        val client = FTPClient()
        try {
            client.connect(normalizeNetworkHost(connection.host), connection.port)
            val loggedIn = if (connection.useAnonymous || connection.username.isBlank()) {
                client.login("anonymous", "animetail@")
            } else {
                client.login(connection.username, password)
            }
            check(loggedIn) { "FTP login failed." }
            client.enterLocalPassiveMode()
            client.setFileType(FTP.BINARY_FILE_TYPE)
            val directory = path.ifBlank { "/" }
            val files = client.listFiles(directory)
            return files.filter {
                it.name != "." && it.name != ".." && !containsNetworkControlCharacters(it.name)
            }.map { file ->
                NetworkRemoteEntry(
                    name = file.name,
                    path = (directory.trimEnd('/') + "/" + file.name).ifBlank { "/" },
                    isDirectory = file.isDirectory,
                    size = file.size.takeIf { it >= 0 },
                )
            }.sortedWith(compareByDescending<NetworkRemoteEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
        } finally {
            if (client.isConnected) runCatching { client.disconnect() }
        }
    }

    private fun listWebDav(connection: NetworkConnection, password: String, path: String): List<NetworkRemoteEntry> {
        val secure = connection.port == 443
        val scheme = if (secure) "https" else "http"
        val encodedPath = encodeNetworkPath(path)
        val normalizedPath = if (encodedPath.isBlank()) "/" else "/$encodedPath"
        val basePath = if (normalizedPath == "/") "/" else "$normalizedPath/"
        val base = "$scheme://${formatNetworkUriHost(connection.host)}:${connection.port}$basePath"
        val body = """<?xml version="1.0" encoding="utf-8"?><d:propfind xmlns:d="DAV:"><d:prop><d:resourcetype/><d:getcontentlength/></d:prop></d:propfind>"""
        val requestBuilder = Request.Builder()
            .url(base)
            .method("PROPFIND", body.toRequestBody("application/xml; charset=utf-8".toMediaType()))
            .header("Depth", "1")
        if (!connection.useAnonymous && connection.username.isNotBlank()) {
            val token = Base64.encodeToString(
                "${connection.username}:$password".toByteArray(StandardCharsets.UTF_8),
                Base64.NO_WRAP,
            )
            requestBuilder.header("Authorization", "Basic $token")
        }
        httpClient.newCall(requestBuilder.build()).execute().use { response ->
            check(response.code == 207 || response.isSuccessful) {
                "WebDAV request failed: HTTP ${response.code}"
            }
            val xml = response.body?.string().orEmpty()
            val factory = javax.xml.parsers.DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = true
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
                setFeature("http://xml.org/sax/features/external-general-entities", false)
                setFeature("http://xml.org/sax/features/external-parameter-entities", false)
                setExpandEntityReferences(false)
            }
            val document = factory.newDocumentBuilder().parse(xml.byteInputStream())
            val responses = document.getElementsByTagNameNS("*", "response")
            return (0 until responses.length).mapNotNull { index ->
                val responseElement = responses.item(index) as? Element ?: return@mapNotNull null
                val href = responseElement.getElementsByTagNameNS("*", "href").item(0)?.textContent ?: return@mapNotNull null
                val hrefPath = Uri.parse(href).encodedPath ?: href
                val decodedPath = Uri.decode(hrefPath).trimEnd('/')
                val current = Uri.decode(Uri.parse(base).encodedPath ?: "/").trimEnd('/')
                if (decodedPath == current || decodedPath.isBlank()) return@mapNotNull null
                val prop = responseElement.getElementsByTagNameNS("*", "prop").item(0) as? Element
                val isDirectory = prop?.getElementsByTagNameNS("*", "collection")?.length?.let { it > 0 } == true
                val length = prop?.getElementsByTagNameNS("*", "getcontentlength")?.item(0)?.textContent?.toLongOrNull()
                val name = decodedPath.substringAfterLast('/')
                if (name.isBlank()) return@mapNotNull null
                NetworkRemoteEntry(name, decodedPath, isDirectory, length)
            }.distinctBy { it.path }.sortedWith(compareByDescending<NetworkRemoteEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
        }
    }

    fun playbackUri(connection: NetworkConnection, password: String, remotePath: String): Uri =
        buildNetworkPlaybackUriString(connection, password, remotePath).toUri()
}

@Composable
internal fun LocalNetworkConnectionsSection() {
    val context = LocalContext.current
    val storage = remember(context) { NetworkConnectionStorage(context) }
    val scope = rememberCoroutineScope()
    var connections by remember { mutableStateOf(storage.load()) }
    var editing by remember { mutableStateOf<NetworkConnection?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<NetworkConnection?>(null) }
    var selected by remember { mutableStateOf<NetworkConnection?>(null) }
    var currentPath by remember { mutableStateOf("") }
    var entries by remember { mutableStateOf<List<NetworkRemoteEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var gridMode by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun refresh(connection: NetworkConnection, path: String) {
        loading = true
        error = null
        scope.launch {
            val result = runCatching {
                NetworkRemoteBrowser.list(connection, storage.decryptPassword(connection.passwordEncrypted), path)
            }
            result.onSuccess { entries = it }
                .onFailure {
                    error = redactUriUserInfo(it.message ?: context.getString(android.R.string.unknownName))
                    entries = emptyList()
                }
            loading = false
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider()
        Spacer(Modifier.height(18.dp))
        Text(
            text = stringResource(TLMR.strings.local_video_network_connections),
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(8.dp))

        if (selected == null) {
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
            }
            if (connections.isEmpty()) {
                Text(
                    text = stringResource(TLMR.strings.local_video_network_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                connections.forEach { connection ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(22.dp))
                        Column(
                            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                        ) {
                            Text(connection.name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "${connection.protocol.label} · ${connection.host}:${connection.port}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = {
                            selected = connection
                            currentPath = connection.path.trim('/').ifBlank { if (connection.protocol == NetworkProtocol.SMB) "" else "/" }
                            refresh(connection, currentPath)
                        }) { Text("Browse") }
                        IconButton(onClick = { editing = connection }) {
                            Icon(Icons.Outlined.Edit, contentDescription = stringResource(TLMR.strings.local_video_network_edit))
                        }
                        IconButton(onClick = { deleteTarget = connection }) {
                            Icon(Icons.Outlined.Delete, contentDescription = stringResource(TLMR.strings.local_video_network_delete))
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(TLMR.strings.local_video_network_add))
            }
        } else {
            val connection = selected!!
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = { selected = null; error = null }) { Text("Connections") }
                Text(" / ", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(connection.name, style = MaterialTheme.typography.titleSmall)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                FilterChip(selected = !gridMode, onClick = { gridMode = false }, label = { Text("List") })
                Spacer(Modifier.width(6.dp))
                FilterChip(selected = gridMode, onClick = { gridMode = true }, label = { Text("Grid") })
            }
            val crumbs = currentPath.trim('/').split('/').filter(String::isNotBlank)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = {
                    currentPath = if (connection.protocol == NetworkProtocol.SMB) connection.path.trim('/').substringBefore('/') else "/"
                    refresh(connection, currentPath)
                }) { Text("Root") }
                var accumulated = ""
                crumbs.forEach { crumb ->
                    accumulated = if (accumulated.isBlank()) crumb else "$accumulated/$crumb"
                    val target = accumulated
                    Text("›")
                    TextButton(onClick = { currentPath = target; refresh(connection, target) }) { Text(crumb) }
                }
            }
            when {
                loading -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    CircularProgressIndicator()
                    Text(stringResource(TLMR.strings.local_video_network_loading), style = MaterialTheme.typography.bodySmall)
                }
                error != null -> Text(
                    "${stringResource(TLMR.strings.local_video_network_error_connect)}: $error",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
                entries.isEmpty() -> Text("No files or folders found.", style = MaterialTheme.typography.bodySmall)
            }
            entries.chunked(if (gridMode) 2 else 1).forEach { rowEntries ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowEntries.forEach { entry ->
                        Row(
                            modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                if (entry.isDirectory) Icons.Outlined.Folder else Icons.Outlined.Movie,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                                Text(entry.name, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                                entry.size?.let {
                                    Text(
                                        android.text.format.Formatter.formatShortFileSize(context, it),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            TextButton(onClick = {
                                if (entry.isDirectory) {
                                    currentPath = entry.path
                                    refresh(connection, currentPath)
                                } else {
                                    runCatching {
                                        val password = storage.decryptPassword(connection.passwordEncrypted)
                                        context.startActivity(
                                            eu.kanade.tachiyomi.ui.player.PlayerActivity.newFileIntent(
                                                context,
                                                NetworkRemoteBrowser.playbackUri(connection, password, entry.path),
                                                title = entry.name,
                                            ),
                                        )
                                    }.onFailure { error = redactUriUserInfo(it.message ?: "Unable to play remote file") }
                                }
                            }) {
                                Text(if (entry.isDirectory) "Open" else "Play")
                            }
                        }
                    }
                    if (gridMode && rowEntries.size == 1) Spacer(Modifier.weight(1f))
                }
                if (!gridMode) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            OutlinedButton(
                onClick = { selected = null; error = null },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            ) { Text("Back to connections") }
        }
    }

    if (showAdd || editing != null) {
        NetworkConnectionDialog(
            initial = editing,
            storage = storage,
            onDismiss = { showAdd = false; editing = null },
            onSave = { connection ->
                val updatedConnections = if (editing == null) {
                    connections + connection
                } else {
                    connections.map { if (it.id == connection.id) connection else it }
                }
                storage.save(updatedConnections)
                connections = updatedConnections
                showAdd = false
                editing = null
            },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(TLMR.strings.local_video_network_delete)) },
            text = { Text(stringResource(TLMR.strings.local_video_network_delete_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    val updatedConnections = connections.filterNot { it.id == target.id }
                    runCatching { storage.save(updatedConnections) }
                        .onSuccess {
                            connections = updatedConnections
                            deleteTarget = null
                            error = null
                        }
                        .onFailure {
                            deleteTarget = null
                            error = "Unable to save encrypted network connections."
                        }
                }) { Text(stringResource(TLMR.strings.local_video_network_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text(stringResource(TLMR.strings.local_video_network_cancel)) }
            },
        )
    }
}

@Composable
private fun NetworkConnectionDialog(
    initial: NetworkConnection?,
    storage: NetworkConnectionStorage,
    onDismiss: () -> Unit,
    onSave: (NetworkConnection) -> Unit,
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var protocol by remember(initial) { mutableStateOf(initial?.protocol ?: NetworkProtocol.SMB) }
    var host by remember(initial) { mutableStateOf(initial?.host.orEmpty()) }
    var port by remember(initial) { mutableStateOf((initial?.port ?: NetworkProtocol.SMB.defaultPort).toString()) }
    var path by remember(initial) { mutableStateOf(initial?.path ?: "") }
    var username by remember(initial) { mutableStateOf(initial?.username.orEmpty()) }
    var passwordLoadError by remember(initial) { mutableStateOf(!initial?.passwordEncrypted.isNullOrBlank()) }
    var passwordWasReentered by remember(initial) { mutableStateOf(false) }
    var password by remember(initial) { mutableStateOf("") }
    LaunchedEffect(initial) {
        val encryptedPassword = initial?.passwordEncrypted.orEmpty()
        if (encryptedPassword.isNotBlank()) {
            runCatching { storage.decryptPassword(encryptedPassword) }
                .onSuccess {
                    if (!passwordWasReentered) password = it
                    passwordLoadError = false
                }
                .onFailure { passwordLoadError = true }
        }
    }
    var anonymous by remember(initial) { mutableStateOf(initial?.useAnonymous ?: false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) TLMR.strings.local_video_network_add else TLMR.strings.local_video_network_edit)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().height(460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(name, { name = it }, label = { Text(stringResource(TLMR.strings.local_video_network_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(stringResource(TLMR.strings.local_video_network_protocol), style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    NetworkProtocol.entries.forEach { item ->
                        FilterChip(
                            selected = protocol == item,
                            onClick = {
                                protocol = item
                                port = item.defaultPort.toString()
                            },
                            label = { Text(stringResource(when (item) { NetworkProtocol.SMB -> TLMR.strings.protocol_smb; NetworkProtocol.FTP -> TLMR.strings.protocol_ftp; NetworkProtocol.WEBDAV -> TLMR.strings.protocol_webdav })) },
                        )
                    }
                }
                OutlinedTextField(host, { host = it }, label = { Text(stringResource(TLMR.strings.local_video_network_host)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(port, { port = it.filter(Char::isDigit).take(5) }, label = { Text(stringResource(TLMR.strings.local_video_network_port)) }, singleLine = true, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    path,
                    { path = it },
                    label = { Text(stringResource(TLMR.strings.local_video_network_path)) },
                    placeholder = { Text(if (protocol == NetworkProtocol.SMB) "share/folder" else "/folder") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(username, { username = it }, label = { Text(stringResource(TLMR.strings.local_video_network_username)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    password,
                    {
                        password = it
                        passwordWasReentered = true
                    },
                    label = { Text(stringResource(TLMR.strings.local_video_network_password)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    enabled = !anonymous,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!canSaveNetworkConnection(passwordLoadError, passwordWasReentered, anonymous)) {
                    Text(
                        "Saved password could not be decrypted. Re-enter it before saving.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(TLMR.strings.local_video_network_anonymous), modifier = Modifier.weight(1f))
                    Switch(checked = anonymous, onCheckedChange = { anonymous = it })
                }
                saveError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cleanHost = runCatching { normalizeNetworkHost(host) }.getOrNull()
                val parsedPort = port.toIntOrNull()
                if (name.isBlank() || cleanHost == null || parsedPort !in 1..65535) {
                    saveError = "Enter a name, valid host, and valid port."
                    return@TextButton
                }
                if (!canSaveNetworkConnection(passwordLoadError, passwordWasReentered, anonymous)) {
                    saveError = "Re-enter the saved password or choose anonymous access before saving."
                    return@TextButton
                }
                runCatching {
                    val encrypted = if (anonymous) "" else storage.encryptPassword(password)
                    onSave(
                        NetworkConnection(
                            id = initial?.id ?: java.util.UUID.randomUUID().toString(),
                            name = name.trim(),
                            protocol = protocol,
                            host = cleanHost,
                            port = parsedPort!!,
                            path = path.trim().ifBlank { if (protocol == NetworkProtocol.SMB) "" else "/" },
                            username = username.trim(),
                            useAnonymous = anonymous,
                            passwordEncrypted = encrypted,
                        ),
                    )
                }.onFailure { saveError = "Unable to protect credentials on this device." }
            }) { Text(stringResource(TLMR.strings.local_video_network_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(TLMR.strings.local_video_network_cancel)) }
        },
    )
}
