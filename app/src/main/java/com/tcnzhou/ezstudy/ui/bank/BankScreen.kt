package com.tcnzhou.ezstudy.ui.bank

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import com.tcnzhou.ezstudy.data.local.ChapterWithCount
import com.tcnzhou.ezstudy.data.local.TodayStatsRow
import com.tcnzhou.ezstudy.ui.common.AppCard
import com.tcnzhou.ezstudy.ui.common.EmptyState
import com.tcnzhou.ezstudy.ui.common.TextInputDialog
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme
import com.tcnzhou.ezstudy.util.TimeText
import kotlinx.coroutines.launch

/**
 * 题库首页：
 * 顶栏（在 EzStudyApp 里画）→ Banner 轮播 → 功能按钮排 → 今日统计 → 学科列表（可展开章节）。
 */
@Composable
fun BankScreen(
    repo: EzRepository,
    onOpenChapter: (chapterId: Long, subjectId: Long) -> Unit,
    onOpenAllQuestions: () -> Unit,
    onOpenImport: () -> Unit,
    onOpenDrafts: () -> Unit,
    onOpenWrongBook: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenFavorites: () -> Unit,
    onManageSubject: (Long) -> Unit,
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

    val allChaptersFlow = remember { repo.observeAllChaptersWithCounts() }
    val allChapters by allChaptersFlow.collectAsState(initial = emptyList())
    val chaptersBySubject = remember(allChapters) { allChapters.groupBy { it.chapter.subjectId } }
    val chapterProgressFlow = remember { repo.observeChapterProgress() }
    val chapterProgress by chapterProgressFlow.collectAsState(initial = emptyList())
    val chapterDoneMap = remember(chapterProgress) {
        chapterProgress.associate { it.chapterId to it.done }
    }
    var expandedSubjects by rememberSaveable { mutableStateOf(emptyList<Long>()) }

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
            BankBannerCarousel(
                onOpenImport = onOpenImport,
                onOpenFavorites = onOpenFavorites,
                onOpenWrongBook = onOpenWrongBook,
            )
        }

        item {
            FeatureButtonsRow(
                draftCount = draftCount,
                onFavorites = onOpenFavorites,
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
                val subjectId = row.subject.id
                SubjectCard(
                    name = row.subject.name,
                    done = progressMap[subjectId] ?: 0,
                    total = row.questionCount,
                    chapters = chaptersBySubject[subjectId].orEmpty(),
                    chapterDone = chapterDoneMap,
                    expanded = subjectId in expandedSubjects,
                    onToggle = {
                        expandedSubjects = if (subjectId in expandedSubjects) {
                            expandedSubjects - subjectId
                        } else {
                            expandedSubjects + subjectId
                        }
                    },
                    onManage = { onManageSubject(subjectId) },
                    onOpenChapter = { chapterId -> onOpenChapter(chapterId, subjectId) },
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
    onFavorites: () -> Unit,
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
            FeatureButton(Icons.Filled.Star, "收藏夹", onClick = onFavorites)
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

/**
 * 学科卡：点击展开/收起章节；长按弹菜单「管理章节」。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SubjectCard(
    name: String,
    done: Int,
    total: Int,
    chapters: List<ChapterWithCount>,
    chapterDone: Map<Long, Int>,
    expanded: Boolean,
    onToggle: () -> Unit,
    onManage: () -> Unit,
    onOpenChapter: (Long) -> Unit,
) {
    val fraction = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f
    var menuOpen by remember { mutableStateOf(false) }

    AppCard {
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = onToggle,
                        onLongClick = { menuOpen = true },
                    )
                    .padding(vertical = EzDimens.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = if (expanded) "收起章节" else "展开章节",
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(EzDimens.xs))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(EzDimens.xs),
                ) {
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
                    ProgressBar(fraction = fraction)
                }
            }

            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
            ) {
                DropdownMenuItem(
                    text = { Text("管理章节") },
                    onClick = {
                        menuOpen = false
                        onManage()
                    },
                )
            }
        }

        if (expanded) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (chapters.isEmpty()) {
                Text(
                    text = "还没有章节。长按学科行，进「管理章节」添加。",
                    style = EzTheme.text.hint,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                chapters.forEach { row ->
                    ChapterRow(
                        name = row.chapter.name,
                        done = chapterDone[row.chapter.id] ?: 0,
                        total = row.questionCount,
                        onClick = { onOpenChapter(row.chapter.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ChapterRow(
    name: String,
    done: Int,
    total: Int,
    onClick: () -> Unit,
) {
    val fraction = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = EzDimens.l)
            .clip(RoundedCornerShape(EzDimens.smallRadius))
            .clickable(onClick = onClick)
            .padding(vertical = EzDimens.s),
        verticalArrangement = Arrangement.spacedBy(EzDimens.xs),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = name,
                style = EzTheme.text.analysis,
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
        ProgressBar(fraction = fraction)
    }
}

@Composable
private fun ProgressBar(fraction: Float) {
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
