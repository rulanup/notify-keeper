package com.dsh.notifykeeper.core

import org.junit.Test
import java.io.File
import java.nio.file.Files
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BriefStoreTest {

    private fun tempDir(): File = Files.createTempDirectory("notifykeeper").toFile()

    private fun brief(date: String, text: String) = Brief(
        text = text,
        points = listOf(BriefPoint(no = 1, text = text + " 要点")),
        generatedAt = date + "T13:12:00Z",
    )

    @Test
    fun 保存后可重新读取() {
        val store = BriefStore(tempDir())
        assertTrue(store.load().isEmpty())
        val value = brief("2026-12-13", "今日")
        store.save(listOf(value))
        assertEquals(listOf(value), store.load())
    }

    @Test
    fun 新增简报后最新排在最前() {
        val store = BriefStore(tempDir())
        store.add(brief("2026-12-12", "昨日"))
        val result = store.add(brief("2026-12-13", "今日"))
        assertEquals("今日", result.first().text)
        assertEquals(2, result.size)
    }

    @Test
    fun 同一天的简报被覆盖() {
        val store = BriefStore(tempDir())
        store.add(brief("2026-12-13", "旧"))
        store.add(brief("2026-12-13", "新"))
        val loaded = store.load()
        assertEquals(1, loaded.size)
        assertEquals("新", loaded.first().text)
    }

    @Test
    fun 导出的CSV包含表头与要点() {
        val dir = tempDir()
        val store = BriefStore(dir)
        store.add(brief("2026-12-13", "今日"))
        val target = File(dir, "out.csv")
        store.exportCsv(target)
        val text = target.readText()
        assertTrue(text.contains(CsvExporter.HEADER))
        assertTrue(text.contains("今日 要点"))
    }
}
