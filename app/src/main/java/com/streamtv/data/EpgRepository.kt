package com.streamtv.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import java.io.BufferedInputStream

class EpgRepository {
    // A whole server's guide can be tens of megabytes: only a stalled download fails, not a long one.
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .callTimeout(5, TimeUnit.MINUTES)
        .build()
    /**
     * The guide's programmes, and the address they came from: a playlist given as the guide is
     * read only for the guide its first line names.
     */
    suspend fun load(url: String, wanted: ((String) -> Boolean)? = null, fromPlaylist: Boolean = false): Pair<String, List<EpgProgram>> = withContext(Dispatchers.IO) {
        require(url.startsWith("http://") || url.startsWith("https://")) { "Enter a valid XMLTV URL" }
        val request = Request.Builder().url(url).header("User-Agent", "streamtv/1.0").build()
        val guide = client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("EPG request failed: HTTP ${response.code}")
            val stream = BufferedInputStream(response.body?.byteStream() ?: error("Empty EPG response"))
            stream.mark(PeekBytes)
            val head = ByteArray(PeekBytes)
            var read = 0
            while (read < PeekBytes) { val n = stream.read(head, read, PeekBytes - read); if (n < 0) break; read += n }
            stream.reset()
            val gzipped = read >= 2 && head[0] == 0x1f.toByte() && head[1] == 0x8b.toByte()
            val playlist = if (gzipped || fromPlaylist) null else playlistHeader(head.copyOf(read))
            if (playlist != null) M3uParser.guideUrl(playlist) ?: error("This address is a playlist without a TV guide")
            else try {
                return@withContext url to XmlTvParser.parse(stream, gzipped, wanted)
            } catch (e: org.xmlpull.v1.XmlPullParserException) {
                error("This address is not a TV guide (XMLTV)")
            }
        }
        load(guide, wanted, fromPlaylist = true)
    }

    companion object {
        private const val PeekBytes = 4096

        /** The first line of [head] when it starts an M3U playlist, or null. */
        fun playlistHeader(head: ByteArray): String? {
            val text = String(head, Charsets.UTF_8).removePrefix("\uFEFF").trimStart()
            return if (text.startsWith("#EXTM3U", ignoreCase = true)) text.lineSequence().first().trim() else null
        }
    }
}
