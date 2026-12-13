package com.dsh.notifykeeper.core

import kotlinx.serialization.json.Json

/**
 * 简报解析。
 *
 * JSON 按接入文档的 brief 结构解析，缺字段用默认值补齐；
 * 无法解析为 JSON 时（服务端 format=text）退化为纯文本简报。
 */
object BriefParser {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
    }

    fun parse(body: String): Brief {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return Brief(text = "")

        val parsed = runCatching { json.decodeFromString<Brief>(trimmed) }.getOrNull()
        if (parsed != null) {
            // 完全没有内容的响应按纯文本处理
            val looksEmpty = parsed.text.isBlank() && parsed.points.isEmpty() &&
                parsed.freebies.isEmpty() && parsed.generatedAt.isBlank()
            if (!looksEmpty) return parsed
        }

        val fallback = runCatching { json.parseToJsonElement(trimmed) }.getOrNull()
        if (fallback != null) {
            // 是 JSON 但不符合 brief 结构：仍尝试按通用文本字段取出
            val obj = fallback as? kotlinx.serialization.json.JsonObject
            val text = obj?.get("text")?.toString()?.trim('"').orEmpty()
            if (text.isNotBlank()) return Brief(text = text)
        }

        return Brief(text = trimmed)
    }
}
