package com.tcnzhou.ezstudy.ui.draftbox

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import com.tcnzhou.ezstudy.ui.common.AppCard
import com.tcnzhou.ezstudy.ui.common.ChipTone
import com.tcnzhou.ezstudy.ui.common.EmptyState
import com.tcnzhou.ezstudy.ui.common.SemanticChip
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme

/**
 * 草稿箱：导入时缺字段的题先进这里，**不占章节序号、不出现在题库列表、不参与刷题**。
 *
 * 操作：点进去补齐 → 「导入题库」转正（补序号、状态改 ready）或直接删除。
 */
@Composable
fun DraftBoxScreen(
    repo: EzRepository,
    onEdit: (subjectId: Long, chapterId: Long, questionId: Long) -> Unit,
) {
    val draftsFlow = remember { repo.observeDrafts() }
    val drafts by draftsFlow.collectAsState(initial = emptyList())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(EzDimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(EzDimens.m),
    ) {
        item(key = "intro") {
            Text(
                text = "草稿不占章节序号、不进题库、也不会被抽到刷题里。点进去补齐字段后，" +
                    "可以「导入题库」转正，或者直接删除。",
                style = EzTheme.text.analysis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (drafts.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    title = "草稿箱是空的",
                    body = "导入时缺答案或缺选项的题会自动落到这里。",
                )
            }
        } else {
            items(items = drafts, key = { it.question.id }) { row ->
                AppCard(
                    onClick = {
                        onEdit(row.question.subjectId, row.question.chapterId, row.question.id)
                    },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(EzDimens.s),
                    ) {
                        SemanticChip("草稿", ChipTone.Danger)
                        Text(
                            text = "${row.subjectName} · ${row.chapterName}",
                            style = EzTheme.text.hint,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = row.question.stem.ifBlank { "（题干为空）" },
                        style = EzTheme.text.option,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "点进去补齐后「导入题库」或删除",
                        style = EzTheme.text.hint,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = EzDimens.xs),
                    )
                }
            }
        }
    }
}
