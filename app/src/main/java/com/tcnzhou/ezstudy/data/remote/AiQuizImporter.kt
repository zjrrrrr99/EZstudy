package com.tcnzhou.ezstudy.data.remote

import android.content.Context
import android.net.Uri
import com.tcnzhou.ezstudy.data.importer.ParsedQuestion
import com.tcnzhou.ezstudy.data.model.QuestionType
import com.tcnzhou.ezstudy.util.ImageBase64
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 用大模型视觉能力把图片拆成结构化题目（P3b-3）。
 *
 * 走 OpenAI 兼容协议（`/chat/completions` + `image_url`），
 * 所以换服务商只要改设置里的 Base URL / Key / 模型名，不用改代码。
 */
class AiQuizImporter(
    private val baseUrl: String,
    private val apiKey: String,
    private val model: String,
) {

    sealed interface Result {
        data class Success(val questions: List<ParsedQuestion>) : Result
        data class Failure(val message: String) : Result
    }

    suspend fun extractFromImage(context: Context, uri: Uri): Result = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.Failure("还没填 API Key，去「我的 → AI 接入设置」填一下")
        }
        if (baseUrl.isBlank() || model.isBlank()) {
            return@withContext Result.Failure("Base URL 或模型名是空的，去设置里补上")
        }

        val imageBase64 = try {
            ImageBase64.fromUri(context, uri)
        } catch (e: Exception) {
            return@withContext Result.Failure("图片处理失败：${e.message}")
        }

        val endpoint = baseUrl.trimEnd('/') + "/chat/completions"
        val connection = try {
            (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 60_000
                readTimeout = 120_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $apiKey")
            }
        } catch (e: Exception) {
            return@withContext Result.Failure("连不上服务：${e.message}")
        }

        try {
            connection.outputStream.use { it.write(buildRequestBody(imageBase64).toByteArray()) }
            val code = connection.responseCode
            val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use(BufferedReader::readText).orEmpty()

            if (code !in 200..299) {
                return@withContext Result.Failure(explainHttpError(code, body))
            }

            val choice = runCatching {
                JSONObject(body).getJSONArray("choices").getJSONObject(0)
            }.getOrElse { return@withContext Result.Failure("返回格式不认识：${body.take(200)}") }

            val finishReason = choice.optString("finish_reason")
            val content = runCatching {
                choice.getJSONObject("message").getString("content")
            }.getOrElse { return@withContext Result.Failure("返回里没有 content：${body.take(200)}") }

            if (finishReason == "length") {
                return@withContext Result.Failure(
                    "模型输出被截断（推理占满了 token 额度）。建议：一次只识别半页题，或换成不带推理的视觉模型",
                )
            }

            val questions = runCatching { parseQuestions(content) }.getOrElse {
                return@withContext Result.Failure("模型返回的不是合法 JSON：${content.take(200)}")
            }
            if (questions.isEmpty()) {
                return@withContext Result.Failure(
                    "模型没识别出题目。原始回复前 300 字：${content.take(300)}",
                )
            }
            Result.Success(questions)
        } catch (e: Exception) {
            Result.Failure("请求失败：${e.message}")
        } finally {
            connection.disconnect()
        }
    }

    private fun buildRequestBody(imageBase64: String): String {
        val content = JSONArray().apply {
            put(JSONObject().apply {
                put("type", "text")
                put("text", PROMPT)
            })
            put(JSONObject().apply {
                put("type", "image_url")
                put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$imageBase64"))
            })
        }
        val messages = JSONArray().apply {
            put(JSONObject().apply {
                put("role", "user")
                put("content", content)
            })
        }
        return JSONObject().apply {
            put("model", model)
            put("temperature", 0)
            // 这个模型带推理：实测 4000 tokens 里 3400+ 用于 reasoning，正文会被截断。
            // 所以必须给足预算，并在下面检查 finish_reason。
            put("max_tokens", MAX_TOKENS)
            put("messages", messages)
        }.toString()
    }

    private fun explainHttpError(code: Int, body: String): String = when (code) {
        401, 403 -> "Key 无效或没权限（HTTP $code）"
        404 -> "接口地址不对（HTTP 404），检查 Base URL 是否要带 /v1"
        429 -> "请求太频繁或额度用完（HTTP 429）"
        in 500..599 -> "服务端错误（HTTP $code）"
        else -> "请求失败（HTTP $code）：${body.take(200)}"
    }

    private fun parseQuestions(raw: String): List<ParsedQuestion> {
        val json = raw.trim()
            .removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val start = json.indexOfFirst { it == '[' || it == '{' }
        if (start < 0) return emptyList()
        val cleaned = json.substring(start)

        val array = if (cleaned.startsWith("[")) {
            JSONArray(cleaned)
        } else {
            val obj = JSONObject(cleaned)
            obj.optJSONArray("questions") ?: JSONArray().put(obj)
        }

        val result = mutableListOf<ParsedQuestion>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val stem = item.optString("stem").trim()
            if (stem.isEmpty()) continue

            val typeText = item.optString("type")
            val rawOptions = item.optJSONArray("options")?.let { arr ->
                (0 until arr.length()).map { arr.optString(it) }
            } ?: emptyList()

            val answerText = item.optString("answer").trim()
            val type = resolveType(typeText, rawOptions.size, answerText)

            val options = rawOptions.map { stripOptionPrefix(it) }
            val correctLabels = if (type.hasOptions) {
                answerText.uppercase().filter { it in 'A'..'H' }.map { it.toString() }.toSet()
            } else {
                emptySet()
            }
            val answer = when (type) {
                QuestionType.Single, QuestionType.Multiple -> correctLabels.sorted().joinToString("")
                QuestionType.Judge -> if (answerText.contains("对") || answerText.contains("正确")) "对" else "错"
                else -> answerText
            }

            val issues = buildList {
                if (type.hasOptions) {
                    if (options.size < 2) add("选项不足（${options.size} 个）")
                    if (correctLabels.isEmpty()) add("缺答案")
                } else if (answer.isEmpty()) {
                    add("缺答案")
                }
            }

            result += ParsedQuestion(
                type = type,
                stem = stem,
                options = options,
                correctLabels = correctLabels,
                answer = answer,
                analysis = item.optString("analysis").trim(),
                issues = issues,
            )
        }
        return result
    }

    private fun stripOptionPrefix(text: String): String =
        text.trim().replace(Regex("^[A-Ha-h]\\s*[.、．)]\\s*"), "")

    private fun resolveType(typeText: String, optionCount: Int, answerText: String): QuestionType {
        val t = typeText.replace("题", "")
        return when {
            t.contains("多选") || t.contains("多项") -> QuestionType.Multiple
            t.contains("判断") -> QuestionType.Judge
            t.contains("填空") -> QuestionType.Blank
            t.contains("计算") || t.contains("论述") || t.contains("分析") -> QuestionType.Calc
            t.contains("简答") || t.contains("名词解释") || t.contains("问答") -> QuestionType.Short
            t.contains("单选") || t.contains("单项") -> QuestionType.Single
            optionCount >= 2 -> if (answerText.filter { it in 'A'..'H' }.length > 1) {
                QuestionType.Multiple
            } else {
                QuestionType.Single
            }

            else -> QuestionType.Short
        }
    }

    companion object {
        /** 给足推理 + 正文的额度；实测一张 A4 扫描页约用 4000–5000。 */
        private const val MAX_TOKENS = 8000

        private val PROMPT = """
            你是题库录入助手。请把图片里的所有题目拆成结构化数据，只输出 JSON，不要任何解释。
            输出格式：
            {"questions":[{"type":"单选|多选|判断|填空|简答|计算","stem":"题干原文","options":["A. 选项内容","B. 选项内容"],"answer":"B 或 对 或 填空答案","analysis":"解析，没有就留空"}]}

            要求：
            1. 题干保留原文，不要改写、不要翻译、不要补全；
            2. options 只给有选项的题型，每项带字母前缀（A. …）；
            3. answer 客观题给字母（多选连写如 ABC），判断题给「对」或「错」，填空给答案原文；
            4. 图片里的水印、页码、机构名不要写进题干；
            5. 看不清或缺失的字段留空字符串，不要编造；
            6. 公式和图无法用文字表达时，在 stem 里用「[图]」标记该位置。
        """.trimIndent()
    }
}
