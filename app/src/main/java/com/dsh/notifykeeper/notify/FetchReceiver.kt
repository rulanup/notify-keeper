package com.dsh.notifykeeper.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dsh.notifykeeper.data.Stores

/** 定时任务到点：重新登记下一次，并在后台线程完成拉取。 */
class FetchReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val config = Stores.configStore(appContext).load()
        if (config.autoFetchEnabled) {
            FetchScheduler.scheduleNext(appContext, config)
        }

        val pendingResult = goAsync()
        Thread {
            try {
                FetchRunner.run(appContext, notify = true)
            } finally {
                pendingResult.finish()
            }
        }.start()
    }
}
