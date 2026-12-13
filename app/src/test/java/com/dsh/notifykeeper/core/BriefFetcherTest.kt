package com.dsh.notifykeeper.core

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class BriefFetcherTest {

    private class FakeFetcher(
        private val response: HttpResponse,
        private val error: Throwable? = null,
    ) : HttpFetcher {
        var requestedUrl: String? = null
        var requestedHeaders: Map<String, String> = emptyMap()

        override fun get(url: String, headers: Map<String, String>): HttpResponse {
            requestedUrl = url
            requestedHeaders = headers
            error?.let { throw it }
            return response
        }
    }

    private fun ok(body: String) = HttpResponse(200, body)

    private val sample =
        """{"text":"今日简报","points":[{"no":1,"text":"要点一"}],"generated_at":"2026-12-13T13:12:00Z"}"""

    @Test
    fun 首次拉取视为新内容() {
        val outcome = BriefFetcher(FakeFetcher(ok(sample))).fetch("https://x/api/v1/brief", null, null)
        val success = assertIs<FetchOutcome.Success>(outcome)
        assertTrue(success.isNewContent)
        assertEquals("今日简报", success.brief.text)
    }

    @Test
    fun 内容相同则不视为新内容() {
        val first = assertIs<FetchOutcome.Success>(
            BriefFetcher(FakeFetcher(ok(sample))).fetch("https://x/api/v1/brief", null, null)
        )
        val second = assertIs<FetchOutcome.Success>(
            BriefFetcher(FakeFetcher(ok(sample))).fetch("https://x/api/v1/brief", null, first.brief)
        )
        assertTrue(!second.isNewContent)
    }

    @Test
    fun 生成时间变化不影响去重() {
        val first = assertIs<FetchOutcome.Success>(
            BriefFetcher(FakeFetcher(ok("""{"text":"t","points":[{"no":1,"text":"x"}],"generated_at":"2026-12-13T13:12:00Z"}""")))
                .fetch("https://x/api/v1/brief", null, null)
        )
        val second = assertIs<FetchOutcome.Success>(
            BriefFetcher(FakeFetcher(ok("""{"text":"t","points":[{"no":1,"text":"x"}],"generated_at":"2026-12-14T00:00:00Z"}""")))
                .fetch("https://x/api/v1/brief", null, first.brief)
        )
        assertTrue(!second.isNewContent)
    }

    @Test
    fun 要点变化则视为新内容() {
        val first = assertIs<FetchOutcome.Success>(
            BriefFetcher(FakeFetcher(ok("""{"text":"t","points":[{"no":1,"text":"x"}]}"""))).fetch("https://x", null, null)
        )
        val second = assertIs<FetchOutcome.Success>(
            BriefFetcher(FakeFetcher(ok("""{"text":"t","points":[{"no":1,"text":"y"}]}"""))).fetch("https://x", null, first.brief)
        )
        assertTrue(second.isNewContent)
    }

    @Test
    fun 填写token时带上Authorization头() {
        val fetcher = FakeFetcher(ok(sample))
        BriefFetcher(fetcher).fetch("https://x/api/v1/brief", "abc123", null)
        assertEquals("abc123", fetcher.requestedHeaders["Authorization"])
        assertEquals("https://x/api/v1/brief", fetcher.requestedUrl)
    }

    @Test
    fun token为空时不发送Authorization头() {
        val fetcher = FakeFetcher(ok(sample))
        BriefFetcher(fetcher).fetch("https://x/api/v1/brief", "  ", null)
        assertTrue(fetcher.requestedHeaders.isEmpty())
    }

    @Test
    fun 状态码503提示还没有第一轮数据() {
        val fetcher = FakeFetcher(HttpResponse(503, """{"error":"no digest yet, first fetch still running"}"""))
        val outcome = BriefFetcher(fetcher).fetch("https://x/api/v1/brief", null, null)
        val failed = assertIs<FetchOutcome.Failed>(outcome)
        assertEquals(503, failed.code)
        assertTrue(failed.message.contains("还没有第一轮数据"))
        assertTrue(failed.message.contains("no digest yet"))
    }

    @Test
    fun 状态码409提示正在手动刷新() {
        val fetcher = FakeFetcher(HttpResponse(409, "{}"))
        val outcome = BriefFetcher(fetcher).fetch("https://x/api/v1/brief", null, null)
        val failed = assertIs<FetchOutcome.Failed>(outcome)
        assertEquals(409, failed.code)
        assertTrue(failed.message.contains("手动刷新"))
    }

    @Test
    fun 状态码404提示日期不存在() {
        val fetcher = FakeFetcher(HttpResponse(404, """{"error":"digest not found"}"""))
        val outcome = BriefFetcher(fetcher).fetch("https://x/api/v1/digest", null, null)
        val failed = assertIs<FetchOutcome.Failed>(outcome)
        assertTrue(failed.message.contains("日期不存在"))
    }

    @Test
    fun 状态码400提示参数有误() {
        val fetcher = FakeFetcher(HttpResponse(400, "{}"))
        val outcome = BriefFetcher(fetcher).fetch("https://x/api/v1/digest", null, null)
        val failed = assertIs<FetchOutcome.Failed>(outcome)
        assertTrue(failed.message.contains("参数"))
    }

    @Test
    fun 网络异常时返回失败结果() {
        val fetcher = FakeFetcher(HttpResponse(0, ""), IllegalStateException("boom"))
        val outcome = BriefFetcher(fetcher).fetch("https://x/api/v1/brief", null, null)
        val failed = assertIs<FetchOutcome.Failed>(outcome)
        assertEquals("boom", failed.message)
    }
}
