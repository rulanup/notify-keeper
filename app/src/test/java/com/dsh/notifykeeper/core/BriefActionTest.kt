package com.dsh.notifykeeper.core

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** 覆盖接入文档第 3 节的按钮渲染规则。 */
class BriefActionTest {

    @Test
    fun link类型且http地址可渲染() {
        val action = BriefAction(type = "link", label = "直达", url = "https://example.com/x", style = "primary")
        assertTrue(action.isRenderable)
    }

    @Test
    fun 未知type被静默忽略() {
        val action = BriefAction(type = "copy", label = "复制", url = "https://example.com/x")
        assertFalse(action.isRenderable)
    }

    @Test
    fun 非http协议被丢弃() {
        listOf("javascript:alert(1)", "file:///etc/passwd", "intent://scan#Intent;end", "ftp://x/y")
            .forEach { url ->
                val action = BriefAction(type = "link", label = "按钮", url = url)
                assertFalse(action.isRenderable, "应丢弃：" + url)
            }
    }

    @Test
    fun 未知style按default处理() {
        val action = BriefAction(type = "link", label = "x", url = "https://a.b", style = "fancy")
        assertEquals("default", action.styleName)
    }

    @Test
    fun primary与danger按原值保留() {
        assertEquals("primary", BriefAction(style = "primary").styleName)
        assertEquals("danger", BriefAction(style = "danger").styleName)
    }

    @Test
    fun 渲染时保持数组顺序并过滤非法按钮() {
        val freebie = BriefFreebie(
            no = 1,
            title = "标题",
            actions = listOf(
                BriefAction(type = "link", label = "第一", url = "https://a.example/1"),
                BriefAction(type = "copy", label = "忽略", url = "https://a.example/2"),
                BriefAction(type = "link", label = "忽略2", url = "javascript:void(0)"),
                BriefAction(type = "link", label = "第二", url = "https://a.example/3"),
            ),
        )
        val renderable = freebie.renderableActions
        assertEquals(2, renderable.size)
        assertEquals(listOf("第一", "第二"), renderable.map { it.label })
    }

    @Test
    fun actions为空时没有可渲染按钮() {
        val freebie = BriefFreebie(no = 1, title = "标题", actions = emptyList())
        assertTrue(freebie.renderableActions.isEmpty())
    }

    @Test
    fun http开头的大小写不敏感() {
        assertTrue(BriefAction(type = "link", label = "x", url = "HTTPS://example.com").isRenderable)
        assertTrue(BriefAction(type = "link", label = "x", url = "HTTP://example.com").isRenderable)
    }
}
