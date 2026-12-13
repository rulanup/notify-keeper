package com.dsh.notifykeeper.notify

import android.content.Context
import com.dsh.notifykeeper.core.ApiConfig
import com.dsh.notifykeeper.core.BriefFetcher
import com.dsh.notifykeeper.core.FetchOutcome
import com.dsh.notifykeeper.core.UrlConnectionHttpFetcher
import com.dsh.notifykeeper.data.Stores

/** 拉取流程：请求接口 → 解析 → 存档 → 内容有变化则发通知。 */
object FetchRunner {

    fun run(context: Context, notify: Boolean): FetchOutcome {
        val appContext = context.applicationContext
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
