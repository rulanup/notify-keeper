package com.dsh.notifykeeper.core

/** 把简报历史导出为 CSV。 */
object CsvExporter {
    const val HEADER = "date,kind,no,text,title,source,url,actions"

    fun toCsv(briefs: List<Brief>): String {
        val sb = StringBuilder()
        sb.append(HEADER).append('\n')
        for (brief in briefs) {
            val date = brief.generatedAt.take(10)
            for (point in brief.orderedPoints) {
                sb.append(escape(date)).append(',')
                sb.append("point,")
                sb.append(point.no).append(',')
                sb.append(escape(point.text)).append(",,,")
                sb.append('\n')
            }
            for (freebie in brief.orderedFreebies) {
                sb.append(escape(date)).append(',')
                sb.append("freebie,")
                sb.append(freebie.no).append(',')
                sb.append(escape(freebie.title)).append(',')
                sb.append(escape(freebie.source)).append(',')
                sb.append(escape(freebie.url)).append(',')
                sb.append(escape(freebie.renderableActions.joinToString("|") { it.label + "=" + it.url }))
                sb.append('\n')
            }
        }
        return sb.toString()
    }

    /** 含逗号、引号或换行的字段需要加引号，内部引号翻倍。 */
    private fun escape(value: String): String {
        val mustQuote = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        val escaped = value.replace("\"", "\"\"")
        return if (mustQuote) "\"$escaped\"" else escaped
    }
}
