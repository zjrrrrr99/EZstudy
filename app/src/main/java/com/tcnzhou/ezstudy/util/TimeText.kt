package com.tcnzhou.ezstudy.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** 作业时间显示：倒计时、截止时间、颜色分级。 */
object TimeText {

    private const val MINUTE = 60_000L
    private const val HOUR = 60 * MINUTE
    private const val DAY = 24 * HOUR

    /** "12-15 23:59" */
    fun dueLabel(dueAt: Long): String =
        SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(dueAt))

    /** "2026-12-15 23:59"（写入日历/闹钟时用全量） */
    fun fullLabel(dueAt: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(dueAt))

    /** "还有 2 天 3 小时" / "已逾期 1 小时 5 分" */
    fun countdown(dueAt: Long, now: Long = System.currentTimeMillis()): String {
        val diff = dueAt - now
        return if (diff >= 0) {
            "还有 ${humanize(diff)}"
        } else {
            "已逾期 ${humanize(-diff)}"
        }
    }

    private fun humanize(millis: Long): String {
        if (millis < MINUTE) return "不到 1 分钟"
        val days = millis / DAY
        val hours = (millis % DAY) / HOUR
        val minutes = (millis % HOUR) / MINUTE
        return buildList {
            if (days > 0) add("$days 天")
            if (hours > 0) add("$hours 小时")
            if (days == 0L && minutes > 0) add("$minutes 分钟")
        }.joinToString(" ")
    }

    /** 0 逾期 / 1 紧急 / 2 临近 / 3 正常，用于颜色分级 */
    fun urgency(dueAt: Long, now: Long = System.currentTimeMillis()): Int {
        val diff = dueAt - now
        return when {
            diff < 0 -> 0
            diff < 3 * HOUR -> 1
            diff < DAY -> 2
            else -> 3
        }
    }

    /** 今晚 23:59 */
    fun tonight(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    /** 从"还有 N 小时"换算截止时间 */
    fun afterHours(hours: Double): Long =
        System.currentTimeMillis() + (hours * HOUR).toLong()

    /** 只改日期，保留原来的时分 */
    fun mergeDate(originalMillis: Long, newDateMillis: Long): Long {
        val date = Calendar.getInstance().apply { timeInMillis = newDateMillis }
        val time = Calendar.getInstance().apply { timeInMillis = originalMillis }
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, date.get(Calendar.YEAR))
            set(Calendar.MONTH, date.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, date.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, time.get(Calendar.HOUR_OF_DAY))
            set(Calendar.MINUTE, time.get(Calendar.MINUTE))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    /** 只改时分，保留原来的日期 */
    fun mergeTime(originalMillis: Long, hour: Int, minute: Int): Long =
        Calendar.getInstance().apply {
            timeInMillis = originalMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    fun hourOf(millis: Long): Int =
        Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.HOUR_OF_DAY)

    fun minuteOf(millis: Long): Int =
        Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.MINUTE)

    /** 本机当天 0 点（毫秒）。今日统计的边界。 */
    fun startOfToday(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    /** "14:22:03" */
    fun clockLabel(millis: Long): String =
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(millis))

    /** 答题时长的紧凑显示："8s" / "12m" / "1h05m"（不足 1 分钟显示秒，避免 0m 看着像没计时） */
    fun durationShort(millis: Long): String {
        if (millis < MINUTE) return "${millis / 1000}s"
        val totalMinutes = millis / MINUTE
        return if (totalMinutes < 60) {
            "${totalMinutes}m"
        } else {
            val hours = totalMinutes / 60
            val minutes = totalMinutes % 60
            "${hours}h${minutes.toString().padStart(2, '0')}m"
        }
    }
}
