package com.tcnzhou.ezstudy.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.tcnzhou.ezstudy.data.EzRepository
import com.tcnzhou.ezstudy.ui.common.AppCard
import com.tcnzhou.ezstudy.ui.common.EmptyState
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme

/**
 * 统计页：按章节展示客观题正确率。
 * 主观题（简答/计算）不参与正确率，单独用掌握度统计（后续在 P2 尾声补）。
 */
@Composable
fun StatsScreen(repo: EzRepository) {
    val statsFlow = remember { repo.observeChapterStats() }
    val stats by statsFlow.collectAsState(initial = emptyList())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(EzDimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(EzDimens.m),
    ) {
        item(key = "intro") {
            Text(
                text = "只统计客观题（单选/多选/判断/填空）。主观题按自评记录，见错题本里的掌握情况。",
                style = EzTheme.text.analysis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (stats.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    title = "还没有作答记录",
                    body = "刷几道题之后，这里会按章节显示正确率。",
                )
            }
        } else {
            items(items = stats, key = { it.chapterId }) { row ->
                val accuracy = if (row.total > 0) row.correct.toFloat() / row.total else 0f
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = row.chapterName,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = row.subjectName,
                                style = EzTheme.text.hint,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "${(accuracy * 100).toInt()}%",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (accuracy >= 0.8f) {
                                EzTheme.color.success
                            } else if (accuracy >= 0.5f) {
                                EzTheme.color.warning
                            } else {
                                EzTheme.color.danger
                            },
                        )
                    }
                    // 自绘进度条：Material 3 的 LinearProgressIndicator 会在轨道末端画一个
                    // stop indicator 圆点，0% 时看着像"满格"，对学生是误导。这里自己画，
                    // 轨道空就是空，填充色按正确率分级。
                    val barColor = when {
                        accuracy >= 0.8f -> EzTheme.color.success
                        accuracy >= 0.5f -> EzTheme.color.warning
                        else -> EzTheme.color.danger
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = EzDimens.xs)
                            .height(EzDimens.xs)
                            .clip(RoundedCornerShape(EzDimens.xs))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(accuracy.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(EzDimens.xs))
                                .background(barColor),
                        )
                    }
                    Text(
                        text = "已答 ${row.total} 次，答对 ${row.correct} 次",
                        style = EzTheme.text.hint,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
