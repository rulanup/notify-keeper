package com.dsh.notifykeeper.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** 拉取结果。 */
sealed interface FetchOutcome {
    data class Success(val brief: Brief, val isNewContent: Boolean) : FetchOutcome
    data class Failed(val message: String, val code: Int = 0, val cause: Throwable? = null) : FetchOutcome
}

/**
 * 拉取编排：请求 /api/v1/brief → 解析 → 判断内容是否有变化。
 *
 * 按接入文档处理状态码：503 表示还没跑过第一轮，409 表示手动刷新正在跑，
 * 其余非 2xx 视为失败并带上报错信息。
 */
class BriefFetcher(private val fetcher: HttpFetcher) {

    fun fetch(
        url: String,
        token: String? = null,
        previous: Brief? = null,
    ): FetchOutcome {
        val headers = buildMap {
            token?.trim()?.takeIf { it.isNotEmpty() }?.let { put("Authorization", it) }
        }
        return try {
            val response = fetcher.get(url, headers)
            if (!response.isSuccessful) {
                return FetchOutcome.Failed(errorMessage(response.code, response.body), response.code)
            }
            val brief = BriefParser.parse(response.body)
            FetchOutcome.Success(brief, isNewContent(previous, brief))
        } catch (e: Exception) {
            FetchOutcome.Failed(e.message ?: e.javaClass.simpleName, 0, e)
        }
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true; isLenient = true }

        /** 与上一份简报比较内容指纹；没有上一份则视为新内容。 */
        fun isNewContent(previous: Brief?, current: Brief): Boolean {
            if (previous == null) return true
            return previous.fingerprint() != current.fingerprint()
        }

        /** 按接入文档的错误语义给出可读提示。 */
        fun errorMessage(code: Int, body: String): String {
            val serverError = extractError(body)
            return when (code) {
                503 -> "服务端还没有第一轮数据，稍后再试" + serverErrorSuffix(serverError)
                409 -> "服务端正在手动刷新，稍后再试"
                404 -> "请求的日期不存在" + serverErrorSuffix(serverError)
                400 -> "请求参数有误" + serverErrorSuffix(serverError)
                else -> "HTTP " + code + serverErrorSuffix(serverError)
            }
        }

        private fun serverErrorSuffix(error: String): String =
            if (error.isBlank()) "" else "（" + error + "）"

        /** 取出服务端返回的 error 字段。 */
        fun extractError(body: String): String {
            val trimmed = body.trim()
            if (trimmed.isEmpty()) return ""
            val obj = runCatching { json.parseToJsonElement(trimmed) as? JsonObject }.getOrNull()
                ?: return ""
            val value = obj["error"] ?: return ""
            return (value as? JsonPrimitive)?.content.orEmpty()
        }
    }
}
