package com.dsh.notifykeeper.core

import org.junit.Test
import java.nio.file.Files
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppConfigStoreTest {

    @Test
    fun 默认配置为每天九点并开启定时() {
        val store = AppConfigStore(Files.createTempDirectory("notifykeeper").resolve("config.json").toFile())
        val config = store.load()
        assertEquals(9, config.notifyHour)
        assertEquals(0, config.notifyMinute)
        assertTrue(config.autoFetchEnabled)
        assertEquals("", config.token)
    }

    @Test
    fun 保存后可重新读取() {
        val file = Files.createTempDirectory("notifykeeper").resolve("config.json").toFile()
        val store = AppConfigStore(file)
        val config = AppConfig(token = "tk", notifyHour = 8, notifyMinute = 30, autoFetchEnabled = false)
        store.save(config)
        assertEquals(config, store.load())
    }

    @Test
    fun 配置文件损坏时回退为默认配置() {
        val file = Files.createTempDirectory("notifykeeper").resolve("config.json").toFile()
        file.writeText("{ broken")
        val store = AppConfigStore(file)
        assertEquals(AppConfig(), store.load())
    }
}
