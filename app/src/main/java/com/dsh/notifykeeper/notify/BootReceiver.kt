package com.dsh.notifykeeper.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dsh.notifykeeper.data.Stores

/** 开机后重新登记每日拉取。 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val config = Stores.configStore(context).load()
        if (config.autoFetchEnabled) {
            FetchScheduler.scheduleNext(context, config)
        }
    }
}
