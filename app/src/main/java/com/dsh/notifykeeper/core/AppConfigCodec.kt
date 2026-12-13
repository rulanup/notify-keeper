package com.dsh.notifykeeper.core

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** 配置的 JSON 编解码。 */
object AppConfigCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(config: AppConfig): String = json.encodeToString(config)

    fun decode(text: String): AppConfig {
        if (text.isBlank()) return AppConfig()
        return runCatching { json.decodeFromString<AppConfig>(text) }.getOrDefault(AppConfig())
    }
}
