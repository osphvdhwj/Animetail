package eu.kanade.tachiyomi.data.download.anime

import fi.iki.elonen.NanoHTTPD
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import okhttp3.Dns
import okhttp3.Headers
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.io.IOException
import java.io.InputStream
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.Collections
import kotlin.random.Random

/**
 * FFmpeg's HLS demuxer drops the rest of a segment whose connection is cut, so the downloaded
 * episode skips. FFmpeg reads through the relay, which must hand it complete segments, or record a
 * failure so the download fails instead of saving a video with a gap.
 */
class DownloadStreamRelayTest {

    private val segment = Random(1).nextBytes(256 * 1024)
    private val host = FakeHost(segment)
    private val relay = DownloadStreamRelay(
        OkHttpClient(),
        Headers.headersOf(
            "Referer",
            "https://example.org/",
            "Accept-Encoding",
            "gzip, deflate, br",
            "Host",
            "playlist.example.org",
        ),
    )
    private val ffmpeg = OkHttpClient()
    private var rangeHost: FakeHost? = null
    private var rangeRelay: DownloadStreamRelay? = null

    @AfterEach
    fun afterEach() {
        relay.stop()
        host.stop()
        rangeRelay?.stop()
        rangeHost?.stop()
    }

    private fun startAll() {
        host.start(NanoHTTPD.SOCKET_READ_TIMEOUT, true)
        relay.open()
    }

    private fun get(url: String) = get(relay, url)

    private fun get(relay: DownloadStreamRelay, url: String, range: String? = null) =
        ffmpeg.newCall(
            Request.Builder()
                .url(relay.relayUrl(url))
                .apply { range?.let { header("Range", it) } }
                .build(),
        ).execute()

    private fun startRangeRelay(
        segment: ByteArray,
        supportRanges: Boolean = true,
        rejectSubRanges: Boolean = false,
    ): Pair<FakeHost, DownloadStreamRelay> {
        val rangeHost = FakeHost(segment).apply {
            this.supportRanges = supportRanges
            this.rejectSubRanges = rejectSubRanges
            start(NanoHTTPD.SOCKET_READ_TIMEOUT, true)
        }
        val dns = Dns { host ->
            if (host.equals("cdn.example.org", ignoreCase = true)) {
                listOf(InetAddress.getByAddress(host, byteArrayOf(127, 0, 0, 1)))
            } else {
                Dns.SYSTEM.lookup(host)
            }
        }
        val rangeRelay = DownloadStreamRelay(OkHttpClient.Builder().dns(dns).build(), Headers.headersOf())
            .apply { readAhead = true }
            .open()
        this.rangeHost = rangeHost
        this.rangeRelay = rangeRelay
        return rangeHost to rangeRelay
    }

    @Test
    fun `large byte range is assembled from exact parallel ranges`() {
        val file = Random(2).nextBytes(9 * 1024 * 1024)
        val (rangeHost, rangeRelay) = startRangeRelay(file)
        val url = "http://cdn.example.org:${rangeHost.listeningPort}/episode.mp4"

        val response = get(rangeRelay, url, "bytes=0-")
        response.code shouldBe 206
        response.header("Content-Range") shouldBe "bytes 0-${file.size - 1}/${file.size}"
        val body = response.use { it.body.bytes() }

        body.contentEquals(file) shouldBe true
        val expectedRanges = (0 until file.size step (2 * 1024 * 1024)).map { from ->
            "bytes=$from-${minOf(from + 2 * 1024 * 1024, file.size) - 1}"
        }
        rangeHost.requests.first().range shouldBe "bytes=0-"
        rangeHost.requests.drop(1).mapNotNull { it.range }.toSet() shouldBe expectedRanges.toSet()
        rangeRelay.failure.shouldBeNull()
    }

    @Test
    fun `host without initial byte range support falls back to a sequential response`() {
        val file = Random(3).nextBytes(9 * 1024 * 1024)
        val (rangeHost, rangeRelay) = startRangeRelay(file, supportRanges = false)
        val url = "http://cdn.example.org:${rangeHost.listeningPort}/episode.mp4"

        val response = get(rangeRelay, url, "bytes=0-")
        response.code shouldBe 200
        response.use { it.body.bytes().contentEquals(file) } shouldBe true
        rangeHost.requests.map { it.range } shouldBe listOf("bytes=0-")
        rangeRelay.failure.shouldBeNull()
    }

    @Test
    fun `host with mismatched subrange end metadata fails instead of returning incomplete media`() {
        val file = Random(5).nextBytes(9 * 1024 * 1024)
        val (rangeHost, rangeRelay) = startRangeRelay(file)
        rangeHost.wrongRangeEnd = true
        val url = "http://cdn.example.org:${rangeHost.listeningPort}/episode.mp4"

        val response = get(rangeRelay, url, "bytes=0-")
        assertThrows<IOException> { response.use { it.body.bytes() } }
        rangeRelay.failure.shouldNotBeNull()
    }

    @Test
    fun `host with mismatched subrange total metadata fails instead of returning incomplete media`() {
        val file = Random(6).nextBytes(9 * 1024 * 1024)
        val (rangeHost, rangeRelay) = startRangeRelay(file)
        rangeHost.wrongRangeTotal = true
        val url = "http://cdn.example.org:${rangeHost.listeningPort}/episode.mp4"

        val response = get(rangeRelay, url, "bytes=0-")
        assertThrows<IOException> { response.use { it.body.bytes() } }
        rangeRelay.failure.shouldNotBeNull()
    }

    @Test
    fun `host that rejects a parallel subrange fails instead of returning incomplete media`() {
        val file = Random(4).nextBytes(9 * 1024 * 1024)
        val (rangeHost, rangeRelay) = startRangeRelay(file, rejectSubRanges = true)
        val url = "http://cdn.example.org:${rangeHost.listeningPort}/episode.mp4"

        val response = get(rangeRelay, url, "bytes=0-")
        response.code shouldBe 206
        assertThrows<IOException> { response.use { it.body.bytes() } }
        rangeRelay.failure.shouldNotBeNull()
        rangeHost.requests.any { it.range?.startsWith("bytes=2097152-") == true } shouldBe true
    }

    @Test
    fun `resuming input stream returns zero for an empty read and rejects reads after close`() {
        val url = "https://cdn.example.org/segment.ts".toHttpUrl()
        val request = Request.Builder().url(url).build()
        val response = okhttp3.Response.Builder()
            .request(request)
            .protocol(okhttp3.Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body("segment".toResponseBody())
            .build()
        val stream = relay.ResumingInputStream(url, response, null)

        stream.read(ByteArray(0), 0, 0) shouldBe 0
        stream.close()
        stream.read(ByteArray(0), 0, 0) shouldBe 0
        assertThrows<IOException> { stream.read() }
    }

    @Test
    fun `a segment cut halfway is resumed from where it stopped`() {
        startAll()
        host.cutFirstResponse = true

        val body = get("${host.url}/seg005.ts").use { it.body.bytes() }

        body.contentEquals(segment) shouldBe true
        host.requests.map { it.range } shouldBe listOf(null, "bytes=${segment.size / 2}-${segment.size - 1}")
        host.requests.map { it.referer }.distinct() shouldBe listOf("https://example.org/")
        relay.failure.shouldBeNull()
    }

    @Test
    fun `a cut segment the host won't resume fails the download`() {
        startAll()
        host.cutFirstResponse = true
        host.ignoreRanges = true

        assertThrows<IOException> { get("${host.url}/seg005.ts").use { it.body.bytes() } }

        relay.failure.shouldNotBeNull()
    }

    @Test
    fun `browser headers that break relaying are not sent to the host`() {
        startAll()

        get("${host.url}/seg005.ts").use { it.body.bytes() }

        val request = host.requests.single()
        request.referer shouldBe "https://example.org/"
        // OkHttp's own value, so it decompresses the response itself
        request.acceptEncoding shouldBe "gzip"
        request.host shouldBe "127.0.0.1:${host.listeningPort}"
    }

    @Test
    fun `a failure can be forgotten, and the first failure after that is reported`() {
        startAll()
        var reported: StreamRelayException? = null
        relay.onFailure = { reported = it }

        // ffprobe opening a variant FFmpeg won't download
        get("${host.url}/missing.ts").use { it.code shouldBe 404 }
        reported.shouldNotBeNull()
        relay.clearFailure()
        relay.failure.shouldBeNull()

        reported = null
        get("${host.url}/missing.ts").use { it.code shouldBe 404 }
        reported.shouldNotBeNull()
        relay.failure shouldBe reported
    }

    @Test
    fun `a segment the host refuses fails the download`() {
        startAll()

        get("${host.url}/missing.ts").use { it.code shouldBe 404 }

        relay.failure.shouldNotBeNull()
    }

    @Test
    fun `playlists are rewritten so their segments come through the relay`() {
        startAll()

        val playlist = get("${host.url}/hls/index.m3u8").use { it.body.string() }
        val segmentUrl = playlist.lines().single { it.startsWith("http") }

        segmentUrl.toHttpUrl().host shouldBe "127.0.0.1"
        segmentUrl.toHttpUrl().pathSegments.last() shouldBe "seg005.ts"
        ffmpeg.newCall(Request.Builder().url(segmentUrl).build()).execute()
            .use { it.body.bytes() }.contentEquals(segment) shouldBe true
    }

    @Test
    fun `a playlist that starts with a byte order mark is still rewritten`() {
        startAll()

        val playlist = get("${host.url}/hls/bom.m3u8").use { it.body.string() }

        playlist.lines().single { it.startsWith("http") }.toHttpUrl().host shouldBe "127.0.0.1"
    }

    @Test
    fun `every URI of a playlist is rewritten, except ones that aren't http`() {
        val base = "https://cdn.example.org/show/ep1/index.m3u8".toHttpUrl()
        val playlist = """
            #EXTM3U
            #EXT-X-KEY:METHOD=AES-128,URI="key.bin",IV=0x1
            #EXT-X-MAP:URI="/init.mp4"
            #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="a",URI="https://audio.example.org/ja.m3u8"
            #EXT-X-SESSION-KEY:METHOD=AES-128,URI="data:text/plain;base64,AAAA"
            #EXTINF:6.0,
            seg000.ts?token=abc

        """.trimIndent()

        DownloadStreamRelay.rewritePlaylist(playlist, base) {
            "relay:$it"
        } shouldBe """
            #EXTM3U
            #EXT-X-KEY:METHOD=AES-128,URI="relay:https://cdn.example.org/show/ep1/key.bin",IV=0x1
            #EXT-X-MAP:URI="relay:https://cdn.example.org/init.mp4"
            #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="a",URI="relay:https://audio.example.org/ja.m3u8"
            #EXT-X-SESSION-KEY:METHOD=AES-128,URI="data:text/plain;base64,AAAA"
            #EXTINF:6.0,
            relay:https://cdn.example.org/show/ep1/seg000.ts?token=abc

        """.trimIndent()
    }

    @Test
    fun `a server on the device is reached by name even when the source's DNS refuses localhost`() {
        // DNS-over-HTTPS doesn't resolve private hosts like localhost.
        val dohLike = Dns { throw UnknownHostException("private hosts not resolved: $it") }
        val localRelay = DownloadStreamRelay(OkHttpClient.Builder().dns(dohLike).build(), Headers.headersOf())
        host.start(NanoHTTPD.SOCKET_READ_TIMEOUT, true)
        localRelay.open()
        try {
            val url = relayGet(localRelay, "http://localhost:${host.listeningPort}/seg005.ts")

            url.contentEquals(segment) shouldBe true
            localRelay.failure.shouldBeNull()
        } finally {
            localRelay.stop()
        }
    }

    @Test
    fun `a server on the device gets no read timeout, other hosts keep theirs`() {
        relay.clientFor("http://localhost:8080/m3u8?url=x".toHttpUrl()).readTimeoutMillis shouldBe 0
        relay.clientFor("http://127.0.0.1:8080/m3u8".toHttpUrl()).readTimeoutMillis shouldBe 0
        relay.clientFor("http://[::1]:8080/m3u8".toHttpUrl()).readTimeoutMillis shouldBe 0
        relay.clientFor("https://cdn.example.org/seg.ts".toHttpUrl()).readTimeoutMillis shouldBe 20_000
    }

    @Test
    fun `MP4 byte ranges are fetched in parallel and assembled in exact order`() {
        val bytes = Random(2).nextBytes(9 * 1024 * 1024)
        val rangeHost = RangeHost(bytes)
        rangeHost.start(NanoHTTPD.SOCKET_READ_TIMEOUT, true)
        relay.open()
        relay.readAhead = true
        try {
            val body = ffmpeg.newCall(
                Request.Builder()
                    .url(relay.relayUrl("${rangeHost.url}/movie.mp4"))
                    .header("Range", "bytes=0-")
                    .build(),
            ).execute().use { it.body.bytes() }

            body.contentEquals(bytes) shouldBe true
            rangeHost.ranges.contains("bytes=0-2097151") shouldBe true
            rangeHost.ranges.contains("bytes=2097152-4194303") shouldBe true
            rangeHost.ranges.contains("bytes=4194304-6291455") shouldBe true
            rangeHost.ranges.contains("bytes=6291456-8388607") shouldBe true
            relay.failure.shouldBeNull()
        } finally {
            rangeHost.stop()
        }
    }

    @Test
    fun `MP4 relay fails when the host refuses a parallel range request`() {
        val bytes = Random(3).nextBytes(9 * 1024 * 1024)
        val rangeHost = RangeHost(bytes).apply { rejectNonInitialRanges = true }
        rangeHost.start(NanoHTTPD.SOCKET_READ_TIMEOUT, true)
        relay.open()
        relay.readAhead = true
        try {
            assertThrows<IOException> {
                ffmpeg.newCall(
                    Request.Builder()
                        .url(relay.relayUrl("${rangeHost.url}/movie.mp4"))
                        .header("Range", "bytes=0-")
                        .build(),
                ).execute().use { it.body.bytes() }
            }
            relay.failure.shouldNotBeNull()
        } finally {
            rangeHost.stop()
        }
    }

    private fun relayGet(relay: DownloadStreamRelay, url: String) =
        ffmpeg.newCall(Request.Builder().url(relay.relayUrl(url)).build()).execute().use { it.body.bytes() }

    private class RangeHost(private val bytes: ByteArray) : NanoHTTPD("127.0.0.1", 0) {
        val ranges: MutableList<String?> = Collections.synchronizedList(mutableListOf())

        @Volatile var rejectNonInitialRanges = false

        val url get() = "http://127.0.0.1:$listeningPort"

        override fun serve(session: IHTTPSession): Response {
            val range = session.headers["range"]
            ranges += range
            if (range == null) {
                return newFixedLengthResponse(Response.Status.OK, "video/mp4", bytes.inputStream(), bytes.size.toLong())
            }
            val start = range.substringAfter("bytes=").substringBefore('-').toLongOrNull() ?: 0L
            if (rejectNonInitialRanges && start > 0) {
                return newFixedLengthResponse(Response.Status.OK, "video/mp4", bytes.inputStream(), bytes.size.toLong())
            }
            val end = range.substringAfter('-').toLongOrNull()?.coerceAtMost(bytes.lastIndex.toLong())
                ?: bytes.lastIndex.toLong()
            val chunk = bytes.copyOfRange(start.toInt(), end.toInt() + 1)
            return newFixedLengthResponse(
                Response.Status.PARTIAL_CONTENT,
                "video/mp4",
                chunk.inputStream(),
                chunk.size.toLong(),
            ).apply {
                addHeader("Content-Range", "bytes $start-$end/${bytes.size}")
                addHeader("Accept-Ranges", "bytes")
            }
        }
    }

    private class FakeHost(private val segment: ByteArray) : NanoHTTPD("127.0.0.1", 0) {
        data class Received(val range: String?, val referer: String?, val acceptEncoding: String?, val host: String?)

        val requests: MutableList<Received> = Collections.synchronizedList(mutableListOf())

        @Volatile var cutFirstResponse = false

        @Volatile var ignoreRanges = false

        @Volatile var supportRanges = false

        @Volatile var rejectSubRanges = false

        @Volatile var wrongRangeEnd = false

        @Volatile var wrongRangeTotal = false

        val url get() = "http://127.0.0.1:$listeningPort"

        override fun serve(session: IHTTPSession): Response {
            if (session.uri == "/hls/index.m3u8" || session.uri == "/hls/bom.m3u8") {
                val bom = if (session.uri == "/hls/bom.m3u8") "\uFEFF" else ""
                val playlist = "$bom#EXTM3U\n#EXTINF:6.0,\n../seg005.ts\n#EXT-X-ENDLIST\n".toByteArray()
                return newFixedLengthResponse(
                    Response.Status.OK,
                    "application/vnd.apple.mpegurl",
                    playlist.inputStream(),
                    playlist.size.toLong(),
                )
            }
            if (session.uri != "/seg005.ts" && session.uri != "/episode.mp4") {
                return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "")
            }

            val range = session.headers["range"]
            requests +=
                Received(range, session.headers["referer"], session.headers["accept-encoding"], session.headers["host"])
            val parsedRange = range?.takeUnless { ignoreRanges }?.substringAfter("bytes=")
            val start = parsedRange?.substringBefore('-')?.toLongOrNull() ?: 0L
            val requestedEnd = parsedRange?.substringAfter('-', "")?.toLongOrNull()
                ?.coerceAtMost(segment.size - 1L) ?: (segment.size - 1L)
            val rangeAccepted = parsedRange != null && if (supportRanges) {
                !(rejectSubRanges && start > 0)
            } else {
                start > 0
            }
            val responseStart = if (rangeAccepted) start else 0L
            val responseEnd = if (rangeAccepted) requestedEnd else segment.size - 1L
            val bytes = segment.copyOfRange(responseStart.toInt(), responseEnd.toInt() + 1)
            val cut = cutFirstResponse && requests.size == 1
            val body: InputStream = if (cut) CutStream(bytes, segment.size / 2) else bytes.inputStream()
            val mime = if (session.uri.endsWith(".mp4")) "video/mp4" else "video/mp2t"

            val reportedEnd = if (wrongRangeEnd && responseStart > 0) responseEnd - 1 else responseEnd
            val reportedTotal = if (wrongRangeTotal && responseStart > 0) segment.size + 1 else segment.size
            val response = if (rangeAccepted) {
                newFixedLengthResponse(Response.Status.PARTIAL_CONTENT, mime, body, bytes.size.toLong())
                    .apply { addHeader("Content-Range", "bytes $responseStart-$reportedEnd/$reportedTotal") }
            } else {
                newFixedLengthResponse(Response.Status.OK, mime, body, bytes.size.toLong())
            }
            if (!ignoreRanges) response.addHeader("Accept-Ranges", "bytes")
            return response
        }
    }

    /** Sends the first [cutAt] bytes, then fails like a dropped connection. */
    private class CutStream(bytes: ByteArray, private val cutAt: Int) : InputStream() {
        private val input = bytes.inputStream()
        private var sent = 0

        override fun read(): Int = throw UnsupportedOperationException()

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (sent >= cutAt) throw IOException("connection dropped")
            val n = input.read(b, off, minOf(len, cutAt - sent))
            sent += n
            return n
        }
    }
}
