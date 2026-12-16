package com.tcnzhou.ezstudy.ui.quiz

/** 刷题 / 背题。 */
enum class QuizMode(val label: String) {
    Practice("刷题"),
    Review("背题"),
}

/** 题目从哪来。 */
enum class QuizSource(val label: String) {
    Chapter("章节"),
    WrongBook("错题本"),
    Favorite("收藏夹"),
}

/**
 * 一次刷题的启动参数。会编进导航 route 字符串，所以要保持简单类型。
 */
data class QuizLaunch(
    val mode: QuizMode = QuizMode.Practice,
    val source: QuizSource = QuizSource.Chapter,
    val chapterId: Long = -1,
    val count: Int = 20,
    val random: Boolean = true,
    /** 做题界面筛选：题型名（如 "Single"），空 = 全部 */
    val filterType: String = "",
    /** 做题界面筛选：all / wrong / favorite / undone，空 = 全部 */
    val filterCategory: String = "",
    /** 从哪道题开始（-1 = 第一题） */
    val startQuestionId: Long = -1,
) {
    fun toRoute(): String =
        "quiz:${mode.name}:${source.name}:$chapterId:$count:${if (random) 1 else 0}:" +
            "${filterType.ifBlank { "-" }}:${filterCategory.ifBlank { "-" }}:$startQuestionId"

    companion object {
        fun fromParts(parts: List<String>): QuizLaunch {
            val mode = QuizMode.entries.firstOrNull { it.name == parts.getOrNull(1) } ?: QuizMode.Practice
            val source = QuizSource.entries.firstOrNull { it.name == parts.getOrNull(2) } ?: QuizSource.Chapter
            return QuizLaunch(
                mode = mode,
                source = source,
                chapterId = parts.getOrNull(3)?.toLongOrNull() ?: -1,
                count = parts.getOrNull(4)?.toIntOrNull() ?: 20,
                random = (parts.getOrNull(5) ?: "1") == "1",
                filterType = parts.getOrNull(6)?.takeIf { it != "-" } ?: "",
                filterCategory = parts.getOrNull(7)?.takeIf { it != "-" } ?: "",
                startQuestionId = parts.getOrNull(8)?.toLongOrNull() ?: -1,
            )
        }
    }
}

/** 主观题自评。 */
enum class SelfRating(val label: String) {
    Know("会"),
    Fuzzy("模糊"),
    Unknown("不会"),
}
