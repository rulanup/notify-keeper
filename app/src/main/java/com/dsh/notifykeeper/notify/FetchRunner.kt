package com.dsh.notifykeeper.notify

import android.content.Context
import android.util.Log
import com.dsh.notifykeeper.core.ApiConfig
import com.dsh.notifykeeper.core.BriefFetcher
import com.dsh.notifykeeper.core.FetchOutcome
import com.dsh.notifykeeper.core.UrlConnectionHttpFetcher
import com.dsh.notifykeeper.data.Stores

/** 拉取流程：请求接口 → 解析 → 存档 → 内容有变化则发通知。 */
object FetchRunner {
    private const val TAG = "FetchRunner"

    fun run(context: Context, notify: Boolean): FetchOutcome {
        val appContext = context.applicationContext
        return try {
            doRun(appContext, notify)
        } catch (e: Exception) {
            // 后台线程里未捕获的异常会杀掉整个进程（表现为闪退），这里必须兜住
            Log.e(TAG, "拉取流程异常", e)
            FetchOutcome.Failed(e.message ?: e.javaClass.simpleName)
        }
    }

    private fun doRun(appContext: Context, notify: Boolean): FetchOutcome {
        val configStore = Stores.configStore(appContext)
        val config = configStore.load()
        val briefStore = Stores.briefStore(appContext)
        val previous = briefStore.load().firstOrNull()

        val outcome = BriefFetcher(UrlConnectionHttpFetcher()).fetch(
            url = ApiConfig.briefUrl(),
            token = config.token,
            previous = previous,
        )

        when (outcome) {
            is FetchOutcome.Success -> {
                briefStore.add(outcome.brief)
                if (notify && outcome.isNewContent) {
                    Notifications.postBrief(appContext, outcome.brief)
                }
                configStore.save(
                    config.copy(
                        lastFetchAtMillis = System.currentTimeMillis(),
                        lastErrorMessage = "",
                        lastNotifiedFingerprint = if (outcome.isNewContent) {
                            outcome.brief.fingerprint()
                        } else {
                            config.lastNotifiedFingerprint
                        },
                    )
                )
            }

            is FetchOutcome.Failed -> {
                configStore.save(
                    config.copy(
                        lastFetchAtMillis = System.currentTimeMillis(),
                        lastErrorMessage = outcome.message,
                    )
                )
            }
        }

        return outcome
    }
}
