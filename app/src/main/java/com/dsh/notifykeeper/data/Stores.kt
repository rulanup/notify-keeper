package com.dsh.notifykeeper.data

import android.content.Context
import com.dsh.notifykeeper.core.AppConfigStore
import com.dsh.notifykeeper.core.BriefStore
import java.io.File

/** 把核心层的纯 Kotlin 存储绑定到应用的私有目录。 */
object Stores {
    private const val DATA_DIR = "notifykeeper"

    fun configStore(context: Context): AppConfigStore =
        AppConfigStore(File(File(context.filesDir, DATA_DIR), "config.json"))

    fun briefStore(context: Context): BriefStore =
        BriefStore(File(context.filesDir, DATA_DIR))
}
