package com.dsh.notifykeeper.core

import java.io.File

/**
 * 简报历史仓库：以 JSON 文件保存到指定目录，并支持导出 CSV / JSON。
 * 不依赖 Android API，可直接做单元测试。
 */
class BriefStore(private val directory: File) {

    private val dataFile: File get() = File(directory, DATA_FILE_NAME)

    fun load(): List<Brief> = synchronized(LOCK) {
        if (!dataFile.exists()) return@synchronized emptyList()
        runCatching { BriefCodec.decode(dataFile.readText(Charsets.UTF_8)) }.getOrDefault(emptyList())
    }

    fun save(briefs: List<Brief>) = synchronized(LOCK) {
        directory.mkdirs()
        dataFile.writeText(BriefCodec.encode(briefs), Charsets.UTF_8)
    }

    /** 存入一份简报，新的排在最前，同一天覆盖，最多保留 [maxCount] 份。 */
    fun add(brief: Brief, maxCount: Int = MAX_HISTORY): List<Brief> = synchronized(LOCK) {
        val existing = load()
        val updated = (listOf(brief) + existing.filterNot { sameDay(it, brief) }).take(maxCount)
        save(updated)
        updated
    }

    fun clear() = synchronized(LOCK) { save(emptyList()) }

    /** 导出 CSV：一行一条要点或免费资源。 */
    fun exportCsv(target: File): File = synchronized(LOCK) {
        target.parentFile?.mkdirs()
        target.writeText(CSV_BOM + CsvExporter.toCsv(load()), Charsets.UTF_8)
        target
    }

    fun exportJson(target: File): File = synchronized(LOCK) {
        target.parentFile?.mkdirs()
        target.writeText(BriefCodec.encode(load()), Charsets.UTF_8)
        target
    }

    private fun sameDay(a: Brief, b: Brief): Boolean =
        a.generatedAt.isNotBlank() && a.generatedAt.take(10) == b.generatedAt.take(10)

    companion object {
        private const val DATA_FILE_NAME = "briefs.json"
        private const val CSV_BOM = "\uFEFF"
        private const val MAX_HISTORY = 30
        private val LOCK = Any()
    }
}
