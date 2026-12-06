package com.example.data.network

import android.os.SystemClock
import com.example.data.model.HttpMethod
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HeaderMap
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

data class RestApiResponse(
    val statusCode: Int,
    val latencyMs: Long,
    val body: String,
    val contentType: String,
    val succeeded: Boolean
)

private interface DynamicRestApiService {
    @GET
    suspend fun get(
        @Url url: String,
        @HeaderMap headers: Map<String, String>
    ): Response<ResponseBody>

    @POST
    suspend fun post(
        @Url url: String,
        @HeaderMap headers: Map<String, String>,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @PUT
    suspend fun put(
        @Url url: String,
        @HeaderMap headers: Map<String, String>,
        @Body body: RequestBody
    ): Response<ResponseBody>

    @DELETE
    suspend fun delete(
        @Url url: String,
        @HeaderMap headers: Map<String, String>
    ): Response<ResponseBody>
}

class RestApiSyncClient {

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val service: DynamicRestApiService = Retrofit.Builder()
        .baseUrl("https://localhost/")
        .client(okHttpClient)
        .build()
        .create(DynamicRestApiService::class.java)

    suspend fun executeRequest(
        method: HttpMethod,
        endpointUrl: String,
        bearerToken: String = "",
        jsonBody: String = ""
    ): Result<RestApiResponse> = withContext(Dispatchers.IO) {
        val cleanUrl = endpointUrl.trim()
        if (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://")) {
            return@withContext Result.failure(
                IllegalArgumentException("URL harus diawali dengan https:// atau http://")
            )
        }

        val headers = mutableMapOf(
            "Accept" to "application/json",
            "X-Client-Platform" to "PromptForge-Android-APK"
        )
        if (bearerToken.isNotBlank()) {
            headers["Authorization"] = "Bearer ${bearerToken.trim()}"
        }

        val startTime = SystemClock.elapsedRealtime()
        try {
            val mediaType = "application/json; charset=utf-8".toMediaType()
            val response: Response<ResponseBody> = when (method) {
                HttpMethod.GET -> service.get(cleanUrl, headers)
                HttpMethod.POST -> {
                    val payload = jsonBody.ifBlank { "{}" }.toRequestBody(mediaType)
                    service.post(cleanUrl, headers, payload)
                }
                HttpMethod.PUT -> {
                    val payload = jsonBody.ifBlank { "{}" }.toRequestBody(mediaType)
                    service.put(cleanUrl, headers, payload)
                }
                HttpMethod.DELETE -> service.delete(cleanUrl, headers)
            }
            val elapsed = (SystemClock.elapsedRealtime() - startTime).coerceAtLeast(1L)
            val rawBody = if (response.isSuccessful) {
                response.body()?.string().orEmpty()
            } else {
                response.errorBody()?.string().orEmpty()
            }
            val contentType = response.headers()["Content-Type"] ?: "application/json"
            Result.success(
                RestApiResponse(
                    statusCode = response.code(),
                    latencyMs = elapsed,
                    body = rawBody.ifBlank { "(Empty response body)" }.take(4000),
                    contentType = contentType,
                    succeeded = response.isSuccessful
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
