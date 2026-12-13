package com.dsh.notifykeeper.core

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** 简报历史（多份简报）的 JSON 编解码。 */
object BriefCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
        explicitNulls = false
    }

    fun encode(briefs: List<Brief>): String = json.encodeToString(briefs)

    fun decode(text: String): List<Brief> {
        if (text.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<Brief>>(text) }.getOrDefault(emptyList())
    }
}
