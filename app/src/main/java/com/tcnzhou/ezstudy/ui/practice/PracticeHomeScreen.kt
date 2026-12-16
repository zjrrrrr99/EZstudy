package com.tcnzhou.ezstudy.ui.practice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.tcnzhou.ezstudy.data.EzRepository
import com.tcnzhou.ezstudy.data.model.QuestionType
import com.tcnzhou.ezstudy.ui.common.AppCard
import com.tcnzhou.ezstudy.ui.common.EmptyState
import com.tcnzhou.ezstudy.ui.common.HintCard
import com.tcnzhou.ezstudy.ui.common.PrimaryButton
import com.tcnzhou.ezstudy.ui.common.SemanticChip
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme

@Composable
fun PracticeHomeScreen(
    repo: EzRepository,
    onStartQuiz: () -> Unit,
    onStartFavoriteQuiz: () -> Unit,
    onOpenWrongBook: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenBank: () -> Unit,
) {
    val wrongFlow = remember { repo.observeWrongQuestions() }
    val wrongQuestions by wrongFlow.collectAsState(initial = emptyList())
    val favoriteCountFlow = remember { repo.observeFavoriteCount() }
    val favoriteCount by favoriteCountFlow.collectAsState(initial = 0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(EzDimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(EzDimens.m),
    ) {
        Text(
            text = "选学科、选章节、选题量，然后一道一道过。做错自动进错题本。",
            style = EzTheme.text.analysis,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        AppCard {
            Text(text = "开始刷题", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "刷题模式：提交后立刻判对错，看解析\n背题模式：题干答案解析一次全展开",
                style = EzTheme.text.analysis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PrimaryButton(
                text = "选择章节并开始",
                onClick = onStartQuiz,
                modifier = Modifier.padding(top = EzDimens.xs),
            )
        }

        AppCard(onClick = onOpenWrongBook) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "错题本", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "做错的题自动收集，连续答对 3 次移出",
                        style = EzTheme.text.hint,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                SemanticChip("${wrongQuestions.size} 题")
            }
            if (wrongQuestions.isNotEmpty()) {
                val first = wrongQuestions.first()
                Text(
                    text = "最近错题：${QuestionType.fromName(first.type).label} · ${first.stem}",
                    style = EzTheme.text.hint,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        AppCard(onClick = onOpenStats) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "刷题统计", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "各章节正确率，客观题按作答记录算",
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

        AppCard(onClick = onOpenHistory) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "做题历史", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "最近答过的题，按时间倒序，可点进去回看",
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
            title = "收藏夹",
            body = "已收藏 $favoriteCount 道题。在题库列表点星标即可收藏；收藏的题可以单独刷。",
            actionLabel = if (favoriteCount > 0) "刷收藏的题（$favoriteCount）" else "去题库收藏",
            onAction = if (favoriteCount > 0) onStartFavoriteQuiz else onOpenBank,
        )

        if (wrongQuestions.isEmpty() && favoriteCount == 0) {
            EmptyState(
                title = "还没有作答记录",
                body = "先刷几道题，这里就会显示错题和统计数据。",
            )
        }
    }
}
