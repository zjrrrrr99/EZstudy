package com.tcnzhou.ezstudy.ui.history

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.tcnzhou.ezstudy.data.EzRepository
import com.tcnzhou.ezstudy.data.local.AttemptHistoryRow
import com.tcnzhou.ezstudy.data.local.QuestionStatRow
import com.tcnzhou.ezstudy.data.model.QuestionType
import com.tcnzhou.ezstudy.ui.common.AppCard
import com.tcnzhou.ezstudy.ui.common.ChipTone
import com.tcnzhou.ezstudy.ui.common.EmptyState
import com.tcnzhou.ezstudy.ui.common.SemanticChip
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 做题历史。两种看法：
 * - 按题统计（默认）：每道题做对几次、错几次、正确率——这才是"这题我到底掌握没有"的答案；
 * - 按次记录：最近 300 次作答的时间流水，方便回溯。
 *
 * 主观题没有对错，按自评算：「会」记为对，模糊/不会记为错。
 */
@Composable
fun HistoryScreen(
    repo: EzRepository,
    onOpenQuestion: (subjectId: Long, chapterId: Long, questionId: Long) -> Unit,
) {
    var mode by rememberSaveable { mutableIntStateOf(0) }
    var sort by rememberSaveable { mutableIntStateOf(0) }

    val statsFlow = remember { repo.observeQuestionStats() }
    val stats by statsFlow.collectAsState(initial = emptyList())
    val attemptsFlow = remember { repo.observeRecentHistory() }
    val attempts by attemptsFlow.collectAsState(initial = emptyList())

    val sortedStats = when (sort) {
        1 -> stats.sortedBy { it.accuracy }
        2 -> stats.sortedByDescending { it.lastAnsweredAt }
        else -> stats.sortedByDescending { it.wrongCount }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(EzDimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(EzDimens.m),
    ) {
        item(key = "intro") {
            Text(
                text = "按题统计的是每道题累计做对/做错几次和正确率；主观题按自评算（「会」记为对）。",
                style = EzTheme.text.analysis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        item(key = "mode") {
            Row(horizontalArrangement = Arrangement.spacedBy(EzDimens.s)) {
                FilterChip(
                    selected = mode == 0,
                    onClick = { mode = 0 },
                    label = { Text("按题统计") },
                )
                FilterChip(
                    selected = mode == 1,
                    onClick = { mode = 1 },
                    label = { Text("按次记录") },
                )
            }
        }

        if (mode == 0) {
            item(key = "sort") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(EzDimens.s),
                ) {
                    FilterChip(
                        selected = sort == 0,
                        onClick = { sort = 0 },
                        label = { Text("错得多的在前") },
                    )
                    FilterChip(
                        selected = sort == 1,
                        onClick = { sort = 1 },
                        label = { Text("正确率低的在前") },
                    )
                    FilterChip(
                        selected = sort == 2,
                        onClick = { sort = 2 },
                        label = { Text("最近做过的在前") },
                    )
                }
            }

            if (sortedStats.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        title = "还没有做题记录",
                        body = "刷几道题之后，这里会按题列出你答对几次、答错几次。",
                    )
                }
            } else {
                items(items = sortedStats, key = { it.questionId }) { row ->
                    QuestionStatCard(
                        row = row,
                        onClick = { onOpenQuestion(row.subjectId, row.chapterId, row.questionId) },
                    )
                }
            }
        } else {
            if (attempts.isEmpty()) {
                item(key = "empty2") {
                    EmptyState(
                        title = "还没有做题记录",
                        body = "刷几道题之后，这里会按时间列出每一次作答。",
                    )
                }
            } else {
                items(items = attempts, key = { it.attemptId }) { row ->
                    AttemptCard(
                        row = row,
                        onClick = { onOpenQuestion(row.subjectId, row.chapterId, row.questionId) },
                    )
                }
            }
        }
    }
}

@Composable
private fun QuestionStatCard(row: QuestionStatRow, onClick: () -> Unit) {
    AppCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (row.number > 0) {
                Text(
                    text = "#${row.number}",
                    style = EzTheme.text.hint,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SemanticChip(
                text = QuestionType.fromName(row.type).label,
                modifier = Modifier.padding(start = EzDimens.s),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Text(
                    text = "${(row.accuracy * 100).toInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                    color = accuracyColor(row.accuracy),
                )
            }
        }
        Text(
            text = row.stem,
            style = EzTheme.text.option,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "对 ${row.correctCount} · 错 ${row.wrongCount} · 共 ${row.total} 次",
                style = EzTheme.text.hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "最近 ${formatTime(row.lastAnsweredAt)}",
                style = EzTheme.text.hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = row.chapterName,
            style = EzTheme.text.hint,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AttemptCard(row: AttemptHistoryRow, onClick: () -> Unit) {
    AppCard(onClick = onClick) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(EzDimens.s),
        ) {
            SemanticChip(QuestionType.fromName(row.type).label)
            Text(
                text = formatTime(row.answeredAt),
                style = EzTheme.text.hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            val rating = row.selfRating
            if (rating != null) {
                val label = when (rating) {
                    "Know" -> "会"
                    "Fuzzy" -> "模糊"
                    else -> "不会"
                }
                SemanticChip(
                    text = label,
                    tone = if (rating == "Know") ChipTone.Success else ChipTone.Warning,
                )
            } else {
                SemanticChip(
                    text = if (row.isCorrect) "正确" else "错误",
                    tone = if (row.isCorrect) ChipTone.Success else ChipTone.Danger,
                )
            }
        }
        Text(
            text = "#${row.number}　${row.stem}",
            style = EzTheme.text.option,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = row.chapterName,
            style = EzTheme.text.hint,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun accuracyColor(accuracy: Float) = when {
    accuracy >= 0.8f -> EzTheme.color.success
    accuracy >= 0.5f -> EzTheme.color.warning
    else -> EzTheme.color.danger
}

private fun formatTime(millis: Long): String =
    SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(millis))
