package com.tcnzhou.ezstudy.ui.quiz

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.tcnzhou.ezstudy.data.EzRepository
import com.tcnzhou.ezstudy.ui.common.AppCard
import com.tcnzhou.ezstudy.ui.common.EmptyState
import com.tcnzhou.ezstudy.ui.common.PrimaryButton
import com.tcnzhou.ezstudy.ui.common.SectionTitle
import com.tcnzhou.ezstudy.ui.common.SemanticChip
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme

/**
 * 出题设置：选学科 → 选章节 → 选题量 → 随机/顺序 → 开始。
 */
@Composable
fun QuizSetupScreen(
    repo: EzRepository,
    onStart: (QuizLaunch) -> Unit,
) {
    val subjectsFlow = remember { repo.observeSubjects() }
    val subjects by subjectsFlow.collectAsState(initial = emptyList())

    var selectedSubjectId by rememberSaveable { mutableStateOf(-1L) }
    var selectedChapterId by rememberSaveable { mutableStateOf(-1L) }
    var selectedCount by rememberSaveable { mutableIntStateOf(20) }
    var random by rememberSaveable { mutableStateOf(true) }
    var mode by rememberSaveable { mutableStateOf(QuizMode.Practice) }

    val chaptersFlow = remember(selectedSubjectId) { repo.observeChapters(selectedSubjectId) }
    val chapters by chaptersFlow.collectAsState(initial = emptyList())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(EzDimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(EzDimens.m),
    ) {
        if (subjects.isEmpty()) {
            EmptyState(
                title = "题库是空的",
                body = "先去「题库」建学科、章节，或者到「我的 → 测试工具」生成演示数据。",
            )
            return@Column
        }

        AppCard {
            SectionTitle("模式")
            Row(horizontalArrangement = Arrangement.spacedBy(EzDimens.s)) {
                QuizMode.entries.forEach { candidate ->
                    FilterChip(
                        selected = mode == candidate,
                        onClick = { mode = candidate },
                        label = { Text(candidate.label) },
                    )
                }
            }
            Text(
                text = if (mode == QuizMode.Practice) {
                    "刷题：选完答案点提交，立刻判对错并出解析。"
                } else {
                    "背题：题干、答案、解析、笔记一次全展开，左右滑动翻题。"
                },
                style = EzTheme.text.hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        AppCard {
            SectionTitle("学科")
            subjects.forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = EzDimens.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(EzDimens.s),
                ) {
                    FilterChip(
                        selected = selectedSubjectId == row.subject.id,
                        onClick = {
                            selectedSubjectId = row.subject.id
                            selectedChapterId = -1L
                        },
                        label = { Text(row.subject.name + "（${row.questionCount}）") },
                    )
                }
            }
        }

        if (selectedSubjectId > 0) {
            AppCard {
                SectionTitle("章节")
                if (chapters.isEmpty()) {
                    Text(
                        text = "这个学科还没有章节",
                        style = EzTheme.text.hint,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                chapters.forEach { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = EzDimens.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilterChip(
                            selected = selectedChapterId == row.chapter.id,
                            onClick = { selectedChapterId = row.chapter.id },
                            label = {
                                Text(
                                    text = "${row.chapter.name}（${row.questionCount}）",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            }
        }

        AppCard {
            SectionTitle("题量")
            Row(horizontalArrangement = Arrangement.spacedBy(EzDimens.s)) {
                listOf(10, 20, 50, 9999).forEach { count ->
                    FilterChip(
                        selected = selectedCount == count,
                        onClick = { selectedCount = count },
                        label = { Text(if (count > 1000) "全部" else count.toString()) },
                    )
                }
            }
            SectionTitle("顺序")
            Row(horizontalArrangement = Arrangement.spacedBy(EzDimens.s)) {
                FilterChip(
                    selected = random,
                    onClick = { random = true },
                    label = { Text("随机") },
                )
                FilterChip(
                    selected = !random,
                    onClick = { random = false },
                    label = { Text("按顺序") },
                )
            }
        }

        val ready = selectedChapterId > 0
        if (!ready) {
            SemanticChip("先选一个章节")
        }
        PrimaryButton(
            text = if (mode == QuizMode.Practice) "开始刷题" else "开始背题",
            enabled = ready,
            onClick = {
                onStart(
                    QuizLaunch(
                        mode = mode,
                        source = QuizSource.Chapter,
                        chapterId = selectedChapterId,
                        count = selectedCount,
                        random = random,
                    ),
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
