package com.tcnzhou.ezstudy.data.remote

import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * AI 接入的「连通性测试」与「拉取模型列表」。
 *
 * 测试分两步：
 * 1. GET /models —— 免费，验证 Base URL 可达、Key 有效；有些服务没这个接口（404/405）就跳过
 * 2. POST /chat/completions —— 用当前模型发一条极短对话（max_tokens 很小），验证模型真的可用
 */
object AiApiProbe {

    data class Step(
        val name: String,
        val ok: Boolean,
        val detail: String,
        val elapsedMs: Long,
    )

    data class ProbeResult(
        val ok: Boolean,
        val steps: List<Step>,
        val summary: String,
    )

    sealed interface ModelsResult {
        data class Success(val models: List<String>) : ModelsResult
        data class Failure(val message: String) : ModelsResult
    }

    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 45_000

    suspend fun probe(baseUrl: String, apiKey: String, model: String): ProbeResult =
        withContext(Dispatchers.IO) {
            val base = baseUrl.trim().trimEnd('/')
            val key = apiKey.trim()
            val targetModel = model.trim()

            if (base.isBlank()) return@withContext configMissing("Base URL")
            if (key.isBlank()) return@withContext configMissing("API Key")
            if (targetModel.isBlank()) return@withContext configMissing("模型名")

            val steps = mutableListOf<Step>()

            // 第 1 步：GET /models（不耗 token）
            val modelsStart = System.currentTimeMillis()
            val models = request("GET", "$base/models", key, null)
            val modelsMs = System.currentTimeMillis() - modelsStart
            when {
                models.code == 200 -> steps += Step(
                    "模型列表接口 GET /models",
                    true,
                    "HTTP 200，地址和 Key 有效",
                    modelsMs,
                )

                models.code == 404 || models.code == 405 -> steps += Step(
                    "模型列表接口 GET /models",
                    true,
                    "该服务未提供模型列表接口，已跳过",
                    modelsMs,
                )

                else -> return@withContext ProbeResult(
                    ok = false,
                    steps = steps + Step(
                        "模型列表接口 GET /models",
                        false,
                        explainHttp(models.code, models.body),
                        modelsMs,
                    ),
                    summary = "连不上或 Key 不对",
                )
            }

            // 第 2 步：最小对话
            val payload = JSONObject().apply {
                put("model", targetModel)
                put("max_tokens", 16)
                put(
                    "messages",
                    JSONArray().put(
                        JSONObject().apply {
                            put("role", "user")
                            put("content", "只回复 OK")
                        },
                    ),
                )
            }.toString()
            val chatStart = System.currentTimeMillis()
            val chat = request("POST", "$base/chat/completions", key, payload)
            val chatMs = System.currentTimeMillis() - chatStart

            if (chat.code in 200..299) {
                val hasChoices = runCatching {
                    JSONObject(chat.body).getJSONArray("choices").length() > 0
                }.getOrDefault(false)
                if (hasChoices) {
                    steps += Step(
                        "对话接口 POST /chat/completions",
                        true,
                        "模型「$targetModel」可用",
                        chatMs,
                    )
                    ProbeResult(ok = true, steps = steps, summary = "连通正常")
                } else {
                    steps += Step(
                        "对话接口 POST /chat/completions",
                        false,
                        "返回里没有 choices",
                        chatMs,
                    )
                    ProbeResult(ok = false, steps = steps, summary = "模型返回异常")
                }
            } else {
                steps += Step(
                    "对话接口 POST /chat/completions",
                    false,
                    explainHttp(chat.code, chat.body),
                    chatMs,
                )
                ProbeResult(ok = false, steps = steps, summary = "模型不可用或接口报错")
            }
        }

    suspend fun fetchModels(baseUrl: String, apiKey: String): ModelsResult =
        withContext(Dispatchers.IO) {
            val base = baseUrl.trim().trimEnd('/')
            val key = apiKey.trim()
            if (base.isBlank()) return@withContext ModelsResult.Failure("还没填 Base URL")
            if (key.isBlank()) return@withContext ModelsResult.Failure("还没填 API Key")

            val resp = request("GET", "$base/models", key, null)
            if (resp.code !in 200..299) {
                return@withContext ModelsResult.Failure(explainHttp(resp.code, resp.body))
            }

            val models = runCatching {
                val array = JSONObject(resp.body).optJSONArray("data")
                    ?: return@runCatching null
                (0 until array.length()).mapNotNull { index ->
                    array.optJSONObject(index)?.optString("id")?.takeIf { it.isNotBlank() }
                }
            }.getOrNull()

            when {
                models == null -> ModelsResult.Failure("返回格式不认识：${resp.body.take(120)}")
                models.isEmpty() -> ModelsResult.Failure("服务返回的模型列表是空的")
                else -> ModelsResult.Success(models.distinct().sorted())
            }
        }

    private fun configMissing(field: String): ProbeResult = ProbeResult(
        ok = false,
        steps = listOf(Step("配置检查", false, "还没填 $field", 0)),
        summary = "配置不完整",
    )

    private data class Response(val code: Int, val body: String)

    private fun request(method: String, url: String, apiKey: String, body: String?): Response {
        val connection = try {
            (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("Content-Type", "application/json")
                if (body != null) doOutput = true
            }
        } catch (e: Exception) {
            return Response(-1, e.message ?: e.javaClass.simpleName)
        }
        return try {
            if (body != null) {
                connection.outputStream.use { it.write(body.toByteArray()) }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
            Response(code, text)
        } catch (e: Exception) {
            Response(-1, e.message ?: e.javaClass.simpleName)
        } finally {
            connection.disconnect()
        }
    }

    private fun explainHttp(code: Int, body: String): String = when (code) {
        -1 -> "连不上：${body.take(160)}"
        401, 403 -> "Key 无效或没权限（HTTP $code）"
        404 -> "接口地址不对（HTTP 404），检查 Base URL 是否要带 /v1"
        405 -> "该接口不支持这个请求方法（HTTP 405）"
        429 -> "请求太频繁或额度用完（HTTP 429）"
        in 500..599 -> "服务端错误（HTTP $code）"
        else -> "请求失败（HTTP $code）：${body.take(160)}"
    }
}
