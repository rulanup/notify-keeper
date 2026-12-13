package com.dsh.notifykeeper.core

import java.io.File

/** 配置的读写（JSON 文件存储）。 */
class AppConfigStore(private val file: File) {

    fun load(): AppConfig {
        if (!file.exists()) return AppConfig()
        return runCatching {
            AppConfigCodec.decode(file.readText(Charsets.UTF_8))
        }.getOrDefault(AppConfig())
    }

    fun save(config: AppConfig) {
        file.parentFile?.mkdirs()
        file.writeText(AppConfigCodec.encode(config), Charsets.UTF_8)
    }
}
