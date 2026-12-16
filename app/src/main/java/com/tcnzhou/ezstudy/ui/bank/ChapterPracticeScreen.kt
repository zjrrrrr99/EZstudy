package com.tcnzhou.ezstudy.ui.bank

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.tcnzhou.ezstudy.data.EzRepository
import com.tcnzhou.ezstudy.data.local.ChapterPracticeRow
import com.tcnzhou.ezstudy.data.model.QuestionType
import com.tcnzhou.ezstudy.ui.common.EmptyState
import com.tcnzhou.ezstudy.ui.quiz.QuizLaunch
import com.tcnzhou.ezstudy.ui.quiz.QuizMode
import com.tcnzhou.ezstudy.ui.quiz.QuizSource
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 章节做题界面：三行筛选（题型/分类/模式）+ 题号网格 + 底部汇总。
 *
 * - 题号颜色：灰 = 没做过；绿 = 最近一次答对；红 = 最近一次答错
 * - 点题号：从这道题开始，按当前筛选连续作答（进 QuizRunner）
 * - 顶栏的「重做」：清空本章节/错题的作答记录；刷新改为下拉刷新
 * - 顶部自带顶栏（返回 / 章节名 / 重做 / 题目管理），所以全局顶栏在这个页面隐藏
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChapterPracticeScreen(
    repo: EzRepository,
    chapterId: Long,
    subjectId: Long,
    onBack: () -> Unit,
    onOpenQuestionList: (Long, Long) -> Unit,
    onStartQuiz: (QuizLaunch) -> Unit,
    notify: (String) -> Unit,
) {
    var chapterName by remember { mutableStateOf("") }
    LaunchedEffect(chapterId) {
        chapterName = repo.getChapter(chapterId)?.name ?: "章节"
    }

    var refreshTick by remember { mutableIntStateOf(0) }
    var rows by remember { mutableStateOf<List<ChapterPracticeRow>>(emptyList()) }
    LaunchedEffect(chapterId, refreshTick) {
        repo.observeChapterPractice(chapterId).collect { rows = it }
    }

    var showRedoDialog by rememberSaveable { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun refresh() {
        if (refreshing) return
        refreshing = true
        refreshTick += 1
        scope.launch {
            delay(500)
            refreshing = false
            notify("已刷新")
        }
    }

    var filterType by rememberSaveable { mutableStateOf("") }
    var filterCategory by rememberSaveable { mutableStateOf("all") }
    var modeName by rememberSaveable { mutableStateOf(QuizMode.Practice.name) }
    val mode = QuizMode.entries.firstOrNull { it.name == modeName } ?: QuizMode.Practice

    val filtered = remember(rows, filterType, filterCategory) {
        rows.filter { row ->
            (filterType.isBlank() || row.question.type == filterType) &&
                when (filterCategory) {
                    "wrong" -> row.lastCorrect == 0
                    "favorite" -> row.question.favorite
                    "undone" -> row.lastCorrect == null
                    else -> true
                }
        }
    }
    val nextUndoneId = remember(filtered) {
        filtered.firstOrNull { it.lastCorrect == null }?.question?.id
    }
    val correct = filtered.count { it.lastCorrect == 1 }
    val wrong = filtered.count { it.lastCorrect == 0 }
    val undone = filtered.count { it.lastCorrect == null }
    val accuracy = if (correct + wrong > 0) correct * 100 / (correct + wrong) else 0

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = chapterName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "返回",
                    )
                }
            },
            actions = {
                TextButton(onClick = { showRedoDialog = true }) {
                    Text("重做")
                }
                TextButton(onClick = { onOpenQuestionList(chapterId, subjectId) }) {
                    Text("题目管理")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                titleContentColor = MaterialTheme.colorScheme.onBackground,
                navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                actionIconContentColor = MaterialTheme.colorScheme.onBackground,
            ),
            windowInsets = WindowInsets(0, 0, 0, 0),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = EzDimens.screenPadding),
        ) {
            FilterRow(label = "题型") {
                FilterChip(
                    selected = filterType.isBlank(),
                    onClick = { filterType = "" },
                    label = { Text("全部") },
                )
                QuestionType.entries.forEach { type ->
                    FilterChip(
                        selected = filterType == type.name,
                        onClick = { filterType = type.name },
                        label = { Text(type.label) },
                    )
                }
            }

            FilterRow(label = "分类") {
                val categories = listOf(
                    "all" to "全部",
                    "wrong" to "做错的",
                    "favorite" to "收藏的",
                    "undone" to "未做的",
                )
                categories.forEach { (key, label) ->
                    FilterChip(
                        selected = filterCategory == key,
                        onClick = { filterCategory = key },
                        label = { Text(label) },
                    )
                }
            }

            FilterRow(label = "模式") {
                QuizMode.entries.forEach { item ->
                    FilterChip(
                        selected = modeName == item.name,
                        onClick = { modeName = item.name },
                        label = { Text(item.label) },
                    )
                }
            }

            PullToRefreshBox(
                isRefreshing = refreshing,
                onRefresh = { refresh() },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        EmptyState(
                            title = "没有符合条件的题",
                            body = "换个筛选条件试试。",
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = EzDimens.m),
                        horizontalArrangement = Arrangement.spacedBy(EzDimens.s),
                        verticalArrangement = Arrangement.spacedBy(EzDimens.s),
                    ) {
                        itemsIndexed(filtered, key = { _, row -> row.question.id }) { _, row ->
                            QuestionCell(
                                number = row.question.numberInt,
                                lastCorrect = row.lastCorrect,
                                isNext = row.question.id == nextUndoneId,
                                onClick = {
                                    onStartQuiz(
                                        QuizLaunch(
                                            mode = mode,
                                            source = QuizSource.Chapter,
                                            chapterId = chapterId,
                                            count = filtered.size,
                                            random = false,
                                            filterType = filterType,
                                            filterCategory = filterCategory,
                                            startQuestionId = row.question.id,
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }
            }

            SummaryBar(
                total = filtered.size,
                correct = correct,
                wrong = wrong,
                undone = undone,
                accuracy = accuracy,
            )
        }
    }

    if (showRedoDialog) {
        val totalCount = rows.size
        val wrongCount = rows.count { it.lastCorrect == 0 }
        Dialog(onDismissRequest = { showRedoDialog = false }) {
            Surface(
                shape = RoundedCornerShape(EzDimens.cardRadius),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
            ) {
                Column(
                    modifier = Modifier.padding(EzDimens.l),
                    verticalArrangement = Arrangement.spacedBy(EzDimens.s),
                ) {
                    Text(text = "重做", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "重做会清空答案记录（对错和你的作答），清空后这些题会变成「未做」。请选择范围：",
                        style = EzTheme.text.hint,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(
                        onClick = {
                            showRedoDialog = false
                            scope.launch {
                                repo.clearChapterAttempts(chapterId)
                                notify("已清空 $totalCount 道题的作答记录")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("重做本章节所有试题（$totalCount 题）") }
                    TextButton(
                        onClick = {
                            showRedoDialog = false
                            if (wrongCount == 0) {
                                notify("本章节没有错题")
                            } else {
                                scope.launch {
                                    repo.clearChapterWrongAttempts(chapterId)
                                    notify("已清空 $wrongCount 道错题的作答记录")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("仅重做错题（$wrongCount 题）") }
                    TextButton(
                        onClick = { showRedoDialog = false },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("取消") }
                }
            }
        }
    }
}

@Composable
private fun FilterRow(
    label: String,
    content: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = EzDimens.xs),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = EzTheme.text.hint,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = EzDimens.s, end = EzDimens.s),
        )
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(EzDimens.xs),
            verticalArrangement = Arrangement.spacedBy(EzDimens.xs),
        ) {
            content()
        }
    }
}

@Composable
private fun QuestionCell(
    number: Int,
    lastCorrect: Int?,
    isNext: Boolean,
    onClick: () -> Unit,
) {
    val background = when (lastCorrect) {
        1 -> EzTheme.color.success
        0 -> EzTheme.color.danger
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val content = when (lastCorrect) {
        1 -> EzTheme.color.onSuccess
        0 -> EzTheme.color.onDanger
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(background)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = number.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = content,
            )
        }
        if (isNext) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = RoundedCornerShape(EzDimens.xs),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                Text(
                    text = "继续做",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = EzDimens.xs),
                )
            }
        }
    }
}

@Composable
private fun SummaryBar(
    total: Int,
    correct: Int,
    wrong: Int,
    undone: Int,
    accuracy: Int,
) {
    val summaryColor = MaterialTheme.colorScheme.onSurfaceVariant
    val accuracyColor = if (correct + wrong > 0 && accuracy < 60) {
        EzTheme.color.danger
    } else {
        summaryColor
    }

    val text = buildAnnotatedString {
        append("当前共 $total 题，对 $correct 题，错 $wrong 题，未做 $undone 题，正确率 ")
        withStyle(SpanStyle(color = accuracyColor)) {
            append("$accuracy%")
        }
    }
    Text(
        text = text,
        style = EzTheme.text.hint,
        color = summaryColor,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = EzDimens.s),
    )
}
