package com.dsh.notifykeeper.ui

import android.Manifest
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * 通知权限的判定与请求策略（纯逻辑，便于单元测试）。
 *
 * 规则：
 * - Android 13 以下不需要通知权限；
 * - 已授权则不再请求；
 * - 用户拒绝后若系统不再显示弹框（勾选「不再询问」），不再反复申请，改为引导去系统设置开启；
 * - 其余情况才发起一次请求。
 *
 * 「是否请求过」由 [Prefs] 记录：系统接口 shouldShowRequestPermissionRationale 在从未请求过时同样返回 false，
 * 不能单靠它判断「不再询问」。
 */
object NotificationPermission {

    private const val PREFS_NAME = "notifykeeper_permission"
    private const val KEY_REQUESTED = "notification_permission_requested"

    /** 是否处于需要申请通知权限的系统版本。 */
    fun requiresPermission(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    /** 当前是否已获得通知权限。 */
    fun hasPermission(context: Context): Boolean {
        if (!requiresPermission()) return true
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    /** 是否已经发起过一次权限请求。 */
    fun hasRequestedBefore(context: Context): Boolean =
        prefs(context).getBoolean(KEY_REQUESTED, false)

    /** 标记已发起过请求。 */
    fun markRequested(context: Context) {
        prefs(context).edit().putBoolean(KEY_REQUESTED, true).apply()
    }

    /**
     * 用户拒绝后系统是否不再弹框（勾选了「不再询问」）。
     * 只有「请求过 + 系统不再显示 rationale」才算永久拒绝。
     */
    fun isPermanentlyDenied(context: Context): Boolean {
        if (!requiresPermission()) return false
        if (hasPermission(context)) return false
        if (!hasRequestedBefore(context)) return false
        val activity = context as? android.app.Activity ?: return false
        return !activity.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
    }

    /**
     * 是否应该发起权限请求。
     *
     * @param permanentlyDenied 用户此前拒绝并选择了「不再询问」，此时系统也不会再弹框。
     */
    fun shouldRequest(context: Context, permanentlyDenied: Boolean): Boolean {
        if (!requiresPermission()) return false
        if (hasPermission(context)) return false
        if (permanentlyDenied) return false
        return true
    }

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
