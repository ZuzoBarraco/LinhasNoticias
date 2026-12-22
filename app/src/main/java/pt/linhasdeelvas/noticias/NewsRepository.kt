package pt.linhasdeelvas.noticias

import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

object NewsRepository {
    private const val API = "https://linhasdeelvas.pt/wp-json/wp/v2/posts?per_page=30&_embed"

    fun fetchLatest(): List<Article> {
        val connection = (URL(API).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 20000
            setRequestProperty("User-Agent", "LinhasDeElvasAndroid/1.0")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONArray(body)
            return (0 until json.length()).mapNotNull { i ->
                val item = json.optJSONObject(i) ?: return@mapNotNull null
                val title = item.optJSONObject("title")?.optString("rendered").orEmpty()
                    .replace(Regex("<[^>]*>"), "").replace("&amp;", "&")
                    .replace("&#8217;", "’").replace("&quot;", "\"")
                val excerpt = item.optJSONObject("excerpt")?.optString("rendered").orEmpty()
                    .replace(Regex("<[^>]*>"), " ").replace("&nbsp;", " ")
                    .replace("&amp;", "&").replace(Regex("\\s+"), " ").trim()
                val embedded = item.optJSONObject("_embedded")
                val media = embedded?.optJSONArray("wp:featuredmedia")?.optJSONObject(0)
                val image = media?.optString("source_url").orEmpty()
                Article(
                    id = item.optInt("id"),
                    title = title,
                    excerpt = excerpt,
                    url = item.optString("link"),
                    date = item.optString("date"),
                    imageUrl = image
                )
            }.filter { it.id > 0 && it.title.isNotBlank() }
        } finally {
            connection.disconnect()
        }
    }
}
