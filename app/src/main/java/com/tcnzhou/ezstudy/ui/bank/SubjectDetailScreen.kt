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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.tcnzhou.ezstudy.data.local.SubjectEntity
import com.tcnzhou.ezstudy.ui.common.AppCard
import com.tcnzhou.ezstudy.ui.common.ConfirmDialog
import com.tcnzhou.ezstudy.ui.common.EmptyState
import com.tcnzhou.ezstudy.ui.common.PrimaryButton
import com.tcnzhou.ezstudy.ui.common.SectionTitle
import com.tcnzhou.ezstudy.ui.common.TextInputDialog
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme
import kotlinx.coroutines.launch

@Composable
fun SubjectDetailScreen(
    repo: EzRepository,
    subjectId: Long,
    onOpenChapter: (Long) -> Unit,
    onDeleted: () -> Unit,
    notify: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var subject by remember { mutableStateOf<SubjectEntity?>(null) }
    var showAddChapter by rememberSaveable { mutableStateOf(false) }
    var showRename by rememberSaveable { mutableStateOf(false) }
    var showDelete by rememberSaveable { mutableStateOf(false) }
    var deleteQuestionCount by remember { mutableStateOf(0) }

    LaunchedEffect(subjectId) { subject = repo.getSubject(subjectId) }

    val chaptersFlow = remember(subjectId) { repo.observeChapters(subjectId) }
    val chapters by chaptersFlow.collectAsState(initial = emptyList())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(EzDimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(EzDimens.m),
    ) {
        Text(
            text = subject?.name ?: "学科",
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text = "${chapters.size} 个章节",
            style = EzTheme.text.hint,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (chapters.isEmpty()) {
            EmptyState(
                title = "还没有章节",
                body = "章节就是你要刷的范围，比如「第一章 世界的物质性」。",
            )
        } else {
            chapters.forEach { row ->
                AppCard(onClick = { onOpenChapter(row.chapter.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = row.chapter.name,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "${row.questionCount} 道题",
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
            }
        }

        PrimaryButton(
            text = "新建章节",
            onClick = { showAddChapter = true },
            modifier = Modifier.fillMaxWidth(),
        )

        AppCard {
            SectionTitle("学科操作")
            Row(horizontalArrangement = Arrangement.spacedBy(EzDimens.s)) {
                TextButton(onClick = { showRename = true }) { Text("重命名") }
                TextButton(
                    onClick = {
                        scope.launch {
                            deleteQuestionCount = repo.countQuestionsOfSubject(subjectId)
                            showDelete = true
                        }
                    },
                ) { Text("删除学科") }
            }
            Text(
                text = "删除学科会连同它下面的章节和题目一起删除，无法恢复。",
                style = EzTheme.text.hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (showAddChapter) {
        TextInputDialog(
            title = "新建章节",
            label = "章节名称",
            onDismiss = { showAddChapter = false },
            onConfirm = { name ->
                showAddChapter = false
                scope.launch {
                    repo.addChapter(subjectId, name)
                    notify("已创建章节：$name")
                }
            },
        )
    }

    if (showRename) {
        TextInputDialog(
            title = "重命名学科",
            label = "学科名称",
            initialValue = subject?.name.orEmpty(),
            onDismiss = { showRename = false },
            onConfirm = { name ->
                showRename = false
                scope.launch {
                    repo.renameSubject(subjectId, name)
                    subject = repo.getSubject(subjectId)
                    notify("已重命名")
                }
            },
        )
    }

    if (showDelete) {
        ConfirmDialog(
            title = "删除学科？",
            message = "「${subject?.name}」下面有 ${chapters.size} 个章节、$deleteQuestionCount 道题，会一起删掉，且无法恢复。",
            onDismiss = { showDelete = false },
            onConfirm = {
                showDelete = false
                scope.launch {
                    repo.deleteSubject(subjectId)
                    notify("已删除学科")
                    onDeleted()
                }
            },
        )
    }
}
