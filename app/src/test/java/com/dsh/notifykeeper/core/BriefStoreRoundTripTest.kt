package com.dsh.notifykeeper.core

import org.junit.Test
import java.io.File
import java.nio.file.Files
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 存储路径回归测试：真实服务端返回的数据能否被完整编码并写回文件。
 * v1.0.2 引入了冷启动自动拉取，若编码/写盘抛异常会导致后台线程崩溃进而闪退。
 */
class BriefStoreRoundTripTest {

    /** 取一段真实服务端响应里的字段值。 */
    private fun sampleBrief() = Brief(
        text = "前沿AI安全监管升温，OpenAI营收与新模型动态突出。",
        points = listOf(
            BriefPoint(no = 1, text = "OpenAI与Anthropic被指一边呼吁减速一边发新模型。"),
            BriefPoint(no = 2, text = "OpenAI开始推出GPT-6.3 Astra。"),
        ),
        freebies = listOf(
            BriefFreebie(
                no = 1,
                title = "DeepSeek API Pricing 2026",
                source = "Google News·免费 AI 资源",
                url = "https://news.google.com/rss/articles/abc",
                actions = listOf(
                    BriefAction(type = "link", label = "直达", url = "https://news.google.com/rss/articles/abc", style = "primary")
                ),
            )
        ),
        freebiesNote = "免费资源以 API 额度为主。",
        source = "llm",
        model = "hy4flash-free",
        generatedAt = "2026-12-13T14:31:53.139328285Z",
    )

    @Test
    fun 编码不会抛异常且能写回文件() {
        val dir = Files.createTempDirectory("notifykeeper").toFile()
        val store = BriefStore(dir)
        val brief = sampleBrief()

        // 这一步等价于 App 首次启动自动拉取后落盘的路径
        store.add(brief)

        assertTrue(File(dir, "briefs.json").exists(), "应写出文件")
        val loaded = store.load()
        assertEquals(1, loaded.size)
        assertEquals(brief.text, loaded.first().text)
        assertEquals(2, loaded.first().points.size)
        assertEquals(1, loaded.first().freebies.size)
        assertEquals("直达", loaded.first().freebies.first().actions.first().label)
    }

    @Test
    fun 编码结果含关键字段() {
        val text = BriefCodec.encode(listOf(sampleBrief()))
        assertTrue(text.contains("freebies_note"))
        assertTrue(text.contains("generated_at"))
        assertTrue(text.contains("前沿AI安全监管升温"))
        assertTrue(text.contains("直达"))
    }

    @Test
    fun 降级简报也能落盘() {
        val dir = Files.createTempDirectory("notifykeeper").toFile()
        val store = BriefStore(dir)
        val degraded = sampleBrief().copy(source = "rules", model = "", error = "model unavailable")
        store.add(degraded)
        assertEquals("rules", store.load().first().source)
    }

    @Test
    fun 空要点与空免费资源也能落盘() {
        val dir = Files.createTempDirectory("notifykeeper").toFile()
        val store = BriefStore(dir)
        val minimal = Brief(text = "只有导语", generatedAt = "2026-12-13T00:00:00Z")
        store.add(minimal)
        assertEquals("只有导语", store.load().first().text)
    }
}
