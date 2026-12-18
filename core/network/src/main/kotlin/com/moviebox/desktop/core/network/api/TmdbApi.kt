package com.moviebox.desktop.core.network.api

import com.moviebox.desktop.core.model.CastMember
import com.moviebox.desktop.core.model.Episode
import com.moviebox.desktop.core.model.MediaDetails
import com.moviebox.desktop.core.model.MediaItem
import com.moviebox.desktop.core.model.MediaType
import com.moviebox.desktop.core.model.PaginatedResult
import com.moviebox.desktop.core.model.Season
import com.moviebox.desktop.core.network.NetworkError
import com.moviebox.desktop.core.network.NetworkResult
import com.moviebox.desktop.core.network.TmdbCredentialProvider
import com.moviebox.desktop.core.network.safeApiCall
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import java.time.LocalDate

object TmdbImageUrls {
    const val POSTER_W500 = "https://image.tmdb.org/t/p/w500"
    const val BACKDROP_W780 = "https://image.tmdb.org/t/p/w780"
    const val BACKDROP_ORIGINAL = "https://image.tmdb.org/t/p/original"
    const val PROFILE_W185 = "https://image.tmdb.org/t/p/w185"

    fun poster(path: String?): String? = path?.let { POSTER_W500 + it }
    fun backdrop(path: String?): String? = path?.let { BACKDROP_W780 + it }
    fun backdropOriginal(path: String?): String? = path?.let { BACKDROP_ORIGINAL + it }
    fun profile(path: String?): String? = path?.let { PROFILE_W185 + it }
}

class TmdbApi(
    private val client: HttpClient,
    private val credentials: TmdbCredentialProvider
) {
    private val baseUrl = "https://api.themoviedb.org/3"

    private suspend inline fun <reified T> get(
        path: String,
        params: Map<String, String> = emptyMap()
    ): NetworkResult<T> {
        val key = credentials.apiKey()
        if (key.isBlank()) return NetworkResult.Failure(NetworkError.Unauthorized)
        return safeApiCall {
            client.get("$baseUrl$path") {
                parameter("api_key", key)
                parameter("language", "en-US")
                params.forEach { (k, v) -> parameter(k, v) }
            }
        }
    }

    suspend fun trending(type: String = "all", window: String = "day", page: Int = 1): NetworkResult<PaginatedResult<MediaItem>> =
        get<TmdbPagedDto>("/trending/$type/$window", mapOf("page" to page.toString()))
            .map { it.toDomain(if (type == "all") null else MediaType.fromApi(type)) }

    suspend fun popularMovies(page: Int = 1): NetworkResult<PaginatedResult<MediaItem>> =
        get<TmdbPagedDto>("/movie/popular", mapOf("page" to page.toString()))
            .map { it.toDomain(MediaType.MOVIE) }

    suspend fun topRatedMovies(page: Int = 1): NetworkResult<PaginatedResult<MediaItem>> =
        get<TmdbPagedDto>("/movie/top_rated", mapOf("page" to page.toString()))
            .map { it.toDomain(MediaType.MOVIE) }

    suspend fun upcomingMovies(page: Int = 1): NetworkResult<PaginatedResult<MediaItem>> {
        val today = LocalDate.now().toString()
        val tomorrow = LocalDate.now().plusDays(1).toString()
        return get<TmdbPagedDto>(
            "/discover/movie",
            mapOf(
                "primary_release_date.gte" to tomorrow,
                "sort_by" to "popularity.desc",
                "page" to page.toString()
            )
        ).map { dto ->
            val domain = dto.toDomain(MediaType.MOVIE)
            domain.copy(items = domain.items.filter { item ->
                val d = item.releaseDate
                d != null && d > today
            })
        }
    }

    suspend fun popularTv(page: Int = 1): NetworkResult<PaginatedResult<MediaItem>> =
        get<TmdbPagedDto>("/tv/popular", mapOf("page" to page.toString()))
            .map { it.toDomain(MediaType.TV) }

    suspend fun topRatedTv(page: Int = 1): NetworkResult<PaginatedResult<MediaItem>> =
        get<TmdbPagedDto>("/tv/top_rated", mapOf("page" to page.toString()))
            .map { it.toDomain(MediaType.TV) }

    suspend fun discover(
        type: MediaType,
        genreId: Int? = null,
        year: Int? = null,
        minRating: Double? = null,
        originalLanguage: String? = null,
        sortBy: String = "popularity.desc",
        page: Int = 1
    ): NetworkResult<PaginatedResult<MediaItem>> {
        val params = buildMap {
            put("sort_by", sortBy)
            put("page", page.toString())
            if (genreId != null) put("with_genres", genreId.toString())
            if (year != null) {
                if (type == MediaType.MOVIE) put("primary_release_year", year.toString())
                else put("first_air_date_year", year.toString())
            }
            if (minRating != null && minRating > 0.0) {
                put("vote_average.gte", minRating.toString())
                put("vote_count.gte", "100")
            } else if (sortBy.startsWith("vote_average")) {
                put("vote_count.gte", "200")
            }
            if (!originalLanguage.isNullOrBlank()) {
                put("with_original_language", originalLanguage)
            }
        }
        return get<TmdbPagedDto>("/discover/${type.apiValue}", params)
            .map { it.toDomain(type) }
    }

    suspend fun animeSeries(page: Int = 1, sortBy: String = "popularity.desc"): NetworkResult<PaginatedResult<MediaItem>> =
        discover(
            type = MediaType.TV,
            genreId = 16,
            originalLanguage = "ja",
            sortBy = sortBy,
            page = page
        )

    suspend fun animeMovies(page: Int = 1, sortBy: String = "popularity.desc"): NetworkResult<PaginatedResult<MediaItem>> =
        discover(
            type = MediaType.MOVIE,
            genreId = 16,
            originalLanguage = "ja",
            sortBy = sortBy,
            page = page
        )

    suspend fun search(query: String, typeFilter: String = "multi", page: Int = 1): NetworkResult<PaginatedResult<MediaItem>> {
        val path = when (typeFilter) {
            "movie" -> "/search/movie"
            "tv" -> "/search/tv"
            else -> "/search/multi"
        }
        val defaultType = when (typeFilter) {
            "movie" -> MediaType.MOVIE
            "tv" -> MediaType.TV
            else -> null
        }
        return get<TmdbPagedDto>(path, mapOf("query" to query, "page" to page.toString()))
            .map { it.toDomain(defaultType) }
    }

    suspend fun genres(type: MediaType): NetworkResult<List<Pair<Int, String>>> =
        get<TmdbGenreListDto>("/genre/${type.apiValue}/list")
            .map { dto -> dto.genres.map { it.id to it.name } }

    suspend fun details(type: MediaType, id: Int): NetworkResult<MediaDetails> =
        get<TmdbDetailsDto>(
            "/${type.apiValue}/$id",
            mapOf("append_to_response" to "credits,similar,recommendations")
        ).map { dto ->
            val title = if (type == MediaType.TV) {
                dto.name ?: dto.originalName ?: "Untitled"
            } else {
                dto.title ?: dto.originalTitle ?: "Untitled"
            }
            val date = if (type == MediaType.TV) dto.firstAirDate else dto.releaseDate
            val item = MediaItem(
                id = dto.id,
                type = type,
                title = title,
                overview = dto.overview,
                posterPath = dto.posterPath,
                backdropPath = dto.backdropPath,
                voteAverage = dto.voteAverage,
                releaseDate = date,
                genreIds = dto.genres.map { it.id },
                originalLanguage = dto.originalLanguage
            )
            val runtime = if (type == MediaType.MOVIE) {
                dto.runtime?.takeIf { it > 0 }
            } else {
                dto.episodeRunTime.firstOrNull { it > 0 }
            }
            val seasons = if (type == MediaType.TV) {
                dto.seasons
                    .filter { it.seasonNumber >= 1 }
                    .map { s ->
                        Season(
                            number = s.seasonNumber,
                            name = s.name.ifBlank { "Season ${s.seasonNumber}" },
                            episodeCount = s.episodeCount
                        )
                    }
            } else emptyList()
            val cast = dto.credits?.cast?.take(20)?.map { c ->
                CastMember(name = c.name, character = c.character, profilePath = c.profilePath)
            }.orEmpty()
            val similar = dto.similar?.toDomain(type)?.items.orEmpty()
            val recs = dto.recommendations?.toDomain(type)?.items.orEmpty()
            MediaDetails(
                item = item,
                genres = dto.genres.map { it.name },
                runtimeMinutes = runtime,
                tagline = dto.tagline?.takeIf { it.isNotBlank() },
                seasons = seasons,
                cast = cast,
                similar = similar,
                recommendations = recs
            )
        }

    suspend fun seasonEpisodes(tvId: Int, season: Int): NetworkResult<List<Episode>> =
        get<TmdbSeasonDetailDto>("/tv/$tvId/season/$season")
            .map { dto ->
                dto.episodes.map { ep ->
                    Episode(
                        id = ep.id,
                        number = ep.episodeNumber,
                        name = ep.name.ifBlank { "Episode ${ep.episodeNumber}" },
                        overview = ep.overview,
                        stillPath = ep.stillPath,
                        airDate = ep.airDate
                    )
                }
            }
}

private inline fun <T, R> NetworkResult<T>.map(transform: (T) -> R): NetworkResult<R> = when (this) {
    is NetworkResult.Success -> NetworkResult.Success(transform(data))
    is NetworkResult.Failure -> this
}

private fun TmdbPagedDto.toDomain(defaultType: MediaType?): PaginatedResult<MediaItem> {
    val mapped = results.mapNotNull { dto ->
        if (dto.mediaType == "person") return@mapNotNull null
        val type = when {
            dto.mediaType != null -> MediaType.fromApi(dto.mediaType)
            defaultType != null -> defaultType
            else -> MediaType.MOVIE
        }
        val title = if (type == MediaType.TV) {
            dto.name ?: dto.originalName ?: "Untitled"
        } else {
            dto.title ?: dto.originalTitle ?: "Untitled"
        }
        val date = if (type == MediaType.TV) dto.firstAirDate else dto.releaseDate
        MediaItem(
            id = dto.id,
            type = type,
            title = title,
            overview = dto.overview,
            posterPath = dto.posterPath,
            backdropPath = dto.backdropPath,
            voteAverage = dto.voteAverage,
            releaseDate = date?.takeIf { it.isNotBlank() },
            genreIds = dto.genreIds,
            originalLanguage = dto.originalLanguage
        )
    }
    return PaginatedResult(items = mapped, page = page, totalPages = totalPages.coerceAtLeast(1))
}
