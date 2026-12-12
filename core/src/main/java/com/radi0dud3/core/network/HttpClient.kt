package com.radi0dud3.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.nio.charset.Charset
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext

data class ByteFetchResult(
    val raw: ByteArray,
    val contentType: String,
    val finalUrl: String,
    val headers: Map<String, String>,
)

@Singleton
class HttpClient @Inject constructor(
    okHttpClient: OkHttpClient,
) {
    private val client = okHttpClient.newBuilder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .callTimeout(25, TimeUnit.SECONDS)
        .build()

    private val byteClient = okHttpClient.newBuilder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS)
        .build()

    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun fetchJson(url: String, timeoutMs: Long = 20_000): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", HttpConstants.UA)
            .header("Accept", "application/json")
            .build()
        execute(client, request) { response ->
            if (!response.isSuccessful) throw HttpError(response.code)
            response.body?.string() ?: throw HttpError(response.code, "Empty body")
        }
    }

    suspend fun fetchBytes(
        url: String,
        maxBytes: Int = 262_144,
        timeoutMs: Long = 12_000,
    ): ByteFetchResult = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", HttpConstants.FETCH_UA)
            .header("Accept", "*/*")
            .header("Range", "bytes=0-${maxBytes - 1}")
            .build()
        execute(byteClient, request) { response ->
            if (!response.isSuccessful) {
                throw HttpError(response.code, "Server returned HTTP ${response.code}")
            }
            val headers = response.headers.toMultimap().mapValues { (_, v) -> v.firstOrNull().orEmpty() }
                .mapKeys { it.key.lowercase() }
            val contentType = headers["content-type"]?.split(";")?.firstOrNull()?.trim()?.lowercase().orEmpty()
            val body = response.body?.bytes() ?: ByteArray(0)
            val raw = if (body.size > maxBytes) body.copyOf(maxBytes) else body
            ByteFetchResult(
                raw = raw,
                contentType = contentType,
                finalUrl = response.request.url.toString(),
                headers = headers,
            )
        }
    }

    private suspend fun <T> execute(
        client: OkHttpClient,
        request: Request,
        block: (okhttp3.Response) -> T,
    ): T {
        val call: Call = client.newCall(request)
        coroutineContext.ensureActive()
        return try {
            call.execute().use(block)
        } catch (e: java.net.SocketTimeoutException) {
            throw TimeoutError()
        } catch (e: java.io.InterruptedIOException) {
            throw TimeoutError()
        } catch (e: java.io.IOException) {
            if (e.message?.contains("timeout", ignoreCase = true) == true) throw TimeoutError()
            throw e
        }
    }
}

fun decodeText(raw: ByteArray): String {
    val encodings = listOf(
        Charsets.UTF_8 to true,
        Charset.forName("windows-1251") to false,
        Charsets.ISO_8859_1 to false,
    )
    for ((charset, strict) in encodings) {
        try {
            return String(raw, charset)
        } catch (_: Exception) {
            if (strict) continue
        }
    }
    return String(raw, Charsets.UTF_8)
}
