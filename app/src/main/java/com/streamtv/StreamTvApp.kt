package com.streamtv

import android.app.Application
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import android.os.SystemClock
import com.streamtv.data.BlockedPictures
import com.streamtv.data.LogoIndex
import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.ByteString.Companion.toByteString

class StreamTvApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Coil.setImageLoader(
            ImageLoader.Builder(this)
                .diskCache {
                    DiskCache.Builder()
                        .directory(cacheDir.resolve("channel_logos"))
                        .maxSizeBytes(64L * 1024 * 1024)
                        .build()
                }
                // Decoded pictures kept in memory: an eighth of what the app may use. The library's
                // own share (a quarter) grew with the larger memory a big playlist needs.
                .memoryCache { MemoryCache.Builder(this).maxSizePercent(0.125).build() }
                .crossfade(true)
                // SVG logos, such as a pasted link to a channel's own site, draw like any other picture.
                .components { add(coil.decode.SvgDecoder.Factory()) }
                // Wikimedia refuses pictures asked for without a name: logos found by "Search logo".
                .okHttpClient {
                    plain.newBuilder().addInterceptor { chain ->
                        val request = chain.request()
                        val host = request.url.host
                        if (host.endsWith("wikimedia.org") || host.endsWith("wikipedia.org")) {
                            chain.proceed(request.newBuilder().header("User-Agent", com.streamtv.data.LogoSearch.UserAgent).build())
                        } else if (host == "imgur.com" || host.endsWith(".imgur.com")) fromImgur(chain)
                        else chain.proceed(request)
                    }.build()
                }
                .build()
        )
    }

    private val plain by lazy { okhttp3.OkHttpClient() }
    private val blocked by lazy {
        val saved = getSharedPreferences("blocked_pictures", MODE_PRIVATE)
        BlockedPictures(saved.getStringSet("prints", null).orEmpty()) { print ->
            saved.edit().putStringSet("prints", saved.getStringSet("prints", null).orEmpty() + print).apply()
        }
    }

    /**
     * A logo from Imgur; where Imgur is blocked, the channel's logo from another place, or none: the tile then shows the
     * channel's name. Nothing of the block is kept on the device, so the logos come back with it gone.
     */
    private fun fromImgur(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val address = request.url.toString()
        fun instead(): Response {
            val other = LogoIndex.elsewhere(address) ?: throw IOException("Imgur is blocked here")
            return chain.proceed(request.newBuilder().url(other).header("User-Agent", com.streamtv.data.LogoSearch.UserAgent).build())
        }
        if (blocked.resting(SystemClock.elapsedRealtime())) return instead()
        val response = chain.proceed(request)
        val body = response.body
        // The picture sent instead is a small one; a big logo is not held in memory to look at it.
        if (!response.isSuccessful || body == null || body.contentLength() > 512 * 1024) return response
        val type = body.contentType()
        val bytes = body.bytes()
        val isBlocked = blocked.isBlocked(address, printOf(bytes), SystemClock.elapsedRealtime()) {
            // Before the index has come (the very first start): one fixed logo.
            (LogoIndex.anyOnImgur(not = address) ?: FixedLogo.takeIf { it != address })?.let { control ->
                runCatching {
                    val call = plain.newCall(Request.Builder().url(control).build())
                    call.timeout().timeout(5, TimeUnit.SECONDS)
                    call.execute().use { answer -> if (answer.isSuccessful) answer.body?.bytes()?.let(::printOf) else null }
                }.getOrNull()
            }
        }
        return if (isBlocked) instead() else response.newBuilder().body(bytes.toResponseBody(type)).build()
    }

    private val FixedLogo = "https://i.imgur.com/GzI3RC4.png"

    private fun printOf(bytes: ByteArray): String = "${bytes.size}:${bytes.toByteString().md5().hex()}"
}
