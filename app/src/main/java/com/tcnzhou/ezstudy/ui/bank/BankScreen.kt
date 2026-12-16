package com.tcnzhou.ezstudy.ui.bank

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
import com.tcnzhou.ezstudy.data.EzRepository
import com.tcnzhou.ezstudy.ui.common.AppCard
import com.tcnzhou.ezstudy.ui.common.ChipTone
import com.tcnzhou.ezstudy.ui.common.EmptyState
import com.tcnzhou.ezstudy.ui.common.HintCard
import com.tcnzhou.ezstudy.ui.common.PrimaryButton
import com.tcnzhou.ezstudy.ui.common.SemanticChip
import com.tcnzhou.ezstudy.ui.common.TextInputDialog
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme
import kotlinx.coroutines.launch

@Composable
fun BankScreen(
    repo: EzRepository,
    onOpenSubject: (Long) -> Unit,
    onOpenAllQuestions: () -> Unit,
    onOpenImport: () -> Unit,
    onOpenDrafts: () -> Unit,
    notify: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val subjectsFlow = remember { repo.observeSubjects() }
    val subjects by subjectsFlow.collectAsState(initial = emptyList())
    val draftCountFlow = remember { repo.observeDraftCount() }
    val draftCount by draftCountFlow.collectAsState(initial = 0)
    var showAdd by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(EzDimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(EzDimens.m),
    ) {
        Text(
            text = "两级分类：学科 → 章节。学科名和章节名都由你自己输入，不预设科目。",
            style = EzTheme.text.analysis,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        AppCard(onClick = onOpenAllQuestions) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("全部题目", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "跨学科搜索题干",
                        style = EzTheme.text.hint,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "›",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (subjects.isEmpty()) {
            EmptyState(
                title = "还没有学科",
                body = "先建一个学科（比如「马克思主义基本原理」），再在学科下建章节。",
            )
        } else {
            subjects.forEach { row ->
                AppCard(onClick = { onOpenSubject(row.subject.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = row.subject.name,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "${row.chapterCount} 个章节 · ${row.questionCount} 道题",
                                style = EzTheme.text.hint,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (row.questionCount == 0) {
                            SemanticChip("空")
                        }
                        Text(
                            text = "›",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = EzDimens.s),
                        )
                    }
                }
            }
        }

        PrimaryButton(
            text = "新建学科",
            onClick = { showAdd = true },
            modifier = Modifier.fillMaxWidth(),
        )

        AppCard(onClick = onOpenDrafts) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("草稿箱", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (draftCount > 0) {
                            "$draftCount 道待处理（缺答案或选项不全）"
                        } else {
                            "没有待处理的草稿"
                        },
                        style = EzTheme.text.hint,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (draftCount > 0) {
                    SemanticChip("$draftCount", ChipTone.Danger)
                }
                Text(
                    text = "›",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = EzDimens.s),
                )
            }
        }

        AppCard(onClick = onOpenImport) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("批量导入", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Word / 文本 一次导入多道题，可整批撤销",
                        style = EzTheme.text.hint,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "›",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        HintCard(
            title = "图片导入（P3b）",
            body = "拍照/截图导入会走本地 OCR（免费）或大模型视觉（要填 Key），中间有校对台。" +
                "P3a 先把文本和 Word 通道跑通，图片通道下一步做。",
        )
    }

    if (showAdd) {
        TextInputDialog(
            title = "新建学科",
            label = "学科名称",
            onDismiss = { showAdd = false },
            onConfirm = { name ->
                showAdd = false
                scope.launch {
                    repo.addSubject(name)
                    notify("已创建学科：$name")
                }
            },
        )
    }
}
