package com.dsh.notifykeeper.core

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BriefParserTest {

    private val sample = """
        {
          "text": "今日 AI 资讯集中在安全治理与模型发布。",
          "points": [
            { "no": 1, "text": "前 OpenAI 与 Anthropic 安全人员推动立法减缓前沿 AI 开发。" },
            { "no": 2, "text": "OpenAI 推出 GPT-6.3 Astra，可原生理解视频和音频。" }
          ],
          "freebies": [
            {
              "no": 1,
              "title": "89 Free AI APIs: 458 Models + Claude Code",
              "source": "Google News·免费 AI 资源",
              "url": "https://news.google.com/rss/articles/CBMi...",
              "actions": [
                { "type": "link", "label": "直达", "url": "https://news.google.com/rss/articles/CBMi...", "style": "primary" }
              ]
            }
          ],
          "freebies_note": "免费资源以 API 额度与开源模型为主。",
          "source": "llm",
          "model": "hy4flash-free",
          "generated_at": "2026-12-13T13:12:00Z"
        }
    """.trimIndent()

    @Test
    fun 解析简报结构() {
        val brief = BriefParser.parse(sample)
        assertEquals("今日 AI 资讯集中在安全治理与模型发布。", brief.text)
        assertEquals(2, brief.points.size)
        assertEquals(1, brief.freebies.size)
        assertEquals("免费资源以 API 额度与开源模型为主。", brief.freebiesNote)
        assertEquals("llm", brief.source)
        assertEquals("hy4flash-free", brief.model)
        assertEquals("2026-12-13T13:12:00Z", brief.generatedAt)
        assertEquals("2026-12-13", brief.date)
        assertFalse(brief.isDegraded)
        assertEquals("前 OpenAI 与 Anthropic 安全人员推动立法减缓前沿 AI 开发。", brief.points[0].text)
        assertEquals("Google News·免费 AI 资源", brief.freebies[0].source)
    }

    @Test
    fun 要点按no升序渲染() {
        val brief = BriefParser.parse(
            """{"text":"t","points":[{"no":3,"text":"c"},{"no":1,"text":"a"},{"no":2,"text":"b"}]}"""
        )
        assertEquals(listOf(1, 2, 3), brief.orderedPoints.map { it.no })
        assertEquals(listOf("a", "b", "c"), brief.orderedPoints.map { it.text })
    }

    @Test
    fun 免费资源按no升序渲染() {
        val brief = BriefParser.parse(
            """{"text":"t","freebies":[{"no":2,"title":"B"},{"no":1,"title":"A"}]}"""
        )
        assertEquals(listOf(1, 2), brief.orderedFreebies.map { it.no })
    }

    @Test
    fun 未知字段被忽略() {
        val brief = BriefParser.parse("""{"text":"t","brand_new_field":{"a":1},"points":[]}""")
        assertEquals("t", brief.text)
    }

    @Test
    fun 数字写成字符串也能解析() {
        val brief = BriefParser.parse("""{"text":"t","points":[{"no":"2","text":"x"}]}""")
        assertEquals(2, brief.points.first().no)
    }

    @Test
    fun source为rules时标记为降级() {
        val brief = BriefParser.parse(
            """{"text":"t","points":[{"no":1,"text":"x"}],"source":"rules","model":"","error":"model unavailable"}"""
        )
        assertTrue(brief.isDegraded)
        assertEquals("model unavailable", brief.error)
    }

    @Test
    fun 纯文本响应退化为简报正文() {
        val brief = BriefParser.parse("今日简报第一行\n第二行")
        assertTrue(brief.text.contains("今日简报第一行"))
        assertTrue(brief.points.isEmpty())
    }

    @Test
    fun 空响应得到空简报() {
        val brief = BriefParser.parse("   ")
        assertEquals("", brief.text)
    }

    @Test
    fun 通知正文包含总览与前几条要点() {
        val brief = BriefParser.parse(sample)
        val body = brief.notificationBody(pointCount = 2)
        assertTrue(body.contains("今日 AI 资讯集中在安全治理与模型发布。"))
        assertTrue(body.contains("1. 前 OpenAI"))
        assertTrue(body.contains("2. OpenAI 推出"))
    }

    @Test
    fun 展开内容包含免费资源与按钮() {
        val brief = BriefParser.parse(sample)
        val expanded = brief.notificationExpanded()
        assertTrue(expanded.contains("免费资源"))
        assertTrue(expanded.contains("89 Free AI APIs"))
        assertTrue(expanded.contains("直达 https://news.google.com"))
    }
}
