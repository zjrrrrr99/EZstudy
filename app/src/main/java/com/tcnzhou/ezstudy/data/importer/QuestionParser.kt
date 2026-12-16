package com.tcnzhou.ezstudy.data.importer

import com.tcnzhou.ezstudy.data.model.QuestionType

/**
 * 一道解析出来的题（还没入库）。
 *
 * @param options 按 A/B/C/D 顺序的选项内容，没有选项的题型为空
 * @param correctLabels 正确选项字母集合（单选/多选）
 * @param answer 最终答案：单选多选是字母串（如 ABC），判断是「对/错」，填空/简答是原文
 * @param issues 缺字段等警告，非空表示需要人工确认
 */
data class ParsedQuestion(
    val type: QuestionType,
    val stem: String,
    val options: List<String> = emptyList(),
    val correctLabels: Set<String> = emptySet(),
    val answer: String = "",
    val analysis: String = "",
    val issues: List<String> = emptyList(),
) {
    val usable: Boolean get() = issues.isEmpty()
}

/**
 * 文本题库解析器。规则来自 docs/05-测试素材分析.md 里对真实素材的分析：
 *
 * - 题号：`1.` / `1、` / `1．`
 * - 选项：`A.` 开头；**支持一行两个选项**（纸卷实拍常见 `A. … B. …`）
 * - 答案：`✅ 答案：C`（带 emoji、全角冒号）
 * - 解析：`解析：…`
 * - 题型标题：`一、单项选择题（每题 0.5 分，共 10 分）`
 * - 噪音：`<水印>`、页眉 QQ 号、纯页码
 *
 * 解析不出答案的题不会丢，会带上 `issues` 交给人工确认。
 */
object QuestionParser {

    private val questionStart = Regex("""^\s*(\d{1,3})\s*[.、．)]\s*(.*)$""")
    private val optionStart = Regex("""^\s*([A-H])\s*[.、．)]\s*(.*)$""")
    private val optionAnywhere = Regex("""([A-H])\s*[.、．)]\s*(.*?)(?=\s+[A-H]\s*[.、．)]|$)""")
    private val answerLine = Regex("""^\s*[✅✔✓√\s]*答案\s*[:：]\s*(.*)$""")
    private val analysisLine = Regex("""^\s*解析\s*[:：]\s*(.*)$""")
    private val sectionLine = Regex("""^\s*[一二三四五六七八九十]+\s*[、.．]\s*(.*)$""")
    private val pageNumber = Regex("""^[-—\s]*\d{1,3}[-—\s]*$""")
    private val qqNumber = Regex("""^\d{5,}$""")

    private val watermarkKeywords = listOf(
        "真题王", "汇编出品", "扫码", "关注公众号", "微信号", "淘宝", "店铺", "QQ群",
    )

    fun parse(raw: String): List<ParsedQuestion> {
        val lines = raw.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        val result = mutableListOf<ParsedQuestion>()

        var current: Builder? = null
        var sectionType = QuestionType.Single
        var lastWasAnswer = false

        fun flush() {
            current?.let { result += it.build() }
            current = null
            lastWasAnswer = false
        }

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            if (isNoise(line)) continue

            // 题型标题：切换默认题型，并结束上一题
            val section = sectionLine.matchEntire(line)
            if (section != null) {
                sectionType = typeFromSection(section.groupValues[1])
                flush()
                continue
            }

            // 答案行
            val answer = answerLine.matchEntire(line)
            if (answer != null) {
                current?.let {
                    it.answer = answer.groupValues[1].trim()
                    lastWasAnswer = true
                }
                continue
            }

            // 解析行
            val analysis = analysisLine.matchEntire(line)
            if (analysis != null) {
                current?.let {
                    it.analysis = analysis.groupValues[1].trim()
                    lastWasAnswer = false
                }
                continue
            }

            // 新题开始
            val start = questionStart.matchEntire(line)
            if (start != null) {
                flush()
                current = Builder(type = sectionType, stem = start.groupValues[2].trim())
                continue
            }

            val builder = current ?: continue

            // 选项：一行可能有两个
            if (optionStart.containsMatchIn(line)) {
                val found = optionAnywhere.findAll(line).toList()
                if (found.isNotEmpty()) {
                    found.forEach { match -> builder.options += match.groupValues[2].trim() }
                    lastWasAnswer = false
                    continue
                }
            }

            // 续行：接到答案、最后一个选项、或题干
            when {
                lastWasAnswer -> builder.answer = (builder.answer + " " + line).trim()
                builder.options.isNotEmpty() -> {
                    val last = builder.options.last()
                    builder.options = builder.options.dropLast(1) + (last + line).trim()
                }

                else -> builder.stem = (builder.stem + "\n" + line).trim()
            }
        }
        flush()
        return result
    }

    private fun isNoise(line: String): Boolean {
        if (qqNumber.matches(line)) return true
        if (pageNumber.matches(line)) return true
        return watermarkKeywords.any { line.contains(it) }
    }

    private fun typeFromSection(title: String): QuestionType = when {
        title.contains("多选") || title.contains("多项选择") -> QuestionType.Multiple
        title.contains("判断") -> QuestionType.Judge
        title.contains("填空") -> QuestionType.Blank
        title.contains("计算") || title.contains("论述") || title.contains("分析") -> QuestionType.Calc
        title.contains("简答") || title.contains("名词解释") || title.contains("概念") -> QuestionType.Short
        else -> QuestionType.Single
    }

    private class Builder(
        val type: QuestionType,
        var stem: String,
    ) {
        var options: List<String> = emptyList()
        var answer: String = ""
        var analysis: String = ""

        fun build(): ParsedQuestion {
            val answerText = answer.trim()

            val correctLabels: Set<String> = when (type) {
                QuestionType.Single, QuestionType.Multiple ->
                    answerText.uppercase().filter { it in 'A'..'H' }.map { it.toString() }.toSet()

                QuestionType.Judge -> setOf(
                    if (answerText.contains("对") ||
                        answerText.contains("正确") ||
                        answerText.equals("T", ignoreCase = true) ||
                        answerText.equals("√", ignoreCase = true)
                    ) {
                        "对"
                    } else {
                        "错"
                    },
                )

                else -> emptySet()
            }

            val issues = buildList {
                if (stem.isBlank()) add("缺题干")
                if (type.hasOptions) {
                    if (options.size < 2) add("选项不足（${options.size} 个）")
                    if (correctLabels.isEmpty()) add("缺答案")
                } else if (answerText.isBlank()) {
                    add("缺答案")
                }
            }

            val finalAnswer = when (type) {
                QuestionType.Single, QuestionType.Multiple -> correctLabels.sorted().joinToString("")
                QuestionType.Judge -> correctLabels.firstOrNull().orEmpty()
                else -> answerText
            }

            return ParsedQuestion(
                type = type,
                stem = stem.trim(),
                options = options.map { it.trim() },
                correctLabels = correctLabels,
                answer = finalAnswer,
                analysis = analysis.trim(),
                issues = issues,
            )
        }
    }
}
