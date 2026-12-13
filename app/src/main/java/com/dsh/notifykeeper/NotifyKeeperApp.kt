package com.dsh.notifykeeper

import android.app.Application
import com.dsh.notifykeeper.notify.Notifications

class NotifyKeeperApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifications.ensureChannel(this)
    }
}
