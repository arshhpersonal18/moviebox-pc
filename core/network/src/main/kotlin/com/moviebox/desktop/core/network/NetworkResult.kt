package com.moviebox.desktop.core.network

import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.statement.HttpResponse
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import java.io.IOException

sealed interface NetworkError {
    data object Unauthorized : NetworkError
    data object RateLimited : NetworkError
    data object NotFound : NetworkError
    data object Timeout : NetworkError
    data object Offline : NetworkError
    data class Http(val statusCode: Int, val message: String) : NetworkError
    data class Unknown(val message: String) : NetworkError

    fun userMessage(): String = when (this) {
        Unauthorized -> "TMDB API key is missing or invalid. Set TMDB_API_KEY in Settings or environment."
        RateLimited -> "Too many requests. Please wait a moment and try again."
        NotFound -> "Requested item was not found."
        Timeout -> "Request timed out. Check your connection and retry."
        Offline -> "No internet connection detected."
        is Http -> "Server returned HTTP $statusCode."
        is Unknown -> message.ifBlank { "Unexpected network error." }
    }
}

sealed interface NetworkResult<out T> {
    data class Success<T>(val data: T) : NetworkResult<T>
    data class Failure(val error: NetworkError) : NetworkResult<Nothing>
}

suspend inline fun <reified T> safeApiCall(crossinline block: suspend () -> HttpResponse): NetworkResult<T> {
    return try {
        val response = block()
        if (response.status.isSuccess()) {
            NetworkResult.Success(response.body<T>())
        } else {
            val err = when (response.status.value) {
                401, 403 -> NetworkError.Unauthorized
                404 -> NetworkError.NotFound
                429 -> NetworkError.RateLimited
                else -> NetworkError.Http(response.status.value, response.status.description)
            }
            NetworkResult.Failure(err)
        }
    } catch (ce: CancellationException) {
        throw ce
    } catch (_: HttpRequestTimeoutException) {
        NetworkResult.Failure(NetworkError.Timeout)
    } catch (e: ClientRequestException) {
        val code = e.response.status.value
        NetworkResult.Failure(
            when (code) {
                401, 403 -> NetworkError.Unauthorized
                404 -> NetworkError.NotFound
                429 -> NetworkError.RateLimited
                else -> NetworkError.Http(code, e.message)
            }
        )
    } catch (e: ServerResponseException) {
        NetworkResult.Failure(NetworkError.Http(e.response.status.value, e.message))
    } catch (_: IOException) {
        NetworkResult.Failure(NetworkError.Offline)
    } catch (e: Exception) {
        NetworkResult.Failure(NetworkError.Unknown(e.message ?: "Unknown error"))
    }
}
