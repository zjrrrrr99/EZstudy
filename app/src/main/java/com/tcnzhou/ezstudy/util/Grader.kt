package com.tcnzhou.ezstudy.util

import com.tcnzhou.ezstudy.data.model.QuestionType

/**
 * 判分。规则见 docs/02-技术方案.md §7。
 *
 * 规范化策略（填空题必需，客观题也统一走一遍更稳）：
 * - 去首尾空白、去所有空白字符
 * - 全角数字/字母转半角
 * - 去掉中英文标点
 * - 忽略大小写
 */
object Grader {

    private val whitespace = Regex("\\s+")
    private val punctuation = Regex("[，。、；：！？,.;:!?\"'（）()\\[\\]【】<>《》·—…]")

    fun normalize(raw: String): String {
        val halfWidth = StringBuilder()
        raw.forEach { ch ->
            when (ch) {
                in '！'..'～' -> halfWidth.append((ch.code - 0xFEE0).toChar()) // 全角 ASCII → 半角
                '\u3000' -> halfWidth.append(' ')
                else -> halfWidth.append(ch)
            }
        }
        return halfWidth.toString()
            .trim()
            .replace(whitespace, "")
            .replace(punctuation, "")
            .lowercase()
    }

    /** 多选答案按字母排序后再比，避免 ABC / CBA 判错。 */
    private fun sortedLetters(text: String): String =
        normalize(text).toCharArray().sorted().joinToString("")

    /** 填空答案支持用 | 或 ｜ 分隔多个可接受答案。 */
    fun acceptableAnswers(answer: String): List<String> =
        answer.split('|', '｜').map { it.trim() }.filter { it.isNotEmpty() }

    /**
     * 客观题判分。主观题（简答/计算）不走这里，由用户自评。
     */
    fun isCorrect(
        type: QuestionType,
        correctAnswer: String,
        userAnswer: String,
    ): Boolean {
        if (userAnswer.isBlank()) return false
        return when (type) {
            QuestionType.Single, QuestionType.Judge ->
                normalize(correctAnswer) == normalize(userAnswer)

            QuestionType.Multiple ->
                sortedLetters(correctAnswer) == sortedLetters(userAnswer)

            QuestionType.Blank ->
                acceptableAnswers(correctAnswer).any { normalize(it) == normalize(userAnswer) }

            QuestionType.Short, QuestionType.Calc -> false
        }
    }

    /** 判断题答案统一成「对 / 错」。 */
    fun judgeLabel(answer: String): String =
        when (normalize(answer)) {
            "对", "正确", "true", "t", "1", "√", "yes" -> "对"
            else -> "错"
        }
}
