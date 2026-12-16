package com.gamelauncher.hub.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.gamelauncher.hub.Catalog
import com.gamelauncher.hub.Game
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import org.json.JSONArray

class LauncherRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
    private val assets = context.assets

    private val thumbCache = object : LruCache<String, ImageBitmap>(
        (Runtime.getRuntime().maxMemory() / 10L).coerceAtMost(32L * 1024L * 1024L).toInt()
    ) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            return value.width * value.height * 4
        }
    }

    suspend fun loadCatalog(): List<Game> = withContext(Dispatchers.IO) {
        Catalog.load(assets)
    }

    suspend fun loadThumbnail(game: Game): ImageBitmap? = withContext(Dispatchers.IO) {
        thumbCache.get(game.id)?.let { return@withContext it }
        val thumbPath = game.thumb ?: return@withContext null
        try {
            assets.open(thumbPath).use { stream ->
                val bmp = BitmapFactory.decodeStream(stream)
                if (bmp != null) {
                    val img = bmp.asImageBitmap()
                    thumbCache.put(game.id, img)
                    return@withContext img
                }
            }
        } catch (_: Exception) {
        }
        null
    }

    fun getFavorites(): Set<String> {
        return prefs.getStringSet(KEY_FAVORITES, emptySet())?.toSet() ?: emptySet()
    }

    fun toggleFavorite(gameId: String): Set<String> {
        val updated = getFavorites().toMutableSet()
        if (!updated.add(gameId)) {
            updated.remove(gameId)
        }
        prefs.edit().putStringSet(KEY_FAVORITES, updated).apply()
        return updated
    }

    fun getRecentGameIds(): List<String> {
        return readJsonList(KEY_RECENT)
    }

    fun recordPlayedGame(gameId: String): List<String> {
        val list = getRecentGameIds().toMutableList()
        list.remove(gameId)
        list.add(0, gameId)
        val trimmed = list.take(10)
        writeJsonList(KEY_RECENT, trimmed)
        return trimmed
    }

    fun getRecentWebUrls(): List<String> {
        return readJsonList(KEY_WEB_URLS)
    }

    fun recordWebUrl(url: String): List<String> {
        val list = getRecentWebUrls().toMutableList()
        list.remove(url)
        list.add(0, url)
        val trimmed = list.take(6)
        writeJsonList(KEY_WEB_URLS, trimmed)
        return trimmed
    }

    fun observeNetworkStatus(): Flow<Boolean> = callbackFlow {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm == null) {
            trySend(false)
            close()
            return@callbackFlow
        }

        fun checkOnline(): Boolean {
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }

        // Fall back to NET_CAPABILITY_INTERNET if validation is still pending on emulator
        fun checkHasInternet(): Boolean {
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }

        trySend(checkOnline() || checkHasInternet())

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(true)
            }

            override fun onLost(network: Network) {
                trySend(checkHasInternet())
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                val ok = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                trySend(ok)
            }
        }

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        try {
            cm.registerNetworkCallback(request, callback)
        } catch (_: Exception) {
            trySend(checkHasInternet())
        }

        awaitClose {
            try {
                cm.unregisterNetworkCallback(callback)
            } catch (_: Exception) {
            }
        }
    }.distinctUntilChanged()

    private fun readJsonList(key: String): List<String> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { idx -> arr.getString(idx) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeJsonList(key: String, values: List<String>) {
        val arr = JSONArray()
        values.forEach { arr.put(it) }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    companion object {
        private const val KEY_FAVORITES = "favorite_ids"
        private const val KEY_RECENT = "recent_ids"
        private const val KEY_WEB_URLS = "recent_web_urls"
    }
}
