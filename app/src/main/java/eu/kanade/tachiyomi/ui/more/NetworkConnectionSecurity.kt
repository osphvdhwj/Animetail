package eu.kanade.tachiyomi.ui.more

import java.net.IDN
import java.net.Inet6Address
import java.net.InetAddress
import java.nio.charset.StandardCharsets
import okio.ByteString.Companion.decodeBase64
import okio.ByteString.Companion.toByteString
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** JVM-testable authenticated encryption for saved network connection credentials. */
internal object NetworkCredentialCipher {
    private const val IV_LENGTH_BYTES = 12
    private const val GCM_TAG_LENGTH_BITS = 128

    fun encrypt(value: String, key: SecretKey): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val encrypted = cipher.doFinal(value.toByteArray(StandardCharsets.UTF_8))
        return (cipher.iv + encrypted).toByteString().base64()
    }

    fun decrypt(value: String, key: SecretKey): String {
        val combined = value.decodeBase64()?.toByteArray()
            ?: throw IllegalArgumentException("Invalid encrypted network credential")
        require(combined.size > IV_LENGTH_BYTES) { "Invalid encrypted network credential" }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            key,
            GCMParameterSpec(GCM_TAG_LENGTH_BITS, combined.copyOfRange(0, IV_LENGTH_BYTES)),
        )
        return String(
            cipher.doFinal(combined.copyOfRange(IV_LENGTH_BYTES, combined.size)),
            StandardCharsets.UTF_8,
        )
    }
}

/**
 * Validates a host before it is inserted into an authority component. Returns an unbracketed
 * hostname/IP literal; IPv6 brackets are added only when constructing the URI.
 */
internal fun normalizeNetworkHost(rawHost: String): String {
    val host = rawHost.trim()
        .removePrefix("https://")
        .removePrefix("http://")
        .trimEnd('/')
    require(host.isNotBlank()) { "Enter a valid server host." }
    val unwrapped = if (host.startsWith("[") && host.endsWith("]")) {
        host.substring(1, host.length - 1)
    } else {
        host
    }
    require(unwrapped.isNotBlank()) { "Enter a valid server host." }

    if (unwrapped.contains(':')) {
        require('%' !in unwrapped && InetAddress.getByName(unwrapped) is Inet6Address) {
            "Enter a valid server host."
        }
        return unwrapped.lowercase()
    }

    require(unwrapped.none { it.isWhitespace() || it in "/?#@:" }) { "Enter a valid server host." }
    val asciiHost = IDN.toASCII(unwrapped, IDN.USE_STD3_ASCII_RULES)
    require(
        asciiHost.length <= 253 &&
            asciiHost.split('.').all { it.isNotBlank() && it.length <= 63 },
    ) { "Enter a valid server host." }
    return asciiHost
}

internal fun formatNetworkUriHost(rawHost: String): String {
    val host = normalizeNetworkHost(rawHost)
    return if (host.contains(':')) "[$host]" else host
}

internal fun canSaveNetworkConnection(
    passwordLoadFailed: Boolean,
    passwordWasReentered: Boolean,
    anonymous: Boolean,
): Boolean = !passwordLoadFailed || passwordWasReentered || anonymous

internal fun encodeNetworkPath(path: String): String =
    path.trim('/').split('/').filter(String::isNotBlank).joinToString("/") { encodeNetworkUriComponent(it) }

/** Encodes one URI component without converting spaces to '+' or escaping path separators. */
internal fun encodeNetworkUriComponent(value: String): String {
    val hex = "0123456789ABCDEF"
    return buildString {
        value.toByteArray(StandardCharsets.UTF_8).forEach { byte ->
            val valueByte = byte.toInt() and 0xFF
            val isUnreserved = valueByte in 0x41..0x5A ||
                valueByte in 0x61..0x7A ||
                valueByte in 0x30..0x39 ||
                valueByte == 0x2D ||
                valueByte == 0x2E ||
                valueByte == 0x5F ||
                valueByte == 0x7E
            if (isUnreserved) {
                append(valueByte.toChar())
            } else {
                append('%')
                append(hex[valueByte ushr 4])
                append(hex[valueByte and 0x0F])
            }
        }
    }
}

internal fun buildNetworkPlaybackUriString(
    connection: NetworkConnection,
    password: String,
    remotePath: String,
): String {
    require(connection.port in 1..65535) { "Enter a valid server port." }
    val scheme = when (connection.protocol) {
        NetworkProtocol.SMB -> "smb"
        NetworkProtocol.FTP -> "ftp"
        NetworkProtocol.WEBDAV -> if (connection.port == 443) "https" else "http"
    }
    val uriHost = formatNetworkUriHost(connection.host)
    val userInfo = if (connection.useAnonymous || connection.username.isBlank()) {
        ""
    } else {
        "${encodeNetworkUriComponent(connection.username)}:${encodeNetworkUriComponent(password)}@"
    }
    val encodedPath = encodeNetworkPath(remotePath)
    return "$scheme://$userInfo$uriHost:${connection.port}/$encodedPath"
}
