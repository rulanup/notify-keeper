package com.dsh.notifykeeper.core

import kotlinx.serialization.Serializable

/**
 * 应用配置。
 *
 * @param token 可选鉴权令牌，填了会作为 Authorization 请求头发送
 * @param notifyHour 每日自动拉取通知的小时
 * @param notifyMinute 每日自动拉取通知的分钟
 * @param autoFetchEnabled 是否开启每日定时拉取
 * @param lastNotifiedFingerprint 最近一次已通知的简报内容指纹，用于去重
 * @param lastFetchAtMillis 最近一次拉取时间
 * @param lastErrorMessage 最近一次失败原因
 */
@Serializable
data class AppConfig(
    val token: String = "",
    val notifyHour: Int = 9,
    val notifyMinute: Int = 0,
    val autoFetchEnabled: Boolean = true,
    val lastNotifiedFingerprint: String = "",
    val lastFetchAtMillis: Long = 0L,
    val lastErrorMessage: String = "",
)
