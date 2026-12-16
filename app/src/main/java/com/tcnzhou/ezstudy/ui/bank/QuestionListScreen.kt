package com.tcnzhou.ezstudy.ui.bank

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextOverflow
import com.tcnzhou.ezstudy.data.EzRepository
import com.tcnzhou.ezstudy.data.local.QuestionEntity
import com.tcnzhou.ezstudy.data.model.QuestionType
import com.tcnzhou.ezstudy.ui.common.AppCard
import com.tcnzhou.ezstudy.ui.common.ChipTone
import com.tcnzhou.ezstudy.ui.common.EmptyState
import com.tcnzhou.ezstudy.ui.common.PrimaryButton
import com.tcnzhou.ezstudy.ui.common.SemanticChip
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme
import kotlinx.coroutines.launch

/**
 * 题目列表。chapterId < 0 表示"全部题目"（跨学科），此时不显示"新增"。
 *
 * 性能注意：必须用 LazyColumn。P1 压测时用 Column + forEach 渲染 1007 题，
 * 打开要 3.1 秒、p99 帧耗时 2.2 秒；换 LazyColumn 后只组合可见项。
 */
@Composable
fun QuestionListScreen(
    repo: EzRepository,
    chapterId: Long,
    subjectId: Long,
    onOpenQuestion: (Long?) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    notify: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var selectedTag by rememberSaveable { mutableStateOf("") }
    var onlyFavorite by rememberSaveable { mutableStateOf(false) }
    val questionsFlow = remember(chapterId, query, selectedTag, onlyFavorite) {
        repo.searchQuestions(chapterId, query, selectedTag, onlyFavorite)
    }
    val questions by questionsFlow.collectAsState(initial = emptyList())
    val tagsFlow = remember { repo.observeUsedTags() }
    val usedTags by tagsFlow.collectAsState(initial = emptyList())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(EzDimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(EzDimens.m),
    ) {
        item(key = "search") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("搜索题干") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (chapterId >= 0) {
            item(key = "add") {
                PrimaryButton(
                    text = "新增题目",
                    onClick = { onOpenQuestion(null) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item(key = "tags") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(EzDimens.s),
            ) {
                FilterChip(
                    selected = onlyFavorite,
                    onClick = { onlyFavorite = !onlyFavorite },
                    label = { Text("只看收藏") },
                )
                if (usedTags.isNotEmpty()) {
                    FilterChip(
                        selected = selectedTag.isEmpty(),
                        onClick = { selectedTag = "" },
                        label = { Text("全部标签") },
                    )
                    usedTags.forEach { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = { selectedTag = if (selectedTag == tag) "" else tag },
                            label = { Text(tag) },
                        )
                    }
                }
            }
        }

        item(key = "count") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "共 ${questions.size} 道题" + if (query.isNotBlank()) "（含搜索条件）" else "",
                    style = EzTheme.text.hint,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                if (chapterId >= 0) {
                    TextButton(
                        onClick = {
                            scope.launch {
                                repo.renumberChapter(chapterId)
                                notify("已按顺序重排序号")
                            }
                        },
                    ) { Text("重排序号") }
                }
            }
        }

        if (questions.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    title = if (query.isBlank()) "这里还没有题" else "没搜到",
                    body = if (query.isBlank()) {
                        "点「新增题目」开始录题，批量导入在 P3。"
                    } else {
                        "换个关键词试试，或者清空搜索框。"
                    },
                )
            }
        } else {
            items(items = questions, key = { it.id }) { question ->
                QuestionRow(
                    question = question,
                    onClick = { onOpenQuestion(question.id) },
                    onToggleFavorite = { onToggleFavorite(question.id) },
                )
            }
        }
    }
}

@Composable
private fun QuestionRow(
    question: QuestionEntity,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    AppCard(onClick = onClick) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(EzDimens.s),
        ) {
            if (question.numberInt > 0) {
                Text(
                    text = "#${question.numberInt}",
                    style = EzTheme.text.hint,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SemanticChip(QuestionType.fromName(question.type).label)
            if (question.status == "draft") {
                SemanticChip("待校对", ChipTone.Danger)
            }
            if (question.analysis.isNotBlank()) {
                SemanticChip("有解析")
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onToggleFavorite) {
                Text(
                    text = if (question.favorite) "★" else "☆",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (question.favorite) {
                        EzTheme.color.warning
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
        Column {
            Text(
                text = question.stem,
                style = EzTheme.text.option,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
