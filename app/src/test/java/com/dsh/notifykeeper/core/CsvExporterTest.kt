package com.dsh.notifykeeper.core

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CsvExporterTest {

    private fun brief() = Brief(
        text = "今日简报",
        points = listOf(BriefPoint(no = 1, text = "要点,含逗号")),
        freebies = listOf(
            BriefFreebie(
                no = 1,
                title = "免费资源",
                source = "来源",
                url = "https://a.example/x",
                actions = listOf(BriefAction(type = "link", label = "直达", url = "https://a.example/x")),
            )
        ),
        generatedAt = "2026-12-13T13:12:00Z",
    )

    @Test
    fun 首行为表头且包含全部字段() {
        val lines = CsvExporter.toCsv(listOf(brief())).trim().lines()
        assertEquals(CsvExporter.HEADER, lines[0])
        assertTrue(lines[1].startsWith("2026-12-13,point,1,"))
    }

    @Test
    fun 含逗号的要点被正确转义() {
        val csv = CsvExporter.toCsv(listOf(brief()))
        assertTrue(csv.contains("\"要点,含逗号\""))
    }

    @Test
    fun 免费资源行包含按钮信息() {
        val csv = CsvExporter.toCsv(listOf(brief()))
        assertTrue(csv.contains("免费资源"))
        assertTrue(csv.contains("直达=https://a.example/x"))
    }

    @Test
    fun 空列表只有表头() {
        assertEquals(CsvExporter.HEADER, CsvExporter.toCsv(emptyList()).trim())
    }
}
