package eu.kanade.tachiyomi.ui.more

import eu.kanade.tachiyomi.ui.player.network.NetworkStreamRequest
import eu.kanade.tachiyomi.ui.player.network.redactUriUserInfo
import java.util.Base64
import javax.crypto.AEADBadTagException
import javax.crypto.spec.SecretKeySpec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NetworkConnectionSecurityTest {

    private val key = SecretKeySpec(ByteArray(32) { it.toByte() }, "AES")
    private val wrongKey = SecretKeySpec(ByteArray(32) { (it + 1).toByte() }, "AES")

    @Test
    fun `credentials are authenticated encrypted with a fresh nonce`() {
        val password = "p@ss:/?#% secret"
        val first = NetworkCredentialCipher.encrypt(password, key)
        val second = NetworkCredentialCipher.encrypt(password, key)

        assertFalse(first.contains(password))
        assertFalse(first == second)
        assertEquals(password, NetworkCredentialCipher.decrypt(first, key))
    }

    @Test
    fun `tampered ciphertext fails authentication without returning plaintext`() {
        val encrypted = NetworkCredentialCipher.encrypt("secret", key)
        val bytes = Base64.getDecoder().decode(encrypted)
        bytes[bytes.lastIndex] = (bytes.last().toInt() xor 0x01).toByte()
        val tampered = Base64.getEncoder().encodeToString(bytes)

        assertThrows(AEADBadTagException::class.java) {
            NetworkCredentialCipher.decrypt(tampered, key)
        }
    }

    @Test
    fun `wrong key and truncated ciphertext fail closed`() {
        val encrypted = NetworkCredentialCipher.encrypt("secret", key)
        assertThrows(AEADBadTagException::class.java) {
            NetworkCredentialCipher.decrypt(encrypted, wrongKey)
        }
        assertThrows(IllegalArgumentException::class.java) {
            NetworkCredentialCipher.decrypt(Base64.getEncoder().encodeToString(ByteArray(12)), key)
        }
    }

    @Test
    fun `URI credentials and reserved path characters are encoded as components`() {
        val connection = connection(
            protocol = NetworkProtocol.FTP,
            host = "media.example",
            port = 21,
            username = "user@domain:/",
        )

        assertEquals(
            "ftp://user%40domain%3A%2F:p%40ss%3A%2F%3F%23%25@media.example:21/folder%20one/50%25%23%3Fx",
            buildNetworkPlaybackUriString(connection, "p@ss:/?#%", "/folder one/50%#?x"),
        )
    }

    @Test
    fun `SMB and WebDAV preserve path boundaries while encoding reserved segment characters`() {
        val smb = connection(NetworkProtocol.SMB, "2001:db8::1", 445)
        val webDav = connection(
            protocol = NetworkProtocol.WEBDAV,
            host = "dav.example",
            port = 443,
            username = "user@domain",
        )

        assertEquals(
            "smb://[2001:db8::1]:445/share%20name/file%231.mkv",
            buildNetworkPlaybackUriString(smb, "", "share name/file#1.mkv"),
        )
        assertEquals(
            "https://user%40domain:p%40ss@dav.example:443/media/Season%20%231/clip%3Fx%3D1",
            buildNetworkPlaybackUriString(webDav, "p@ss", "media/Season #1/clip?x=1"),
        )
        assertEquals("media/Season%20%231/clip%3Fx%3D1", encodeNetworkPath("media/Season #1/clip?x=1"))
    }

    @Test
    fun `anonymous URI omits user info and WebDAV uses HTTPS on port 443`() {
        val anonymous = connection(
            protocol = NetworkProtocol.WEBDAV,
            host = "media.example",
            port = 443,
            username = "private-user",
            useAnonymous = true,
        )

        assertEquals(
            "https://media.example:443/folder/file.mkv",
            buildNetworkPlaybackUriString(anonymous, "private-password", "/folder/file.mkv"),
        )
    }

    @Test
    fun `IPv6 host is bracketed and international host is normalized`() {
        val ipv6 = connection(NetworkProtocol.SMB, "2001:db8::1", 445)
        val international = connection(NetworkProtocol.FTP, "bücher.example", 21)

        assertEquals(
            "smb://[2001:db8::1]:445/share/video.mkv",
            buildNetworkPlaybackUriString(ipv6, "", "share/video.mkv"),
        )
        assertEquals("[2001:db8::1]", formatNetworkUriHost(ipv6.host))
        assertEquals("xn--bcher-kva.example", normalizeNetworkHost(international.host))
    }

    @Test
    fun `failed password decryption blocks saving until re-entry or anonymous mode`() {
        assertFalse(
            canSaveNetworkConnection(passwordLoadFailed = true, passwordWasReentered = false, anonymous = false),
        )
        assertTrue(canSaveNetworkConnection(passwordLoadFailed = true, passwordWasReentered = true, anonymous = false))
        assertTrue(canSaveNetworkConnection(passwordLoadFailed = true, passwordWasReentered = false, anonymous = true))
        assertTrue(
            canSaveNetworkConnection(passwordLoadFailed = false, passwordWasReentered = false, anonymous = false),
        )
    }

    @Test
    fun `host authority injection and invalid ports are rejected`() {
        assertThrows(IllegalArgumentException::class.java) { normalizeNetworkHost("media.example/path") }
        assertThrows(IllegalArgumentException::class.java) { normalizeNetworkHost("user@media.example") }
        assertThrows(IllegalArgumentException::class.java) {
            buildNetworkPlaybackUriString(connection(NetworkProtocol.FTP, "media.example", 70000), "", "/file")
        }
    }

    @Test
    fun `connection and stream request string representations redact credentials`() {
        val connection = connection(NetworkProtocol.FTP, "media.example", 21, username = "secret-user")
            .copy(passwordEncrypted = "encrypted-secret")
        val url = "ftp://secret-user:secret-password@media.example:21/file.mkv"
        val request = NetworkStreamRequest(
            url = url,
            title = "Video",
            headers = listOf(
                NetworkStreamRequest.NetworkHeader("Authorization", "Basic secret-token"),
                NetworkStreamRequest.NetworkHeader("X-Api-Key", "private-api-key"),
            ),
            playlist = listOf(NetworkStreamRequest.NetworkStreamItem(url, "Video")),
        )

        assertFalse(connection.toString().contains("secret-user"))
        assertFalse(connection.toString().contains("encrypted-secret"))
        assertFalse(request.toString().contains("secret-password"))
        assertFalse(request.toString().contains("secret-token"))
        assertFalse(request.toString().contains("private-api-key"))
        assertFalse(request.toString().contains("secret-user"))
        assertFalse(request.playlist.first().toString().contains("secret-password"))
    }

    @Test
    fun `URI user info is redacted from diagnostic text`() {
        val diagnostic = "Failed smb://user%40domain:p%40ss@server/share/video.mkv " +
            "and ftp://anonymous:secret@host/file\nAuthorization: Basic secret-token\nX-Api-Key: private-api-key"
        val redacted = redactUriUserInfo(diagnostic)

        assertFalse(redacted.contains("p%40ss"))
        assertFalse(redacted.contains("secret@"))
        assertFalse(redacted.contains("secret-token"))
        assertFalse(redacted.contains("private-api-key"))
        assertTrue(redacted.contains("Authorization: [redacted]"))
        assertTrue(redacted.contains("X-Api-Key: [redacted]"))
        assertTrue(redacted.contains("smb://[redacted]@server"))
        assertTrue(redacted.contains("ftp://[redacted]@host"))
    }

    @Test
    fun `query credentials are redacted from stream and diagnostic URLs`() {
        val url = "https://cdn.example/video.mkv?quality=720&access%5Ftoken=private-token&X-Amz-Signature=private-signature"
        val request = NetworkStreamRequest(url = url, title = "Video")
        val redacted = redactUriUserInfo("Failed $url")

        assertFalse(request.toString().contains("private-token"))
        assertFalse(request.toString().contains("private-signature"))
        assertFalse(redacted.contains("private-token"))
        assertFalse(redacted.contains("private-signature"))
        assertTrue(redacted.contains("quality=720"))
        assertTrue(redacted.contains("access%5Ftoken=[redacted]"))
        assertTrue(redacted.contains("X-Amz-Signature=[redacted]"))
    }

    @Test
    fun `query redaction covers signed URL fragments without hiding ordinary parameters`() {
        val redacted = redactUriUserInfo("https://cdn.example/video?quality=1080&sig=secret#sid=session-secret")

        assertFalse(redacted.contains("secret"))
        assertTrue(redacted.contains("quality=1080"))
        assertTrue(redacted.contains("sig=[redacted]"))
        assertTrue(redacted.contains("sid=[redacted]"))
    }

    @Test
    fun `FTP command arguments reject control characters`() {
        assertTrue(containsNetworkControlCharacters("folder\\r\\nQUIT"))
        assertTrue(containsNetworkControlCharacters("user\\u0000name"))
        assertFalse(containsNetworkControlCharacters("media/Season 1"))
    }

    @Test
    fun `malformed primary connection data falls back but an empty primary remains authoritative`() {
        val fallback = """[{"id":"backup","name":"Backup","protocol":"FTP","host":"backup.example","port":21,"path":"/","username":"","useAnonymous":true,"passwordEncrypted":""}]"""
        val recovered = decodeNetworkConnections("not-json") { fallback }

        assertEquals("backup", recovered.single().id)

        val stalePrimary = """[{"id":"stale","name":"Stale","protocol":"FTP","host":"old.example","port":21,"path":"/","username":"","useAnonymous":true,"passwordEncrypted":""}]"""
        val authoritativeBackup = decodeNetworkConnections(stalePrimary, { fallback }, preferFallback = true)
        assertEquals("backup", authoritativeBackup.single().id)

        var fallbackRead = false
        val intentionallyEmpty = decodeNetworkConnections("[]") {
            fallbackRead = true
            fallback
        }
        assertTrue(intentionallyEmpty.isEmpty())
        assertFalse(fallbackRead)
    }

    private fun connection(
        protocol: NetworkProtocol,
        host: String,
        port: Int,
        username: String = "",
        useAnonymous: Boolean = false,
    ) = NetworkConnection(
        id = "connection",
        name = "Media server",
        protocol = protocol,
        host = host,
        port = port,
        path = "/",
        username = username,
        useAnonymous = useAnonymous,
        passwordEncrypted = "",
    )
}
