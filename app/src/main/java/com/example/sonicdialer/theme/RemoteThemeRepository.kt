package com.example.sonicdialer.theme

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class RemoteThemeCatalogueItem(
  val id: String,
  val name: String,
  val version: Int,
  val author: String,
  val description: String,
  val config: SonicThemeConfig
)

data class RemoteThemeFetchResult(
  val items: List<RemoteThemeCatalogueItem>,
  val fromCache: Boolean,
  val message: String
)

class RemoteThemeRepository(private val context: Context) {

  private val cacheFile: File
    get() = File(context.filesDir, "remote_themes_cache.json")

  fun loadCachedCatalogue(): List<RemoteThemeCatalogueItem> {
    if (!cacheFile.exists()) return emptyList()
    return runCatching {
      parseManifestJson(cacheFile.readText())
    }.getOrDefault(emptyList())
  }

  suspend fun fetchCatalogue(manifestUrl: String): RemoteThemeFetchResult = withContext(Dispatchers.IO) {
    val cleanUrl = manifestUrl.trim()
    if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
      val cached = loadCachedCatalogue()
      return@withContext RemoteThemeFetchResult(
        items = cached,
        fromCache = true,
        message = if (cleanUrl.isEmpty()) {
          if (cached.isEmpty()) "Enter an HTTPS theme catalogue URL to fetch remote JSON themes."
          else "Loaded ${cached.size} cached theme(s)."
        } else {
          "Blocked non-HTTPS URL. Remote theme catalogues must use https://."
        }
      )
    }

    var connection: HttpURLConnection? = null
    try {
      connection = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 10_000
        readTimeout = 15_000
        setRequestProperty("Accept", "application/json")
        setRequestProperty("User-Agent", "SonicAIDialer/1.1")
      }
      val code = connection.responseCode
      if (code !in 200..299) {
        val cached = loadCachedCatalogue()
        return@withContext RemoteThemeFetchResult(
          items = cached,
          fromCache = true,
          message = "Remote catalogue HTTP $code. Showing ${cached.size} cached theme(s)."
        )
      }
      val body = connection.inputStream.bufferedReader().use { reader ->
        val sb = StringBuilder()
        val buf = CharArray(4096)
        var total = 0
        while (true) {
          val read = reader.read(buf)
          if (read <= 0) break
          total += read
          if (total > MAX_MANIFEST_BYTES) {
            throw IllegalStateException("Catalogue exceeds 128 KB limit.")
          }
          sb.append(buf, 0, read)
        }
        sb.toString()
      }
      val parsed = parseManifestJson(body)
      if (parsed.isEmpty()) {
        val cached = loadCachedCatalogue()
        return@withContext RemoteThemeFetchResult(
          items = cached,
          fromCache = true,
          message = "Remote JSON contained 0 valid themes."
        )
      }
      cacheFile.writeText(body)
      RemoteThemeFetchResult(
        items = parsed,
        fromCache = false,
        message = "Fetched ${parsed.size} theme(s) from remote catalogue."
      )
    } catch (e: Exception) {
      val cached = loadCachedCatalogue()
      RemoteThemeFetchResult(
        items = cached,
        fromCache = true,
        message = "Offline or network error (${e.message ?: "unavailable"}). Using ${cached.size} cached theme(s)."
      )
    } finally {
      connection?.disconnect()
    }
  }

  companion object {
    private const val MAX_MANIFEST_BYTES = 131_072

    fun parseManifestJson(rawJson: String): List<RemoteThemeCatalogueItem> {
      if (rawJson.isBlank() || rawJson.length > MAX_MANIFEST_BYTES) return emptyList()
      val trimmed = rawJson.trim()
      val array: JSONArray = when {
        trimmed.startsWith("[") -> JSONArray(trimmed)
        trimmed.startsWith("{") -> {
          val obj = JSONObject(trimmed)
          obj.optJSONArray("themes") ?: obj.optJSONArray("catalogue") ?: JSONArray()
        }
        else -> return emptyList()
      }

      val results = ArrayList<RemoteThemeCatalogueItem>(array.length())
      for (i in 0 until array.length()) {
        val entry = array.optJSONObject(i) ?: continue
        val configObj = entry.optJSONObject("config") ?: entry
        val parsed = ThemeJsonSerializer.fromJson(configObj.toString()).getOrNull() ?: continue
        val version = entry.optInt("version", parsed.version).coerceAtLeast(1)
        val author = entry.optString("author", "Community").trim().take(32).ifBlank { "Community" }
        val desc = entry.optString("description", "").trim().take(120)
        val cleanConfig = parsed.copy(
          isBuiltIn = false,
          version = version,
          sourceLabel = "Remote: $author".take(32)
        )
        results.add(
          RemoteThemeCatalogueItem(
            id = cleanConfig.id,
            name = cleanConfig.name,
            version = version,
            author = author,
            description = desc,
            config = cleanConfig
          )
        )
      }
      return results
    }
  }
}
