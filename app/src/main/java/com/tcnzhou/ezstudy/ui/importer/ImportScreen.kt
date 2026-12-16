package com.tcnzhou.ezstudy.ui.importer

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import com.tcnzhou.ezstudy.data.EzRepository
import com.tcnzhou.ezstudy.data.importer.AnswerMatcher
import com.tcnzhou.ezstudy.data.importer.DocxReader
import com.tcnzhou.ezstudy.data.importer.OcrReader
import com.tcnzhou.ezstudy.data.importer.ParsedQuestion
import com.tcnzhou.ezstudy.data.importer.QuestionParser
import com.tcnzhou.ezstudy.data.prefs.SettingsStore
import com.tcnzhou.ezstudy.data.remote.AiQuizImporter
import com.tcnzhou.ezstudy.ui.common.AppCard
import com.tcnzhou.ezstudy.ui.common.PrimaryButton
import com.tcnzhou.ezstudy.ui.common.SectionTitle
import com.tcnzhou.ezstudy.ui.common.SemanticChip
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 导入（P3a：文本 / Word 通道）。
 *
 * 流程：选目标学科+章节 → 选来源（内置示例 / 本地文件）→ 解析预览 → 导入 → 可整批撤销。
 * 图片 OCR 与大模型拆题在 P3b。
 */
@Composable
fun ImportScreen(
    repo: EzRepository,
    notify: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val subjectsFlow = remember { repo.observeSubjects() }
    val subjects by subjectsFlow.collectAsState(initial = emptyList())
    val batchesFlow = remember { repo.observeImportBatches() }
    val batches by batchesFlow.collectAsState(initial = emptyList())

    var subjectId by rememberSaveable { mutableStateOf(-1L) }
    var chapterId by rememberSaveable { mutableStateOf(-1L) }
    var parsing by rememberSaveable { mutableStateOf(false) }
    var sourceLabel by rememberSaveable { mutableStateOf("") }
    var sourceType by rememberSaveable { mutableStateOf("text") }
    var parsed by remember { mutableStateOf<List<ParsedQuestion>>(emptyList()) }
    // 原文回显：解析不出题目时给用户看，方便判断是格式问题还是识别问题
    var rawText by remember { mutableStateOf("") }
    // 两版配对的结果提示
    var matchInfo by remember { mutableStateOf<String?>(null) }
    // AI 识别的错误提示
    var aiError by remember { mutableStateOf<String?>(null) }
    val settings = remember(context) { SettingsStore(context) }

    val chaptersFlow = remember(subjectId) { repo.observeChapters(subjectId) }
    val chapters by chaptersFlow.collectAsState(initial = emptyList())

    fun handleText(text: String, label: String, type: String) {
        val result = QuestionParser.parse(text)
        parsed = result
        rawText = text
        matchInfo = null
        sourceLabel = label
        sourceType = type
        android.util.Log.d("EzImport", "source=$label chars=${text.length} parsed=${result.size}")
        notify(
            if (result.isEmpty()) {
                "没切出题目，往下看原文，检查题号和选项格式"
            } else {
                "解析出 ${result.size} 道题，其中 ${result.count { it.usable }} 道字段齐全"
            },
        )
    }

    /** 用一份"有答案"的文本给当前预览补答案。 */
    fun applyAnswerSheet(text: String, label: String) {
        val answers = QuestionParser.parse(text)
        if (answers.isEmpty()) {
            notify("答案版没解析出题目（$label）")
            return
        }
        val result = AnswerMatcher.fill(parsed, answers)
        parsed = result.questions
        matchInfo = "用「$label」补齐 ${result.matched} 题" +
            if (result.lowConfidence > 0) "，其中 ${result.lowConfidence} 题相似度偏低，建议抽查" else ""
        notify(matchInfo ?: "")
    }

    // 选"答案来源"文件
    val answerSheetPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            parsing = true
            try {
                val name = queryFileName(context, uri)
                val text = withContext(Dispatchers.IO) {
                    val input = context.contentResolver.openInputStream(uri) ?: return@withContext ""
                    input.use { stream ->
                        if (name?.endsWith(".docx", ignoreCase = true) == true) {
                            DocxReader.readText(stream)
                        } else {
                            stream.readBytes().toString(Charsets.UTF_8)
                        }
                    }
                }
                applyAnswerSheet(text, name ?: "答案文件")
            } catch (e: Exception) {
                notify("读取答案版失败：${e.message}")
            } finally {
                parsing = false
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            parsing = true
            try {
                val name = queryFileName(context, uri)
                val text = withContext(Dispatchers.IO) {
                    val input = context.contentResolver.openInputStream(uri)
                        ?: return@withContext ""
                    input.use { stream ->
                        if (name?.endsWith(".docx", ignoreCase = true) == true) {
                            DocxReader.readText(stream)
                        } else {
                            stream.readBytes().toString(Charsets.UTF_8)
                        }
                    }
                }
                handleText(
                    text = text,
                    label = name ?: uri.lastPathSegment ?: "本地文件",
                    type = if (name?.endsWith(".docx", true) == true) "docx" else "text",
                )
            } catch (e: Exception) {
                notify("读取失败：${e.message}")
            } finally {
                parsing = false
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(5),
    ) { uris ->
        if (uris.isNullOrEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            parsing = true
            try {
                val text = withContext(Dispatchers.IO) {
                    OcrReader.recognizeAll(context, uris)
                }
                handleText(
                    text = text,
                    label = "图片 OCR（${uris.size} 张）",
                    type = "image",
                )
            } catch (e: Exception) {
                notify("OCR 失败：${e.message}")
            } finally {
                parsing = false
            }
        }
    }

    // AI 识别：选一张图交给大模型拆题
    val aiImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            parsing = true
            aiError = null
            try {
                val importer = AiQuizImporter(
                    baseUrl = settings.aiBaseUrl,
                    apiKey = settings.aiApiKey,
                    model = settings.aiModel,
                )
                when (val outcome = importer.extractFromImage(context, uri)) {
                    is AiQuizImporter.Result.Success -> {
                        parsed = outcome.questions
                        rawText = ""
                        matchInfo = null
                        sourceLabel = "AI 识别（${settings.aiModel}）"
                        sourceType = "ai"
                        notify(
                            "AI 拆出 ${outcome.questions.size} 道题，" +
                                "${outcome.questions.count { it.usable }} 道字段齐全",
                        )
                    }

                    is AiQuizImporter.Result.Failure -> {
                        aiError = outcome.message
                        notify(outcome.message)
                    }
                }
            } catch (e: Exception) {
                aiError = "AI 识别失败：${e.message}"
                notify(aiError ?: "")
            } finally {
                parsing = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(EzDimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(EzDimens.m),
    ) {
        Text(
            text = "先选导入到哪个学科的哪个章节，再选来源。解析结果会先给你看，确认后才入库。",
            style = EzTheme.text.analysis,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        AppCard {
            SectionTitle("导入到哪个学科")
            if (subjects.isEmpty()) {
                Text(
                    text = "还没有学科，先去「题库」建一个。",
                    style = EzTheme.text.hint,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            subjects.forEach { row ->
                FilterChip(
                    selected = subjectId == row.subject.id,
                    onClick = {
                        subjectId = row.subject.id
                        chapterId = -1L
                    },
                    label = { Text(row.subject.name) },
                    modifier = Modifier.padding(vertical = EzDimens.xs),
                )
            }
        }

        if (subjectId > 0) {
            AppCard {
                SectionTitle("导入到哪个章节")
                if (chapters.isEmpty()) {
                    Text(
                        text = "这个学科还没有章节，先去建一个。",
                        style = EzTheme.text.hint,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                chapters.forEach { row ->
                    FilterChip(
                        selected = chapterId == row.chapter.id,
                        onClick = { chapterId = row.chapter.id },
                        label = {
                            Text(
                                text = "${row.chapter.name}（${row.questionCount}）",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        modifier = Modifier.padding(vertical = EzDimens.xs),
                    )
                }
            }
        }

        AppCard {
            SectionTitle("来源")
            Text(
                text = "支持 .docx、纯文本（.txt）和图片。图片走本地 OCR（离线、免费），多张会按顺序拼接后切题。" +
                    "文本格式要求：题号开头（1. / 1、）、选项 A. 开头、答案行写成「答案：C」。纸卷里一行两个选项（A. … B. …）也能切。",
                style = EzTheme.text.hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(EzDimens.s)) {
                TextButton(
                    enabled = !parsing,
                    onClick = {
                        scope.launch {
                            parsing = true
                            try {
                                val text = withContext(Dispatchers.IO) {
                                    context.assets.open("sample_quiz.docx").use { DocxReader.readText(it) }
                                }
                                handleText(text, "内置示例：示例题库（有答案）.docx", "docx")
                            } catch (e: Exception) {
                                notify("读示例失败：${e.message}")
                            } finally {
                                parsing = false
                            }
                        }
                    },
                ) { Text("解析内置示例") }
                TextButton(
                    enabled = !parsing,
                    onClick = {
                        filePicker.launch(
                            arrayOf(
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                "text/plain",
                                "*/*",
                            ),
                        )
                    },
                ) { Text("选择文件") }
            }
            TextButton(
                enabled = !parsing,
                onClick = {
                    imagePicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("从相册选图片（最多 5 张）") }

            TextButton(
                enabled = !parsing,
                onClick = {
                    aiImagePicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("AI 识别图片（大模型，需填 Key）") }
            Text(
                text = if (settings.aiApiKey.isBlank()) {
                    "当前没填 Key。去「我的 → AI 接入设置」填好再用；模型：${settings.aiModel}"
                } else {
                    "当前模型：${settings.aiModel}（Key 已填）"
                },
                style = EzTheme.text.hint,
                color = if (settings.aiApiKey.isBlank()) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            aiError?.let { message ->
                Text(
                    text = message,
                    style = EzTheme.text.hint,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (parsing) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator()
                    Text(
                        text = "  解析中…",
                        style = EzTheme.text.hint,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (parsed.isEmpty() && rawText.isNotBlank()) {
            AppCard {
                SectionTitle("识别出的原文（没切出题目）")
                Text(
                    text = "下面是识别/读取到的前 800 个字符。如果题号和选项都对，但没切出来，" +
                        "说明格式不在当前规则里，把这段发我，我加规则。",
                    style = EzTheme.text.hint,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = rawText.take(800),
                    style = EzTheme.text.hint,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                TextButton(onClick = { rawText = "" }) { Text("收起") }
            }
        }

        AppCard {
            SectionTitle("两版配对补答案")
                Text(
                    text = "如果有一份同款「有答案」的卷子，可以让它按题干相似度自动补上缺的答案。" +
                        "相似度 ≥90% 直接补，75%–90% 也补但建议抽查。",
                    style = EzTheme.text.hint,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(EzDimens.s)) {
                    TextButton(
                        enabled = !parsing && parsed.isNotEmpty(),
                        onClick = {
                            answerSheetPicker.launch(
                                arrayOf(
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                    "text/plain",
                                    "*/*",
                                ),
                            )
                        },
                    ) { Text("选答案版文件") }
                    TextButton(
                        enabled = !parsing,
                        onClick = {
                            scope.launch {
                                parsing = true
                                try {
                                    val pair = withContext(Dispatchers.IO) {
                                        val withAnswer = context.assets.open("sample_quiz.docx")
                                            .use { DocxReader.readText(it) }
                                        // 用同一份卷子模拟"无答案版"：把答案行抽掉，再让配对把答案补回来
                                        val withoutAnswer = withAnswer.lines()
                                            .filterNot { it.contains("答案：") || it.contains("答案:") }
                                            .joinToString("\n")
                                        withoutAnswer to withAnswer
                                    }
                                    val questions = QuestionParser.parse(pair.first)
                                    val answers = QuestionParser.parse(pair.second)
                                    val result = AnswerMatcher.fill(questions, answers)
                                    parsed = result.questions
                                    rawText = pair.first
                                    sourceLabel = "内置配对示例（同一份卷子抽掉答案）"
                                    sourceType = "docx"
                                    matchInfo = if (result.matched == 0) {
                                        "无答案版 ${questions.size} 题 + 答案版 ${answers.size} 题 → 一道都没匹配上，" +
                                            "说明两份内容不是同一套题"
                                    } else {
                                        "无答案版 ${questions.size} 题 + 答案版 ${answers.size} 题 → " +
                                            "补齐 ${result.matched} 题" +
                                            if (result.lowConfidence > 0) "，${result.lowConfidence} 题相似度偏低" else ""
                                    }
                                    notify(matchInfo ?: "")
                                } catch (e: Exception) {
                                    notify("配对失败：${e.message}")
                                } finally {
                                    parsing = false
                                }
                            }
                        },
                    ) { Text("内置配对示例") }
                }
                matchInfo?.let { info ->
                    Text(
                        text = info,
                        style = EzTheme.text.hint,
                        color = EzTheme.color.success,
                    )
                }
        }

        if (parsed.isNotEmpty()) {
            AppCard {
                SectionTitle("解析预览（${parsed.size} 题）")
                Text(
                    text = "来源：$sourceLabel",
                    style = EzTheme.text.hint,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "字段齐全 ${parsed.count { it.usable }} 题，需要人工确认 ${parsed.count { !it.usable }} 题",
                    style = EzTheme.text.analysis,
                    color = if (parsed.any { !it.usable }) {
                        EzTheme.color.warning
                    } else {
                        EzTheme.color.success
                    },
                )
                parsed.take(20).forEachIndexed { index, item ->
                    Row(
                        modifier = Modifier.padding(vertical = EzDimens.xs),
                        horizontalArrangement = Arrangement.spacedBy(EzDimens.s),
                    ) {
                        SemanticChip(item.type.label)
                        if (!item.usable) {
                            SemanticChip(item.issues.joinToString("；"), tone = com.tcnzhou.ezstudy.ui.common.ChipTone.Danger)
                        }
                        Text(
                            text = "${index + 1}. ${item.stem.take(40)}",
                            style = EzTheme.text.hint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (parsed.size > 20) {
                    Text(
                        text = "… 还有 ${parsed.size - 20} 题（预览只显示前 20 条）",
                        style = EzTheme.text.hint,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            PrimaryButton(
                text = "导入这 ${parsed.size} 道题",
                enabled = chapterId > 0 && !parsing,
                onClick = {
                    if (chapterId <= 0) {
                        notify("先选导入到哪个章节")
                        return@PrimaryButton
                    }
                    scope.launch {
                        try {
                            val batchId = repo.importQuestions(
                                subjectId = subjectId,
                                chapterId = chapterId,
                                sourceType = sourceType,
                                fileName = sourceLabel,
                                parsed = parsed,
                            )
                            parsed = emptyList()
                            notify("已导入，批次 #$batchId（可在下方撤销）")
                        } catch (e: Exception) {
                            notify("导入失败：${e.message}")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            if (chapterId <= 0) {
                Text(
                    text = "⚠ 还需要选一个章节才能导入",
                    style = EzTheme.text.hint,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        AppCard {
            SectionTitle("最近导入")
            if (batches.isEmpty()) {
                Text(
                    text = "还没有导入记录。",
                    style = EzTheme.text.hint,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            batches.forEach { batch ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = EzDimens.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${batch.sourceType} · ${batch.questionCount} 题",
                            style = EzTheme.text.analysis,
                        )
                        Text(
                            text = batch.fileName ?: "批次 #${batch.id}",
                            style = EzTheme.text.hint,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    TextButton(
                        onClick = {
                            scope.launch {
                                repo.rollbackBatch(batch.id)
                                notify("已撤销批次 #${batch.id}（${batch.questionCount} 题）")
                            }
                        },
                    ) {
                        Text("撤销", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

private fun queryFileName(context: Context, uri: Uri): String? {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) return cursor.getString(index)
            }
        }
    return null
}
