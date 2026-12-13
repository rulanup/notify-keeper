package com.dsh.notifykeeper.ui

import android.Manifest
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import com.dsh.notifykeeper.R
import com.dsh.notifykeeper.core.AppConfig
import com.dsh.notifykeeper.core.Brief
import com.dsh.notifykeeper.core.BriefFreebie
import com.dsh.notifykeeper.core.BriefPoint
import com.dsh.notifykeeper.data.Stores
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.Shadows
import org.robolectric.shadows.ShadowApplication

/**
 * 主界面冒烟测试：在 JVM 里真实启动 Activity，验证布局能加载并渲染出内容。
 * 本机无 KVM 跑不了模拟器，用 Robolectric 覆盖 Activity 生命周期与视图渲染。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.UPSIDE_DOWN_CAKE])
class MainActivityUiTest {

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        Stores.briefStore(context).clear()
        Stores.configStore(context).save(AppConfig())
    }

    @Test
    fun 启动后界面能加载并显示占位文案() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val root = activity.findViewById<android.view.View>(android.R.id.content)

        assertNotNull("content view 不应为空", root)
        assertTrue(
            "界面应展示空状态提示",
            activity.findViewById<android.widget.TextView>(R.id.briefText).text.isNotBlank()
        )
        assertTrue(
            "应展示接口地址",
            activity.findViewById<android.widget.TextView>(R.id.endpointText).text.contains("api/v1/brief")
        )
        controller.pause().stop().destroy()
    }

    @Test
    fun 有简报时渲染要点与免费资源() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val digest = Brief(
            text = "今日简报导语",
            points = listOf(BriefPoint(no = 1, text = "要点一"), BriefPoint(no = 2, text = "要点二")),
            freebies = listOf(BriefFreebie(no = 1, title = "免费资源一", source = "来源")),
            freebiesNote = "资源点评",
            source = "llm",
            model = "hy4flash-free",
            generatedAt = "2026-12-13T13:12:00Z",
        )
        Stores.briefStore(context).save(listOf(digest))

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()

        assertEquals(
            "今日简报导语",
            activity.findViewById<android.widget.TextView>(R.id.briefText).text.toString()
        )
        assertEquals(
            2,
            activity.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.pointList).adapter?.itemCount
        )
        assertEquals(
            1,
            activity.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.freebieList).adapter?.itemCount
        )
        controller.pause().stop().destroy()
    }

    @Test
    fun 权限引导条初始隐藏() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val banner = activity.findViewById<android.view.View>(R.id.permissionBanner)
        assertNotNull("应存在权限引导条", banner)
        assertEquals(
            "已获授权或未触发时不显示引导条",
            android.view.View.GONE,
            banner.visibility
        )
        controller.pause().stop().destroy()
    }

    @Test
    fun 权限对象在已授权时不请求() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val shadow = Shadows.shadowOf(app) as ShadowApplication
        shadow.grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        assertTrue("已授权时不应再请求", !NotificationPermission.shouldRequest(context, permanentlyDenied = false))
        assertTrue("已授权时 shouldRequest 必须为 false", !NotificationPermission.shouldRequest(context, true))
    }

    @Test
    fun 未授权且未永久拒绝时应请求一次() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val shadow = Shadows.shadowOf(app) as ShadowApplication
        shadow.denyPermissions(Manifest.permission.POST_NOTIFICATIONS)

        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        assertTrue(
            "未授权且未永久拒绝时应允许申请",
            NotificationPermission.shouldRequest(context, permanentlyDenied = false)
        )
        assertTrue(
            "永久拒绝后不应再自动申请",
            !NotificationPermission.shouldRequest(context, permanentlyDenied = true)
        )
    }
}
