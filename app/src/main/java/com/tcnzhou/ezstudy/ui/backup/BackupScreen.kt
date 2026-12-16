package com.tcnzhou.ezstudy.ui.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.tcnzhou.ezstudy.data.EzRepository
import com.tcnzhou.ezstudy.data.backup.BackupCodec
import com.tcnzhou.ezstudy.ui.common.AppCard
import com.tcnzhou.ezstudy.ui.common.ConfirmDialog
import com.tcnzhou.ezstudy.ui.common.PrimaryButton
import com.tcnzhou.ezstudy.ui.common.SectionTitle
import com.tcnzhou.ezstudy.ui.common.SemanticChip
import com.tcnzhou.ezstudy.ui.common.ChipTone
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 备份与题库包。
 *
 * - 题库包：一个学科（含章节/题/选项/笔记/标签），发给朋友导入后作为新学科追加
 * - 完整备份：题库 + 做题进度 + 笔记 + 作业，恢复时**覆盖**当前数据
 *
 * 两种包都**不含 AI Key**。
 */
@Composable
fun BackupScreen(
    repo: EzRepository,
    notify: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val subjectsFlow = remember { repo.observeSubjects() }
    val subjects by subjectsFlow.collectAsState(initial = emptyList())

    var selectedSubjectId by rememberSaveable { mutableLongStateOf(-1L) }

    var pendingExportText by remember { mutableStateOf<String?>(null) }
    var pendingExportName by remember { mutableStateOf("ezstudy-backup") }

    var pendingImportJson by remember { mutableStateOf<String?>(null) }
    var pendingImport by remember { mutableStateOf<BackupCodec.Data?>(null) }

    // 用 octet-stream 而不是 application/json：否则系统会强制在文件名后面加 .json
    val createDocument = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        val text = pendingExportText
        if (uri != null && text != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(text.toByteArray(Charsets.UTF_8))
                        }
                    }
                    notify("已导出：$pendingExportName")
                } catch (e: Exception) {
                    notify("导出失败：${e.message}")
                }
            }
        }
        pendingExportText = null
    }

    val openDocument = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: ""
                }
                val data = BackupCodec.decode(text)
                pendingImportJson = text
                pendingImport = data
            } catch (e: Exception) {
                notify("这个文件读不了：${e.message}")
            }
        }
    }

    fun timestamp(): String =
        SimpleDateFormat("yyyyMMdd-HHmm", Locale.getDefault()).format(Date())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(EzDimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(EzDimens.m),
    ) {
        Text(
            text = "备份都存成单个 JSON 文件，走系统文件选择器保存/读取，不需要存储权限。",
            style = EzTheme.text.analysis,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        AppCard {
            SectionTitle("题库包（发给朋友）")
            Text(
                text = "选一个学科打包。朋友导入后，会作为新学科追加到他的题库里。",
                style = EzTheme.text.hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (subjects.isEmpty()) {
                Text(
                    text = "还没有学科可导出。",
                    style = EzTheme.text.hint,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            subjects.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(EzDimens.s)) {
                    TextButton(onClick = { selectedSubjectId = row.subject.id }) {
                        Text(
                            text = (if (selectedSubjectId == row.subject.id) "✓ " else "") +
                                "${row.subject.name}（${row.questionCount} 题）",
                            color = if (selectedSubjectId == row.subject.id) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
            PrimaryButton(
                text = "导出题库包",
                enabled = selectedSubjectId > 0,
                onClick = {
                    val subjectId = selectedSubjectId
                    scope.launch {
                        try {
                            pendingExportText = repo.buildQuizPack(subjectId)
                            val name = subjects.firstOrNull { it.subject.id == subjectId }?.subject?.name
                                ?: "题库"
                            pendingExportName = "ezstudy-题库-$name-${timestamp()}.ezq"
                            createDocument.launch(pendingExportName)
                        } catch (e: Exception) {
                            notify("导出失败：${e.message}")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        AppCard {
            SectionTitle("导入题库包")
            Text(
                text = "选择朋友发来的 .ezq 文件。导入前会先让你确认题目数量。",
                style = EzTheme.text.hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = { openDocument.launch(arrayOf("application/json", "*/*")) }) {
                Text("选择题库包文件")
            }
        }

        AppCard {
            SectionTitle("完整备份 / 恢复（换手机用）")
            Text(
                text = "包含题库、做题进度、笔记、作业。恢复时会覆盖当前全部数据，建议恢复前先导出一份。",
                style = EzTheme.text.hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(EzDimens.s)) {
                TextButton(onClick = {
                    scope.launch {
                        try {
                            pendingExportText = repo.buildFullBackup()
                            pendingExportName = "ezstudy-完整备份-${timestamp()}.ezb"
                            createDocument.launch(pendingExportName)
                        } catch (e: Exception) {
                            notify("导出失败：${e.message}")
                        }
                    }
                }) { Text("导出完整备份") }
                TextButton(onClick = { openDocument.launch(arrayOf("application/json", "*/*")) }) {
                    Text("恢复备份")
                }
            }
        }

        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            SemanticChip("安全", ChipTone.Success)
            Text(
                text = "  备份包里不含 AI Key，发给别人不会泄露。",
                style = EzTheme.text.hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    pendingImport?.let { data ->
        val isFull = data.mode == BackupCodec.MODE_FULL
        ConfirmDialog(
            title = if (isFull) "恢复完整备份？" else "导入题库包？",
            message = buildString {
                append("文件包含：")
                append("${data.subjects.size} 个学科 / ${data.chapters.size} 章节 / ${data.questions.size} 道题")
                if (data.attempts.isNotEmpty()) append(" / ${data.attempts.size} 条作答记录")
                if (data.homeworks.isNotEmpty()) append(" / ${data.homeworks.size} 条作业")
                append("\n\n")
                append(
                    if (isFull) {
                        "恢复会覆盖当前全部数据，且无法撤销。"
                    } else {
                        "导入会作为新学科追加，不影响现有题库。"
                    },
                )
            },
            confirmLabel = if (isFull) "确认覆盖恢复" else "确认导入",
            onDismiss = {
                pendingImport = null
                pendingImportJson = null
            },
            onConfirm = {
                val json = pendingImportJson
                pendingImport = null
                pendingImportJson = null
                if (json == null) return@ConfirmDialog
                scope.launch {
                    try {
                        val result = repo.restoreBackup(json)
                        notify(
                            if (result.mode == BackupCodec.MODE_FULL) {
                                "已恢复：${result.questions.size} 道题、${result.homeworks.size} 条作业"
                            } else {
                                "已导入：${result.questions.size} 道题"
                            },
                        )
                    } catch (e: Exception) {
                        notify("导入失败：${e.message}")
                    }
                }
            },
        )
    }
}
