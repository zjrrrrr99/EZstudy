package com.tcnzhou.ezstudy.data.importer

import com.tcnzhou.ezstudy.data.model.QuestionType

/**
 * 两版配对补答案。
 *
 * 场景：老师发了一份无答案卷子 + 一份有答案卷子。分别解析后，
 * 按题干相似度把答案搬到无答案的那份上，省掉手工对答案。
 *
 * 相似度用「字符二元组 Jaccard」，对 OCR 的错字、标点差异比较宽容：
 * - ≥0.90 直接补
 * - 0.75–0.90 也补，但计入"建议抽查"
 * - <0.75 视为没匹配上，不动原题
 */
object AnswerMatcher {

    const val AUTO_THRESHOLD = 0.90
    const val MAYBE_THRESHOLD = 0.75

    private val whitespace = Regex("\\s+")
    private val punctuation = Regex("[，。、；：！？,.;:!?\"'（）()\\[\\]【】<>《》·…—－_丨|]")

    fun normalize(text: String): String = text
        .replace(whitespace, "")
        .replace(punctuation, "")
        .lowercase()

    private fun bigrams(text: String): Set<String> =
        if (text.length < 2) {
            if (text.isEmpty()) emptySet() else setOf(text)
        } else {
            (0..text.length - 2).map { text.substring(it, it + 2) }.toSet()
        }

    fun similarity(a: String, b: String): Double {
        val na = normalize(a)
        val nb = normalize(b)
        if (na.isEmpty() || nb.isEmpty()) return 0.0
        if (na == nb) return 1.0
        val ga = bigrams(na)
        val gb = bigrams(nb)
        if (ga.isEmpty() || gb.isEmpty()) return 0.0
        val intersection = ga.count { it in gb }
        val union = ga.size + gb.size - intersection
        return if (union == 0) 0.0 else intersection.toDouble() / union
    }

    data class Result(
        val questions: List<ParsedQuestion>,
        val matched: Int,
        val lowConfidence: Int,
        val matchedByQuestion: Map<Int, Double>,
    )

    /**
     * 用 [answers] 给 [questions] 补答案。返回补完的题和统计。
     * 已自带答案的题不会被覆盖。
     */
    fun fill(questions: List<ParsedQuestion>, answers: List<ParsedQuestion>): Result {
        if (answers.isEmpty()) {
            return Result(questions, matched = 0, lowConfidence = 0, matchedByQuestion = emptyMap())
        }
        var matched = 0
        var low = 0
        val scores = mutableMapOf<Int, Double>()

        val filled = questions.mapIndexed { index, question ->
            // 已经有答案就不动
            if (question.answer.isNotBlank() && question.type.autoGraded) return@mapIndexed question

            var best: ParsedQuestion? = null
            var bestScore = 0.0
            answers.forEach { candidate ->
                if (candidate.answer.isBlank() && candidate.correctLabels.isEmpty()) return@forEach
                val score = similarity(question.stem, candidate.stem)
                if (score > bestScore) {
                    bestScore = score
                    best = candidate
                }
            }

            val answer = best
            if (answer == null || bestScore < MAYBE_THRESHOLD) return@mapIndexed question

            matched += 1
            scores[index] = bestScore
            if (bestScore < AUTO_THRESHOLD) low += 1

            val inferredType = when {
                question.type.hasOptions -> question.type
                answer.correctLabels.isEmpty() -> question.type
                answer.correctLabels.size > 1 -> QuestionType.Multiple
                else -> QuestionType.Single
            }

            question.copy(
                type = inferredType,
                answer = answer.answer,
                correctLabels = answer.correctLabels,
                analysis = question.analysis.ifBlank { answer.analysis },
                issues = question.issues.filterNot { it.startsWith("缺答案") },
            )
        }

        return Result(
            questions = filled,
            matched = matched,
            lowConfidence = low,
            matchedByQuestion = scores,
        )
    }
}
