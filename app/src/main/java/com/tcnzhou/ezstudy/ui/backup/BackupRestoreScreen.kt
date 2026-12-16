package com.tcnzhou.ezstudy.ui.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.tcnzhou.ezstudy.data.EzRepository
import com.tcnzhou.ezstudy.data.backup.BackupCodec
import com.tcnzhou.ezstudy.ui.common.AppCard
import com.tcnzhou.ezstudy.ui.common.ChipTone
import com.tcnzhou.ezstudy.ui.common.ConfirmDialog
import com.tcnzhou.ezstudy.ui.common.SectionTitle
import com.tcnzhou.ezstudy.ui.common.SemanticChip
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 完整备份 / 恢复（换手机用）。 */
@Composable
fun BackupRestoreScreen(
    repo: EzRepository,
    notify: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingExportText by remember { mutableStateOf<String?>(null) }
    var pendingExportName by remember { mutableStateOf("ezstudy-backup") }
    var pendingImportJson by remember { mutableStateOf<String?>(null) }
    var pendingImport by remember { mutableStateOf<BackupCodec.Data?>(null) }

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
                if (data.mode != BackupCodec.MODE_FULL) {
                    notify("这是题库包，请到「题库包」里导入")
                } else {
                    pendingImportJson = text
                    pendingImport = data
                }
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
            text = "完整备份是一个 JSON 文件，走系统文件选择器保存/读取，不需要存储权限。",
            style = EzTheme.text.analysis,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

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

        Row(verticalAlignment = Alignment.CenterVertically) {
            SemanticChip("安全", ChipTone.Success)
            Text(
                text = "  备份包里不含 AI Key，发给别人不会泄露。",
                style = EzTheme.text.hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    pendingImport?.let { data ->
        ConfirmDialog(
            title = "恢复完整备份？",
            message = buildString {
                append("文件包含：")
                append("${data.subjects.size} 个学科 / ${data.chapters.size} 章节 / ${data.questions.size} 道题")
                if (data.attempts.isNotEmpty()) append(" / ${data.attempts.size} 条作答记录")
                if (data.homeworks.isNotEmpty()) append(" / ${data.homeworks.size} 条作业")
                append("\n\n恢复会覆盖当前全部数据，且无法撤销。")
            },
            confirmLabel = "确认覆盖恢复",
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
                        notify("已恢复：${result.questions.size} 道题、${result.homeworks.size} 条作业")
                    } catch (e: Exception) {
                        notify("导入失败：${e.message}")
                    }
                }
            },
        )
    }
}
