package com.tcnzhou.ezstudy.data.model

/**
 * 六种题型。`name` 直接存进数据库，**不要改枚举名**，否则旧数据读不出来。
 *
 * @param label 界面显示名
 * @param hasOptions 是否需要 A/B/C/D 选项
 * @param autoGraded 是否能自动判分（false = 主观题，只能自评）
 */
enum class QuestionType(
    val label: String,
    val hasOptions: Boolean,
    val autoGraded: Boolean,
) {
    Single("单选", true, true),
    Multiple("多选", true, true),
    Judge("判断", false, true),
    Blank("填空", false, true),
    Short("简答", false, false),
    Calc("计算/论述", false, false);

    companion object {
        fun fromName(name: String): QuestionType =
            entries.firstOrNull { it.name == name } ?: Single
    }
}
