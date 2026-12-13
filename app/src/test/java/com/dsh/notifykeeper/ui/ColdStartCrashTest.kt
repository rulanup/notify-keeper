package com.dsh.notifykeeper.ui

import android.os.Build
import androidx.test.core.app.ApplicationProvider
import com.dsh.notifykeeper.core.AppConfig
import com.dsh.notifykeeper.data.Stores
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/**
 * 复现「打开即闪退」：按真机冷启动路径启动 Activity 并让主线程 Looper 跑完，
 * 任何未捕获异常都会在此暴露。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.UPSIDE_DOWN_CAKE], qualifiers = "w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ColdStartCrashTest {

    @Test
    fun 冷启动不应抛异常() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        Stores.briefStore(context).clear()
        Stores.configStore(context).save(AppConfig())

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        ShadowLooper.idleMainLooper()
        // 触发一次完整的布局与绘制，捕获 inflate/measure 阶段的问题
        val root = controller.get().findViewById<android.view.View>(android.R.id.content)
        root.measure(
            android.view.View.MeasureSpec.makeMeasureSpec(1080, android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec(2340, android.view.View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, 1080, 2340)
        ShadowLooper.idleMainLooper()
        controller.pause().stop().destroy()
    }

    @Test
    fun 冷启动并自动拉取不应抛异常() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        Stores.briefStore(context).clear()
        Stores.configStore(context).save(AppConfig())

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        // 首次启动会 post 自动拉取，跑几轮 Looper 让它执行
        repeat(5) { ShadowLooper.idleMainLooper() }
        controller.pause().stop().destroy()
    }
}
