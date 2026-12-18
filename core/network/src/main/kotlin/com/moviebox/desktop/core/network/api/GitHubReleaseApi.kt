package com.moviebox.desktop.core.network.api

import com.moviebox.desktop.core.model.AppReleaseInfo
import com.moviebox.desktop.core.model.AppVersion
import com.moviebox.desktop.core.network.NetworkResult
import com.moviebox.desktop.core.network.safeApiCall
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("published_at") val publishedAt: String? = null,
    val assets: List<GitHubAssetDto> = emptyList()
)

@Serializable
private data class GitHubAssetDto(
    val name: String = "",
    val size: Long = 0L,
    @SerialName("browser_download_url") val browserDownloadUrl: String = ""
)

class GitHubReleaseApi(private val client: HttpClient) {

    suspend fun latestRelease(): NetworkResult<AppReleaseInfo> {
        val url = "https://api.github.com/repos/${AppVersion.GITHUB_OWNER}/${AppVersion.GITHUB_REPO}/releases/latest"
        return when (
            val res = safeApiCall<GitHubReleaseDto> {
                client.get(url) {
                    header("Accept", "application/vnd.github+json")
                    header("User-Agent", "MovieboxPC/${AppVersion.NAME}")
                }
            }
        ) {
            is NetworkResult.Failure -> res
            is NetworkResult.Success -> {
                val dto = res.data
                val exeAsset = dto.assets.firstOrNull { it.name.endsWith(".exe", ignoreCase = true) }
                NetworkResult.Success(
                    AppReleaseInfo(
                        tagName = dto.tagName,
                        versionName = dto.tagName.removePrefix("v"),
                        releaseNotes = dto.body,
                        htmlUrl = dto.htmlUrl,
                        installerUrl = exeAsset?.browserDownloadUrl,
                        installerSizeBytes = exeAsset?.size,
                        publishedAt = dto.publishedAt
                    )
                )
            }
        }
    }
}
