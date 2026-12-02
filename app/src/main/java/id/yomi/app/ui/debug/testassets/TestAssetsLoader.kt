package id.yomi.app.ui.debug.testassets

import android.content.Context
import java.io.FileNotFoundException
import java.io.IOException
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Membaca testassets/index.json dari assets APK. Khusus APK UI (data uji), bukan bagian kontrak.
 * Pakai org.json bawaan Android, jadi tidak ada dependensi tambahan.
 */
object TestAssetsLoader {
    const val ROOT = "testassets"
    const val INDEX_PATH = "$ROOT/index.json"

    /** Dipanggil di thread latar (Dispatchers.IO). */
    fun load(context: Context): TestAssetsUiState {
        val text = try {
            context.assets.open(INDEX_PATH).bufferedReader().use { it.readText() }
        } catch (e: FileNotFoundException) {
            return TestAssetsUiState(error = TestAssetsError.NotDownloaded)
        } catch (e: IOException) {
            return TestAssetsUiState(error = TestAssetsError.Unreadable(e.message ?: e.javaClass.simpleName))
        }
        return try {
            TestAssetsUiState(index = parse(text))
        } catch (e: JSONException) {
            TestAssetsUiState(error = TestAssetsError.Unreadable(e.message ?: "JSON tidak valid"))
        }
    }

    internal fun parse(text: String): TestAssetIndex {
        val root = JSONObject(text)
        return TestAssetIndex(
            generatedAt = root.optString("generatedAt", ""),
            posters = root.getJSONArray("posters").objects().map { it.toPoster() },
            videos = root.getJSONArray("videos").objects().map { it.toVideo() },
            series = root.getJSONArray("series").objects().map { it.toSeries() },
        )
    }

    private fun JSONArray.objects(): List<JSONObject> = List(length()) { getJSONObject(it) }

    private fun JSONArray.strings(): List<String> = List(length()) { getString(it) }

    private fun JSONObject.textOrNull(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }

    private fun JSONObject.toPoster() = TestPoster(
        id = getString("id"),
        title = optString("title", ""),
        assetPath = textOrNull("file"),
        sizeBytes = optLong("sizeBytes", 0L),
        status = AssetStatus.fromIndex(textOrNull("status")),
        note = textOrNull("note"),
    )

    private fun JSONObject.toVideo() = TestVideo(
        id = getString("id"),
        label = optString("label", ""),
        kind = TestVideoKind.fromIndex(textOrNull("kind")),
        url = optString("url", ""),
        assetPath = textOrNull("file"),
        sizeBytes = optLong("sizeBytes", 0L),
        status = AssetStatus.fromIndex(textOrNull("status")),
        note = textOrNull("note"),
    )

    private fun JSONObject.toSeries(): TestSeries {
        val demo = optJSONObject("demo")
        return TestSeries(
            id = getString("id"),
            title = optString("title", ""),
            posterId = optString("posterId", ""),
            description = optString("description", ""),
            genres = optJSONArray("genres")?.strings() ?: emptyList(),
            status = optString("status", "UNKNOWN"),
            languageTag = textOrNull("languageTag"),
            languageLabel = textOrNull("languageLabel"),
            episodeCount = optInt("episodes", 0),
            isFavorite = demo?.optBoolean("favorite", false) ?: false,
            watchedEpisodes = demo?.optInt("watched", 0) ?: 0,
            newEpisodeCount = demo?.optInt("newEpisodes", 0) ?: 0,
            downloadedEpisodes = demo?.optInt("downloaded", 0) ?: 0,
        )
    }
}
