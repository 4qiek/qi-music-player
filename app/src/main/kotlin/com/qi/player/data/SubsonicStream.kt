package com.qi.player.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale
import java.util.Random

/** Navidrome / Subsonic 登录会话。只持久化派生 token 与 salt，不保存密码。 */
data class StreamSession(
    val server: String,
    val username: String,
    val salt: String,
    val token: String,
)

data class StreamPlaylist(
    val id: String,
    val name: String,
    val songCount: Int,
    val coverUrl: String?,
)

private class StreamSessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("qi_stream_session", Context.MODE_PRIVATE)

    fun load(): StreamSession? {
        val server = prefs.getString("server", null) ?: return null
        val username = prefs.getString("username", null) ?: return null
        val salt = prefs.getString("salt", null) ?: return null
        val token = prefs.getString("token", null) ?: return null
        return StreamSession(server, username, salt, token)
    }

    fun save(value: StreamSession) {
        prefs.edit().putString("server", value.server).putString("username", value.username)
            .putString("salt", value.salt).putString("token", value.token).apply()
    }

    fun clear() { prefs.edit().clear().apply() }
}

/**
 * Subsonic 标准 REST 客户端（Navidrome 原生兼容）。所有请求使用 token 认证。
 * 使用 HttpURLConnection，无第三方库，便于审计和不引入庞大依赖。
 */
class SubsonicClient(private val session: StreamSession) {
    private fun query(params: Map<String, String>): String = params.entries.joinToString("&") { (k, v) ->
        "${encode(k)}=${encode(v)}"
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun authParams() = mapOf(
        "u" to session.username,
        "t" to session.token,
        "s" to session.salt,
        "v" to "1.16.1",
        "c" to "qi",
        "f" to "json",
    )

    fun streamUrl(songId: String): String =
        "${session.server}/rest/stream?${query(authParams() + ("id" to songId))}"

    fun coverUrl(coverId: String?): String? = coverId?.takeIf { it.isNotBlank() }?.let {
        "${session.server}/rest/getCoverArt?${query(authParams() + ("id" to it))}"
    }

    private fun request(path: String, params: Map<String, String> = emptyMap()): JSONObject {
        val url = URL("${session.server}/rest/$path?${query(authParams() + params)}")
        val connection = url.openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 12_000
            connection.readTimeout = 25_000
            connection.setRequestProperty("Accept", "application/json")
            val code = connection.responseCode
            val body = (if (code in 200..299) connection.inputStream else connection.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw IllegalStateException("服务器返回 HTTP $code，请检查地址与服务状态")
            val root = JSONObject(body).optJSONObject("subsonic-response")
                ?: throw IllegalStateException("返回内容不是 Subsonic / Navidrome 格式")
            if (root.optString("status") != "ok") {
                val err = root.optJSONObject("error")
                throw IllegalStateException(err?.optString("message")?.takeIf { it.isNotBlank() } ?: "登录失败或接口不可用")
            }
            root
        } catch (e: IllegalStateException) {
            throw e
        } catch (e: Exception) {
            throw IllegalStateException("无法连接服务器：${e.message ?: "网络错误"}", e)
        } finally {
            connection.disconnect()
        }
    }

    private fun parseSong(obj: JSONObject): Song? {
        val id = obj.optString("id")
        if (id.isBlank()) return null
        val suffix = obj.optString("suffix", "mp3").lowercase(Locale.ROOT)
        val mime = when (suffix) {
            "flac" -> "audio/flac"; "wav" -> "audio/wav"; "m4a", "mp4", "aac" -> "audio/mp4"
            "ogg", "opus" -> "audio/ogg"; else -> "audio/mpeg"
        }
        val durationSec = obj.optLong("duration", 0L)
        return Song(
            id = id.hashCode().toLong(),
            uri = streamUrl(id),
            title = obj.optString("title", "未知曲目"),
            artist = obj.optString("artist", ""),
            album = obj.optString("album", ""),
            albumId = 0L,
            durationMs = durationSec * 1_000L,
            folder = obj.optString("path", "").substringBeforeLast('/', ""),
            mimeType = mime,
            bitrate = obj.optInt("bitRate", 0) * 1_000,
            artworkUri = coverUrl(obj.optString("coverArt", "")),
            remoteId = id,
        )
    }

    private fun JSONArray?.parseSongs(): List<Song> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { i -> optJSONObject(i)?.let(::parseSong) }
    }

    private suspend fun fetchAllSongs(): List<Song> = withContext(Dispatchers.IO) {
        // search3 空查询在 Navidrome / 新版 Subsonic 可一次拿到完整曲库。
        val result = request("search3", mapOf("query" to "", "songCount" to "5000", "artistCount" to "0", "albumCount" to "0"))
        val direct = result.optJSONObject("searchResult2")?.optJSONArray("song").parseSongs()
        if (direct.isNotEmpty()) return@withContext direct

        // 老版 Subsonic 不支持空查询时，按专辑补齐。
        val albumsRoot = request("getAlbumList2", mapOf("type" to "alphabetical", "size" to "1000", "offset" to "0"))
        val albums = albumsRoot.optJSONObject("albumList2")?.optJSONArray("album") ?: JSONArray()
        val byId = LinkedHashMap<String, Song>()
        val limit = albums.length().coerceAtMost(1_000)
        for (i in 0 until limit) {
            val albumId = albums.optJSONObject(i)?.optString("id").orEmpty()
            if (albumId.isBlank()) continue
            val detail = request("getAlbum", mapOf("id" to albumId))
            detail.optJSONObject("album")?.optJSONArray("song").parseSongs().forEach { byId[it.uri] = it }
        }
        byId.values.toList()
    }

    suspend fun songs(): List<Song> = fetchAllSongs().sortedWith(compareBy({ it.title.lowercase(Locale.ROOT) }, { it.artist }))

    suspend fun playlists(): List<StreamPlaylist> = withContext(Dispatchers.IO) {
        val arr = request("getPlaylists").optJSONObject("playlists")?.optJSONArray("playlist") ?: JSONArray()
        (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = obj.optString("id")
            if (id.isBlank()) null else StreamPlaylist(id, obj.optString("name", "歌单"), obj.optInt("songCount", 0), coverUrl(obj.optString("coverArt", "")))
        }
    }

    suspend fun playlistSongs(id: String): List<Song> = withContext(Dispatchers.IO) {
        request("getPlaylist", mapOf("id" to id)).optJSONObject("playlist")?.optJSONArray("entry").parseSongs()
    }

    suspend fun lyrics(artist: String, title: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val obj = request("getLyrics", mapOf("artist" to artist, "title" to title)).optJSONObject("lyrics")
            obj?.optString("value", obj.optString("text", ""))?.trim()?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    companion object {
        private fun md5(value: String): String = MessageDigest.getInstance("MD5").digest(value.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

        suspend fun login(serverRaw: String, username: String, password: String): StreamSession = withContext(Dispatchers.IO) {
            val cleanServer = serverRaw.trim().trimEnd('/').removeSuffix("/rest").trimEnd('/')
            if (!cleanServer.startsWith("http://") && !cleanServer.startsWith("https://")) {
                throw IllegalArgumentException("服务器地址需以 http:// 或 https:// 开头")
            }
            if (username.isBlank() || password.isEmpty()) throw IllegalArgumentException("请输入用户名和密码")
            val salt = buildString {
                val alphabet = "0123456789abcdef"
                val random = Random()
                repeat(16) { append(alphabet[random.nextInt(alphabet.length)]) }
            }
            val session = StreamSession(cleanServer, username.trim(), salt, md5(password + salt))
            SubsonicClient(session).request("ping")
            session
        }
    }
}

class OnlineLibraryRepository(context: Context) {
    private val store = StreamSessionStore(context)

    fun session(): StreamSession? = store.load()

    suspend fun login(server: String, username: String, password: String): StreamSession {
        val session = SubsonicClient.login(server, username, password)
        store.save(session)
        return session
    }

    fun logout() = store.clear()

    suspend fun songs(session: StreamSession) = SubsonicClient(session).songs()
    suspend fun playlists(session: StreamSession) = SubsonicClient(session).playlists()
    suspend fun playlistSongs(session: StreamSession, id: String) = SubsonicClient(session).playlistSongs(id)
    suspend fun lyrics(session: StreamSession, artist: String, title: String) = SubsonicClient(session).lyrics(artist, title)
}
