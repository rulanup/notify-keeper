package com.dsh.notifykeeper.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 按钮动作描述。
 *
 * 服务端只返回按钮描述，由客户端按接入文档的契约渲染：
 * 未知 type 静默忽略；只渲染 http/https 绝对地址；保持数组顺序；label 原样显示；
 * style 只影响配色。
 */
@Serializable
data class BriefAction(
    val type: String = "",
    val label: String = "",
    val url: String = "",
    val style: String = "",
) {
    /** 是否可以渲染：type 必须是 link，且 url 是 http/https 绝对地址。 */
    val isRenderable: Boolean
        get() = type == TYPE_LINK && isHttpUrl(url)

    /** 配色建议，未知值按 default 处理。 */
    val styleName: String
        get() = if (style == "primary" || style == "danger") style else "default"

    companion object {
        const val TYPE_LINK = "link"

        fun isHttpUrl(url: String): Boolean =
            url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)
    }
}

/** 编号要点，no 从 1 开始连续递增，顺序即重要度。 */
@Serializable
data class BriefPoint(
    @Serializable(with = FlexibleIntSerializer::class) val no: Int = 0,
    val text: String = "",
)

/** 免费资源条目，每条可带按钮。 */
@Serializable
data class BriefFreebie(
    @Serializable(with = FlexibleIntSerializer::class) val no: Int = 0,
    val title: String = "",
    val source: String = "",
    val url: String = "",
    val actions: List<BriefAction> = emptyList(),
) {
    /** 可渲染的按钮：按数组顺序过滤掉未知 type 与非 http/https 地址。 */
    val renderableActions: List<BriefAction>
        get() = actions.filter { it.isRenderable }
}

/** 当日简报。 */
@Serializable
data class Brief(
    val text: String = "",
    val points: List<BriefPoint> = emptyList(),
    val freebies: List<BriefFreebie> = emptyList(),
    @SerialName("freebies_note") val freebiesNote: String = "",
    val source: String = "",
    val model: String = "",
    @SerialName("generated_at") val generatedAt: String = "",
    val error: String = "",
) {
    /** 要点按 no 升序渲染，不做其他重排。 */
    val orderedPoints: List<BriefPoint>
        get() = points.sortedBy { it.no }

    /** 免费资源按 no 升序渲染。 */
    val orderedFreebies: List<BriefFreebie>
        get() = freebies.sortedBy { it.no }

    /** 服务端降级（rules）时给出说明。 */
    val isDegraded: Boolean get() = source == SOURCE_RULES

    /** 简报日期，取 generated_at 的日期部分。 */
    val date: String get() = generatedAt.take(10)

    /** 通知正文：总览 + 编号要点。 */
    fun notificationBody(pointCount: Int = 3): String {
        val sb = StringBuilder()
        if (text.isNotBlank()) sb.append(text.trim()).append("\n")
        orderedPoints.take(pointCount).forEach { sb.append(it.no).append(". ").append(it.text).append("\n") }
        return sb.toString().trim()
    }

    /** 通知展开后的完整内容。 */
    fun notificationExpanded(): String {
        val sb = StringBuilder()
        if (text.isNotBlank()) sb.append(text.trim()).append("\n\n")
        if (orderedPoints.isNotEmpty()) {
            sb.append("要点\n")
            orderedPoints.forEach { sb.append(it.no).append(". ").append(it.text).append("\n") }
        }
        if (orderedFreebies.isNotEmpty()) {
            sb.append("\n免费资源\n")
            orderedFreebies.forEach {
                sb.append(it.no).append(". ").append(it.title)
                if (it.source.isNotBlank()) sb.append("（").append(it.source).append("）")
                sb.append("\n")
                it.renderableActions.forEach { action -> sb.append("· ").append(action.label).append(" ").append(action.url).append("\n") }
            }
        }
        if (freebiesNote.isNotBlank()) sb.append("\n").append(freebiesNote.trim())
        if (isDegraded && error.isNotBlank()) sb.append("\n（降级：").append(error.trim()).append("）")
        return sb.toString().trim()
    }

    /** 内容指纹：只取正文与要点内容，忽略 generated_at 这类生成时间。 */
    fun fingerprint(): String {
        val basis = buildString {
            append(text.trim())
            orderedPoints.forEach { append("|").append(it.no).append(":").append(it.text.trim()) }
            orderedFreebies.forEach { append("|").append(it.no).append(":").append(it.title.trim()) }
        }
        return basis.hashCode().toUInt().toString(16).padStart(8, '0')
    }

    companion object {
        const val SOURCE_LLM = "llm"
        const val SOURCE_RULES = "rules"
    }
}
