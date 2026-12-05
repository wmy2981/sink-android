package cool.sink.mobile.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cool.sink.mobile.ui.LocalSettings
import cool.sink.mobile.util.faviconUrlForHost
import cool.sink.mobile.util.hostOfLink
import cool.sink.mobile.util.resolveAssetUrl
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.Request

object FaviconLoader {
    private const val FAVICON_SIZE = 96
    private const val NEGATIVE_TTL_MS = 10L * 60L * 1000L
    private const val DISK_CACHE_BYTES = 10L * 1024L * 1024L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val bitmapCache = object : LruCache<String, ImageBitmap>(128) {}
    private val negativeCache = ConcurrentHashMap<String, Long>()
    private val inFlight = ConcurrentHashMap<String, CompletableDeferred<ImageBitmap?>>()
    private val semaphore = Semaphore(4)

    @Volatile
    private var client: OkHttpClient? = null

    fun init(context: Context) {
        if (client != null) return
        synchronized(this) {
            if (client != null) return
            val cacheDir = File(context.applicationContext.cacheDir, "favicons")
            client = OkHttpClient.Builder()
                .cache(Cache(cacheDir, DISK_CACHE_BYTES))
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(5, TimeUnit.SECONDS)
                .followRedirects(true)
                .build()
        }
    }

    fun cached(url: String): ImageBitmap? = bitmapCache.get(url)

    suspend fun load(url: String): ImageBitmap? {
        bitmapCache.get(url)?.let { return it }
        val failedAt = negativeCache[url]
        if (failedAt != null && System.currentTimeMillis() - failedAt < NEGATIVE_TTL_MS) {
            return null
        }

        val deferred = inFlight.computeIfAbsent(url) { key ->
            val result = CompletableDeferred<ImageBitmap?>()
            scope.launch {
                val loaded = try {
                    semaphore.withPermit { fetchAndDecode(key) }
                } finally {
                    inFlight.remove(key)
                }
                if (loaded != null) {
                    negativeCache.remove(key)
                    bitmapCache.put(key, loaded)
                } else {
                    negativeCache[key] = System.currentTimeMillis()
                }
                result.complete(loaded)
            }
            result
        }
        return deferred.await()
    }

    fun clearCache() {
        bitmapCache.evictAll()
        negativeCache.clear()
        runCatching { client?.cache?.evictAll() }
    }

    private fun fetchAndDecode(url: String): ImageBitmap? = runCatching {
        val activeClient = client ?: OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
            .also { client = it }

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Sink-for-Android")
            .build()

        val bytes = activeClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@runCatching null
            response.body?.bytes()
        } ?: return@runCatching null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, FAVICON_SIZE)
        }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return@runCatching null
        val scaled = if (decoded.width > FAVICON_SIZE || decoded.height > FAVICON_SIZE) {
            Bitmap.createScaledBitmap(decoded, FAVICON_SIZE, FAVICON_SIZE, true)
        } else {
            decoded
        }
        scaled.asImageBitmap()
    }.getOrNull()

    private fun sampleSizeFor(width: Int, height: Int, target: Int): Int {
        if (width <= 0 || height <= 0) return 1
        var sample = 1
        while (width / (sample * 2) >= target && height / (sample * 2) >= target) {
            sample *= 2
        }
        return sample
    }
}

fun clearFaviconCache() {
    FaviconLoader.clearCache()
}

/**
 * Circular site icon for a link, preferring any per-link custom favicon and falling back
 * to `favicon.domain.pizza` (matching the upstream Sink v0.3.2+ web dashboard).
 * The local bolt is shown while loading and smoothly crossfades when the icon loads.
 */
@Composable
fun LinkFavicon(
    url: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    customFavicon: String? = null,
) {
    val settings = LocalSettings.current
    val showFavicons = settings.showFavicons
    val baseUrl = settings.baseUrl
    val faviconUrl = remember(url, customFavicon, showFavicons, baseUrl) {
        if (!showFavicons) {
            null
        } else {
            val custom = customFavicon?.trim()?.takeIf { it.isNotEmpty() }
            if (custom != null) {
                resolveAssetUrl(baseUrl, custom)
            } else {
                hostOfLink(url)?.let(::faviconUrlForHost)
            }
        }
    }
    val bitmap by produceState<ImageBitmap?>(
        initialValue = faviconUrl?.let { FaviconLoader.cached(it) },
        key1 = faviconUrl,
    ) {
        value = if (faviconUrl == null) null else FaviconLoader.load(faviconUrl)
    }

    Crossfade(
        targetState = bitmap,
        animationSpec = tween(220),
        modifier = modifier.size(size),
        label = "link-favicon",
    ) { current ->
        if (current == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(size * 0.55f),
                )
            }
        } else {
            Image(
                bitmap = current,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentScale = ContentScale.Crop,
            )
        }
    }
}
