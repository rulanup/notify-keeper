package com.dsh.notifykeeper.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Build
import android.view.View
import androidx.test.core.app.ApplicationProvider
import com.dsh.notifykeeper.core.AppConfig
import com.dsh.notifykeeper.core.Brief
import com.dsh.notifykeeper.core.BriefAction
import com.dsh.notifykeeper.core.BriefFreebie
import com.dsh.notifykeeper.core.BriefPoint
import com.dsh.notifykeeper.data.Stores
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File

/** 把主界面渲染成 PNG，便于人工确认视觉效果（无模拟器环境下的替代方案）。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.UPSIDE_DOWN_CAKE], qualifiers = "w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivityScreenshotTest {

    private fun render(name: String, seed: Boolean) {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        Stores.briefStore(context).clear()
        Stores.configStore(context).save(AppConfig(lastFetchAtMillis = 1797170000000L))

        if (seed) {
            Stores.briefStore(context).save(
                listOf(
                    Brief(
                        text = "前沿AI安全监管升温，OpenAI营收与新模型动态突出。",
                        points = listOf(
                            BriefPoint(no = 1, text = "OpenAI与Anthropic被指一边呼吁减速一边发新模型，前安全员工推动立法放缓前沿AI开发。"),
                            BriefPoint(no = 2, text = "OpenAI开始推出GPT-6.3 Astra，称其更高效并原生理解视频和音频。"),
                            BriefPoint(no = 3, text = "OpenAI被曝11月未完成多数营收目标，收入出现明显放缓。"),
                            BriefPoint(no = 4, text = "英国AISI发布前沿AI模型安全开发技术指南。"),
                        ),
                        freebies = listOf(
                            BriefFreebie(
                                no = 1,
                                title = "DeepSeek API Pricing 2026: $0.15/1M Off-Peak",
                                source = "Google News·免费 AI 资源",
                                url = "https://example.com/a",
                                actions = listOf(
                                    BriefAction(type = "link", label = "直达", url = "https://example.com/a", style = "primary")
                                ),
                            ),
                            BriefFreebie(
                                no = 2,
                                title = "89 Free AI APIs: 458 Models + Claude Code",
                                source = "Google News·免费 AI 资源",
                                url = "https://example.com/b",
                                actions = listOf(
                                    BriefAction(type = "link", label = "直达", url = "https://example.com/b", style = "default")
                                ),
                            ),
                        ),
                        freebiesNote = "免费资源集中在Fello AI的DeepSeek、Kimi等定价指南，以及explainx.ai的89个免费API、458个模型清单。",
                        source = "llm",
                        model = "hy4flash-free",
                        generatedAt = "2026-12-13T14:31:53Z",
                    )
                )
            )
        }

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        ShadowLooper.idleMainLooper()

        val root: View = activity.findViewById(android.R.id.content)
        val width = 1080
        val height = 2340
        root.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, width, height)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        root.draw(canvas)

        val out = File("/tmp/shots/$name.png")
        out.parentFile.mkdirs()
        out.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SAVED " + out.absolutePath + " size=" + out.length())

        controller.pause().stop().destroy()
    }

    @Test
    fun 渲染有内容的主界面() {
        render("main_with_content", true)
    }

    @Test
    fun 渲染空状态主界面() {
        render("main_empty", false)
    }
}
