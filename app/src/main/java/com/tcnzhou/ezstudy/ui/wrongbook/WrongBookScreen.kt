package com.tcnzhou.ezstudy.ui.wrongbook

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.tcnzhou.ezstudy.ui.common.EmptyState
import com.tcnzhou.ezstudy.ui.common.PrimaryButton
import com.tcnzhou.ezstudy.ui.common.SemanticChip
import com.tcnzhou.ezstudy.ui.quiz.QuizLaunch
import com.tcnzhou.ezstudy.ui.quiz.QuizMode
import com.tcnzhou.ezstudy.ui.quiz.QuizSource
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme

@Composable
fun WrongBookScreen(
    repo: EzRepository,
    onStartQuiz: (QuizLaunch) -> Unit,
    onOpenQuestion: (Long) -> Unit,
) {
    val wrongFlow = remember { repo.observeWrongQuestions() }
    val questions by wrongFlow.collectAsState(initial = emptyList())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(EzDimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(EzDimens.m),
    ) {
        item(key = "intro") {
            Text(
                text = "答错的题会自动进来；同一道题连续答对 3 次后自动移出。",
                style = EzTheme.text.analysis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        item(key = "start") {
            PrimaryButton(
                text = "开始刷错题（${questions.size}）",
                enabled = questions.isNotEmpty(),
                onClick = {
                    onStartQuiz(
                        QuizLaunch(
                            mode = QuizMode.Practice,
                            source = QuizSource.WrongBook,
                            count = 9999,
                            random = true,
                        ),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (questions.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    title = "错题本是空的",
                    body = "要么还没答错过题，要么错题都已经被你连续答对 3 次清掉了。",
                )
            }
        } else {
            items(items = questions, key = { it.id }) { question ->
                AppCard(onClick = { onOpenQuestion(question.id) }) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(EzDimens.s),
                    ) {
                        SemanticChip(QuestionType.fromName(question.type).label)
                        SemanticChip("错题")
                    }
                    Text(
                        text = question.stem,
                        style = EzTheme.text.option,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
