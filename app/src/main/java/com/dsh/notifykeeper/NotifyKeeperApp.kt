package com.dsh.notifykeeper

import android.app.Application
import android.util.Log
import com.dsh.notifykeeper.notify.Notifications
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NotifyKeeperApp : Application() {

    override fun onCreate() {
        super.onCreate()
        installCrashGuard()
        Notifications.ensureChannel(this)
    }

    /**
     * 兜底崩溃保护：主线程未捕获异常时写日志文件，避免直接闪退且便于事后定位。
     * 注意这里只记录不吞掉异常，交给系统默认处理（仍会结束进程），
     * 但至少把堆栈落到应用私有目录，下次启动可在界面里看到。
     */
    private fun installCrashGuard() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val stack = StringWriter().also { error.printStackTrace(PrintWriter(it)) }.toString()
                val dir = File(filesDir, "notifykeeper")
                dir.mkdirs()
                val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
                File(dir, "crash-$stamp.log").writeText(
                    "time=" + Date() + "\nthread=" + thread.name + "\n\n" + stack
                )
            }
            defaultHandler?.uncaughtException(thread, error)
        }
    }
}
