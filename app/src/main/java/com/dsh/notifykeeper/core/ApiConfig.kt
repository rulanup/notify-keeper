package com.dsh.notifykeeper.core

/**
 * 接口配置（写死）。
 *
 * 把 BASE_URL 换成你的服务地址即可；客户端路径按接入文档固定，不随地址变化。
 */
object ApiConfig {
    /** 服务基地址（写死）。 */
    const val BASE_URL = "https://xx.guili.xyz"

    /** 当日简报。 */
    const val BRIEF_PATH = "/api/v1/brief"

    /** 连接超时（毫秒）。 */
    const val CONNECT_TIMEOUT_MS = 10_000

    /** 读取超时（毫秒）。 */
    const val READ_TIMEOUT_MS = 20_000

    fun briefUrl(): String = BASE_URL + BRIEF_PATH
}
