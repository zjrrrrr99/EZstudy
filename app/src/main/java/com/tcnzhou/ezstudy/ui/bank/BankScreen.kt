package com.tcnzhou.ezstudy.ui.bank

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import com.tcnzhou.ezstudy.data.EzRepository
import com.tcnzhou.ezstudy.data.local.TodayStatsRow
import com.tcnzhou.ezstudy.ui.common.AppCard
import com.tcnzhou.ezstudy.ui.common.EmptyState
import com.tcnzhou.ezstudy.ui.common.TextInputDialog
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme
import com.tcnzhou.ezstudy.util.TimeText
import kotlinx.coroutines.launch

/**
 * 题库首页（改版）：
 * 顶栏（在 EzStudyApp 里画）→ Banner 轮播 → 功能按钮排 → 今日统计 → 学科列表。
 */
@Composable
fun BankScreen(
    repo: EzRepository,
    onOpenSubject: (Long) -> Unit,
    onOpenAllQuestions: () -> Unit,
    onOpenImport: () -> Unit,
    onOpenDrafts: () -> Unit,
    onOpenWrongBook: () -> Unit,
    onOpenHistory: () -> Unit,
    notify: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()

    val subjectsFlow = remember { repo.observeSubjects() }
    val subjects by subjectsFlow.collectAsState(initial = emptyList())
    val draftCountFlow = remember { repo.observeDraftCount() }
    val draftCount by draftCountFlow.collectAsState(initial = 0)
    val progressFlow = remember { repo.observeSubjectProgress() }
    val progress by progressFlow.collectAsState(initial = emptyList())
    val progressMap = remember(progress) { progress.associate { it.subjectId to it.done } }

    var showAdd by rememberSaveable { mutableStateOf(false) }

    // 今日统计：查询起点是本机当天 0 点；刷新时重新取一次 0 点（跨零点也正确）
    var dayStart by rememberSaveable { mutableLongStateOf(TimeText.startOfToday()) }
    val todayFlow = remember(dayStart) { repo.observeTodayStats(dayStart) }
    val today by todayFlow.collectAsState(initial = TodayStatsRow())
    var updatedAt by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(EzDimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(EzDimens.m),
    ) {
        item {
            BankBannerCarousel(onClick = onOpenImport)
        }

        item {
            FeatureButtonsRow(
                draftCount = draftCount,
                onImport = onOpenImport,
                onDrafts = onOpenDrafts,
                onAllQuestions = onOpenAllQuestions,
                onWrongBook = onOpenWrongBook,
                onHistory = onOpenHistory,
            )
        }

        item {
            TodayStatsCard(
                stats = today,
                updatedAt = updatedAt,
                onRefresh = {
                    dayStart = TimeText.startOfToday()
                    updatedAt = System.currentTimeMillis()
                    notify("已刷新")
                },
            )
        }

        item {
            SubjectSectionHeader(onAdd = { showAdd = true })
        }

        if (subjects.isEmpty()) {
            item {
                EmptyState(
                    title = "还没有学科",
                    body = "点右上角「新建」建一个学科，再往里面导入题目。",
                )
            }
        } else {
            items(subjects, key = { it.subject.id }) { row ->
                SubjectProgressCard(
                    name = row.subject.name,
                    done = progressMap[row.subject.id] ?: 0,
                    total = row.questionCount,
                    onClick = { onOpenSubject(row.subject.id) },
                )
            }
        }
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

@Composable
private fun FeatureButtonsRow(
    draftCount: Int,
    onImport: () -> Unit,
    onDrafts: () -> Unit,
    onAllQuestions: () -> Unit,
    onWrongBook: () -> Unit,
    onHistory: () -> Unit,
) {
    AppCard(contentPadding = EzDimens.m) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            FeatureButton(Icons.Filled.Add, "批量导入", onClick = onImport)
            FeatureButton(Icons.Filled.Edit, "草稿箱", badge = draftCount, onClick = onDrafts)
            FeatureButton(Icons.AutoMirrored.Filled.List, "全部题目", onClick = onAllQuestions)
            FeatureButton(Icons.Filled.Close, "错题本", onClick = onWrongBook)
            FeatureButton(Icons.Filled.DateRange, "做题历史", onClick = onHistory)
        }
    }
}

@Composable
private fun RowScope.FeatureButton(
    icon: ImageVector,
    label: String,
    badge: Int = 0,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(EzDimens.smallRadius))
            .clickable(onClick = onClick)
            .padding(vertical = EzDimens.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(EzDimens.xs),
    ) {
        BadgedBox(
            badge = {
                if (badge > 0) {
                    Badge {
                        Text(if (badge > 99) "99+" else "$badge")
                    }
                }
            },
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(EzDimens.icon),
            )
        }
        Text(
            text = label,
            style = EzTheme.text.hint,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SubjectSectionHeader(onAdd: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "学科",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onAdd) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                modifier = Modifier.size(EzDimens.icon),
            )
            Spacer(Modifier.width(EzDimens.xs))
            Text("新建")
        }
    }
}

@Composable
private fun SubjectProgressCard(
    name: String,
    done: Int,
    total: Int,
    onClick: () -> Unit,
) {
    val fraction = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f

    AppCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "$done/$total",
                style = EzTheme.text.hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(EzDimens.xs)
                .clip(RoundedCornerShape(EzDimens.xs))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(EzDimens.xs))
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
        }
    }
}
