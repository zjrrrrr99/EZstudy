package com.tcnzhou.ezstudy.ui.bank

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.text.style.TextOverflow
import com.tcnzhou.ezstudy.data.EzRepository
import com.tcnzhou.ezstudy.data.model.QuestionType
import com.tcnzhou.ezstudy.ui.common.AppCard
import com.tcnzhou.ezstudy.ui.common.ChipTone
import com.tcnzhou.ezstudy.ui.common.EmptyState
import com.tcnzhou.ezstudy.ui.common.SemanticChip
import com.tcnzhou.ezstudy.ui.quiz.QuizLaunch
import com.tcnzhou.ezstudy.ui.quiz.QuizMode
import com.tcnzhou.ezstudy.ui.quiz.QuizSource
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme

/** 收藏夹：跨学科的收藏题列表，点一道题从它开始连续刷。 */
@Composable
fun FavoritesScreen(
    repo: EzRepository,
    onStartQuiz: (QuizLaunch) -> Unit,
) {
    val favoritesFlow = remember { repo.observeFavoriteRows() }
    val favorites by favoritesFlow.collectAsState(initial = emptyList())

    if (favorites.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(EzDimens.screenPadding),
        ) {
            EmptyState(
                title = "还没有收藏的题",
                body = "刷题时点「☆ 收藏」，收藏的题会出现在这里。",
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(EzDimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(EzDimens.m),
    ) {
        item {
            Text(
                text = "已收藏 ${favorites.size} 道题，点一道题从它开始连续刷。",
                style = EzTheme.text.analysis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(favorites, key = { it.question.id }) { row ->
            AppCard(onClick = {
                onStartQuiz(
                    QuizLaunch(
                        mode = QuizMode.Practice,
                        source = QuizSource.Favorite,
                        count = favorites.size,
                        random = false,
                        startQuestionId = row.question.id,
                    ),
                )
            }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SemanticChip(QuestionType.fromName(row.question.type).label, ChipTone.Neutral)
                    Spacer(Modifier.width(EzDimens.s))
                    Text(
                        text = "${row.subjectName} · ${row.chapterName}",
                        style = EzTheme.text.hint,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = row.question.stem,
                    style = EzTheme.text.option,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
