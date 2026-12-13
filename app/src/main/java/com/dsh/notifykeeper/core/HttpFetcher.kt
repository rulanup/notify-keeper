package com.dsh.notifykeeper.core

import java.io.IOException
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

/** HTTP 拉取抽象，便于在单元测试中替换实现。 */
interface HttpFetcher {
    @Throws(IOException::class)
    fun get(url: String, headers: Map<String, String> = emptyMap()): HttpResponse
}

/** HTTP 响应，含状态码与响应体。 */
data class HttpResponse(
    val code: Int,
    val body: String,
) {
    val isSuccessful: Boolean get() = code in 200..299
}

/** 基于 HttpURLConnection 的实现，无第三方依赖。 */
class UrlConnectionHttpFetcher(
    private val connectTimeoutMs: Int = ApiConfig.CONNECT_TIMEOUT_MS,
    private val readTimeoutMs: Int = ApiConfig.READ_TIMEOUT_MS,
) : HttpFetcher {

    override fun get(url: String, headers: Map<String, String>): HttpResponse {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json, text/plain;q=0.9, */*;q=0.8")
            setRequestProperty("Accept-Encoding", "gzip")
            headers.forEach { (key, value) -> setRequestProperty(key, value) }
        }

        try {
            val code = connection.responseCode
            val encoding = connection.contentEncoding.orEmpty()
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.let {
                if (encoding.equals("gzip", ignoreCase = true)) {
                    GZIPInputStream(it).use { s -> InputStreamReader(s, Charsets.UTF_8).readText() }
                } else {
                    InputStreamReader(it, Charsets.UTF_8).readText()
                }
            }.orEmpty()
            return HttpResponse(code, body)
        } finally {
            connection.disconnect()
        }
    }
}
