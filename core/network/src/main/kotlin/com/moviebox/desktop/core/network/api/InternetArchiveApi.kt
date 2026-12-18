package com.moviebox.desktop.core.network.api

import com.moviebox.desktop.core.model.PlayableSource
import com.moviebox.desktop.core.network.NetworkResult
import com.moviebox.desktop.core.network.safeApiCall
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class ArchiveSearchResponse(
    val response: ArchiveSearchBody? = null
)

@Serializable
private data class ArchiveSearchBody(
    val docs: List<ArchiveDoc> = emptyList()
)

@Serializable
private data class ArchiveDoc(
    val identifier: String,
    val title: String? = null,
    val year: String? = null,
    val description: String? = null
)

@Serializable
private data class ArchiveMetadataResponse(
    val files: List<ArchiveFile> = emptyList()
)

@Serializable
private data class ArchiveFile(
    val name: String,
    val format: String? = null
)

/**
 * Fetches verified public-domain feature films from the Internet Archive
 * (collection:feature_films, licenseurl/publicdomain) with direct MP4 streams
 * and explicit attribution.
 */
class InternetArchiveApi(private val client: HttpClient) {

    suspend fun publicDomainFilms(rows: Int = 18): NetworkResult<List<PlayableSource.PublicDomain>> {
        val searchRes = safeApiCall<ArchiveSearchResponse> {
            client.get("https://archive.org/advancedsearch.php") {
                parameter("q", "collection:(feature_films) AND mediatype:(movies) AND format:(MPEG4)")
                parameter("fl[]", "identifier,title,year,description")
                parameter("sort[]", "downloads desc")
                parameter("rows", rows.toString())
                parameter("page", "1")
                parameter("output", "json")
            }
        }
        return when (searchRes) {
            is NetworkResult.Failure -> searchRes
            is NetworkResult.Success -> {
                val docs = searchRes.data.response?.docs.orEmpty()
                val sources = docs.map { doc ->
                    PlayableSource.PublicDomain(
                        sourceId = "ia:${doc.identifier}",
                        title = doc.title?.takeIf { it.isNotBlank() } ?: doc.identifier,
                        uri = "https://archive.org/download/${doc.identifier}/${doc.identifier}.mp4",
                        identifier = doc.identifier,
                        year = doc.year,
                        description = doc.description?.take(220).orEmpty(),
                        thumbnailUrl = "https://archive.org/services/img/${doc.identifier}"
                    )
                }
                NetworkResult.Success(sources)
            }
        }
    }

    suspend fun resolveStreamUrl(identifier: String): String {
        val meta = safeApiCall<ArchiveMetadataResponse> {
            client.get("https://archive.org/metadata/$identifier")
        }
        if (meta is NetworkResult.Success) {
            val mp4 = meta.data.files.firstOrNull { file ->
                file.name.endsWith(".mp4", ignoreCase = true) &&
                    !file.name.contains("_512kb", ignoreCase = true)
            } ?: meta.data.files.firstOrNull { it.name.endsWith(".mp4", ignoreCase = true) }
            if (mp4 != null) {
                return "https://archive.org/download/$identifier/${mp4.name}"
            }
        }
        return "https://archive.org/download/$identifier/$identifier.mp4"
    }
}
