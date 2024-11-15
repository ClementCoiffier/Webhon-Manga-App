package com.example.webhon

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder

// ===== Modèles de données (mappés sur l'API Jikan v4) =====

data class Manga(
    @SerializedName("mal_id") val malId: Int = 0,
    val title: String? = null,
    val images: Images? = null,
    val score: Double? = null,
    val synopsis: String? = null,
    val authors: List<Author>? = null,
    val type: String? = null,
    val status: String? = null,
    val chapters: Int? = null,
    val volumes: Int? = null
) {
    // URL de la couverture (format JPG)
    val imageUrl: String?
        get() = images?.jpg?.imageUrl
}

data class Images(val jpg: ImageUrls? = null)

data class ImageUrls(
    @SerializedName("image_url") val imageUrl: String? = null,
    @SerializedName("large_image_url") val largeImageUrl: String? = null
)

data class Author(val name: String? = null)

// Enveloppes de réponse Jikan
data class JikanListResponse(val data: List<Manga>? = null)
data class JikanSingleResponse(val data: Manga? = null)

// ===== Service d'accès à l'API Jikan =====

object MangaApiService {

    private val client = OkHttpClient()
    private val gson = Gson()
    private const val BASE_URL = "https://api.jikan.moe/v4"

    /** Les mangas les mieux notés. */
    suspend fun getTopManga(): List<Manga> =
        requestList("$BASE_URL/top/manga?sfw=true")

    /** Recherche de mangas par mot-clé. */
    suspend fun searchManga(query: String): List<Manga> {
        val q = URLEncoder.encode(query, "UTF-8")
        return requestList("$BASE_URL/manga?q=$q&sfw=true&limit=24")
    }

    /** Détail d'un manga par son identifiant MyAnimeList. */
    suspend fun getMangaById(id: Int): Manga? = withContext(Dispatchers.IO) {
        val request = Request.Builder().url("$BASE_URL/manga/$id").build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@withContext null
            val body = response.body?.string() ?: return@withContext null
            gson.fromJson(body, JikanSingleResponse::class.java).data
        }
    }

    // Appel générique renvoyant une liste de mangas
    private suspend fun requestList(url: String): List<Manga> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                val body = response.body?.string() ?: return@withContext emptyList()
                gson.fromJson(body, JikanListResponse::class.java).data ?: emptyList()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
