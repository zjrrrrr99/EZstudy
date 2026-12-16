package com.tcnzhou.ezstudy.ui.quiz

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.tcnzhou.ezstudy.data.EzRepository
import com.tcnzhou.ezstudy.data.QuestionBundle
import com.tcnzhou.ezstudy.data.local.AttemptEntity
import com.tcnzhou.ezstudy.data.model.QuestionType
import com.tcnzhou.ezstudy.data.prefs.SettingsStore
import com.tcnzhou.ezstudy.ui.common.AppCard
import com.tcnzhou.ezstudy.ui.common.ChipTone
import com.tcnzhou.ezstudy.ui.common.EmptyState
import com.tcnzhou.ezstudy.ui.common.MultilineTextDialog
import com.tcnzhou.ezstudy.ui.common.PrimaryButton
import com.tcnzhou.ezstudy.ui.common.SemanticChip
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme
import com.tcnzhou.ezstudy.util.Grader
import kotlinx.coroutines.launch

private val labelSetSaver = listSaver<Set<String>, String>(
    save = { it.toList() },
    restore = { it.toSet() },
)

/** 每道题在本次做题里的状态。存疑只活在本次会话，重开就清空。 */
private data class ItemState(
    val selectedLabels: Set<String> = emptySet(),
    val textAnswer: String = "",
    val submitted: Boolean = false,
    val lastCorrect: Boolean? = null,
    val flagged: Boolean = false,
    /** 主观题自评（Know / Fuzzy / Unknown），也用于还原历史自评 */
    val selfRating: String? = null,
    /** 是否来自历史作答记录：历史结果只能看，不能重做 */
    val fromHistory: Boolean = false,
)

private fun encodeState(state: ItemState): String = listOf(
    state.selectedLabels.sorted().joinToString(""),
    if (state.submitted) "1" else "0",
    state.lastCorrect?.let { if (it) "1" else "0" } ?: "-1",
    if (state.flagged) "1" else "0",
    state.textAnswer.replace("\u0001", " "),
    state.selfRating ?: "",
    if (state.fromHistory) "1" else "0",
).joinToString("\u0001")

private fun decodeState(raw: String): ItemState {
    val parts = raw.split("\u0001")
    return ItemState(
        selectedLabels = parts.getOrNull(0).orEmpty().map { it.toString() }.toSet(),
        submitted = parts.getOrNull(1) == "1",
        lastCorrect = when (parts.getOrNull(2)) {
            "1" -> true
            "0" -> false
            else -> null
        },
        flagged = parts.getOrNull(3) == "1",
        textAnswer = parts.getOrNull(4).orEmpty(),
        selfRating = parts.getOrNull(5)?.takeIf { it.isNotBlank() },
        fromHistory = parts.getOrNull(6) == "1",
    )
}

private val itemStatesSaver = listSaver<List<ItemState>, String>(
    save = { list -> list.map { encodeState(it) } },
    restore = { saved -> saved.map { decodeState(it) } },
)

private fun statusOf(state: ItemState): Pair<String, ChipTone> = when {
    state.flagged -> "存疑" to ChipTone.Warning
    !state.submitted -> "未答" to ChipTone.Neutral
    state.lastCorrect == true -> "正确" to ChipTone.Success
    state.lastCorrect == false -> "错误" to ChipTone.Danger
    else -> "已看答案" to ChipTone.Neutral
}

/** 从历史作答记录生成初始状态：上次做过的题直接展示上次结果，且不能重做。 */
private fun initialItemState(bundle: QuestionBundle, attempt: AttemptEntity?): ItemState {
    if (attempt == null) return ItemState()
    val type = QuestionType.fromName(bundle.question.type)
    val userAnswer = attempt.userAnswer.trim()
    return ItemState(
        selectedLabels = if (type.hasOptions) {
            userAnswer.map { it.toString() }.toSet()
        } else {
            emptySet()
        },
        textAnswer = if (type.hasOptions) "" else attempt.userAnswer,
        submitted = true,
        lastCorrect = if (type.autoGraded) attempt.isCorrect else null,
        selfRating = attempt.selfRating,
        fromHistory = true,
    )
}

@Composable
fun QuizRunnerScreen(
    repo: EzRepository,
    launch: QuizLaunch,
    onExit: () -> Unit,
    notify: (String) -> Unit,
) {
    var loading by remember { mutableStateOf(true) }
    var items by remember { mutableStateOf<List<QuestionBundle>>(emptyList()) }
    var startIndex by remember { mutableIntStateOf(0) }
    var initialStates by remember { mutableStateOf<List<ItemState>?>(null) }

    val context = LocalContext.current
    val settings = remember { SettingsStore(context) }
    val showNotes = settings.showNotesInQuiz

    LaunchedEffect(launch) {
        loading = true
        val loaded = when (launch.source) {
            QuizSource.Chapter ->
                if (launch.filterType.isNotBlank() || launch.filterCategory.isNotBlank()) {
                    repo.startQuizChapterFiltered(
                        chapterId = launch.chapterId,
                        filterType = launch.filterType,
                        filterCategory = launch.filterCategory,
                        limit = launch.count,
                    )
                } else {
                    repo.startQuizByChapter(launch.chapterId, launch.count, launch.random)
                }

            QuizSource.WrongBook -> repo.startQuizWrongBook(launch.count)
            QuizSource.Favorite -> repo.startQuizFavorites(launch.count)
        }
        items = loaded
        startIndex = if (launch.startQuestionId > 0) {
            loaded.indexOfFirst { it.question.id == launch.startQuestionId }.coerceAtLeast(0)
        } else {
            0
        }
        // 从章节「做题界面」进入刷题时：做过的题直接显示上次作答结果（只读，不能重做）
        initialStates = if (launch.mode == QuizMode.Practice && launch.source == QuizSource.Chapter) {
            val latest = repo.getLatestAttempts(loaded.map { it.question.id })
            loaded.map { bundle -> initialItemState(bundle, latest[bundle.question.id]) }
        } else {
            null
        }
        loading = false
    }

    when {
        loading -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }

        items.isEmpty() -> Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(EzDimens.screenPadding),
        ) {
            EmptyState(
                title = when (launch.source) {
                    QuizSource.WrongBook -> "错题本是空的"
                    QuizSource.Favorite -> "还没有收藏的题"
                    QuizSource.Chapter -> "这个章节还没有题"
                },
                body = "先去题库录题，或者换一个来源。",
                actionLabel = "返回",
                onAction = onExit,
            )
        }

        launch.mode == QuizMode.Review -> ReviewPager(
            items = items,
            startIndex = startIndex,
            showNotes = showNotes,
            onExit = onExit,
            repo = repo,
            notify = notify,
        )
        else -> PracticeRunner(
            repo = repo,
            items = items,
            startIndex = startIndex,
            showNotes = showNotes,
            initialStates = initialStates,
            onExit = onExit,
            notify = notify,
        )
    }
}

// ---------------- 刷题 ----------------

@Composable
private fun PracticeRunner(
    repo: EzRepository,
    items: List<QuestionBundle>,
    startIndex: Int = 0,
    showNotes: Boolean = false,
    initialStates: List<ItemState>? = null,
    onExit: () -> Unit,
    notify: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = startIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0)),
        pageCount = { items.size },
    )

    var states by rememberSaveable(stateSaver = itemStatesSaver) {
        mutableStateOf(initialStates ?: List(items.size) { ItemState() })
    }
    var correctCount by rememberSaveable {
        mutableIntStateOf(initialStates?.count { it.lastCorrect == true } ?: 0)
    }
    var wrongCount by rememberSaveable {
        mutableIntStateOf(initialStates?.count { it.lastCorrect == false } ?: 0)
    }
    var knowCount by rememberSaveable {
        mutableIntStateOf(initialStates?.count { it.selfRating == SelfRating.Know.name } ?: 0)
    }
    var fuzzyCount by rememberSaveable {
        mutableIntStateOf(initialStates?.count { it.selfRating == SelfRating.Fuzzy.name } ?: 0)
    }
    var unknownCount by rememberSaveable {
        mutableIntStateOf(initialStates?.count { it.selfRating == SelfRating.Unknown.name } ?: 0)
    }
    var finished by rememberSaveable { mutableStateOf(false) }
    var showOverview by remember { mutableStateOf(false) }
    var questionStartedAt by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // 收藏与笔记的即时状态（数据库是最终依据，这里只负责界面立刻响应）
    var favoriteIds by remember {
        mutableStateOf(items.filter { it.question.favorite }.map { it.question.id }.toSet())
    }
    var notes by remember { mutableStateOf(items.associate { it.question.id to it.note }) }
    var noteTargetId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(pagerState.currentPage) {
        questionStartedAt = System.currentTimeMillis()
    }

    if (finished) {
        ResultView(
            total = items.size,
            correct = correctCount,
            wrong = wrongCount,
            know = knowCount,
            fuzzy = fuzzyCount,
            unknown = unknownCount,
            onExit = onExit,
        )
        return
    }

    val currentPage = pagerState.currentPage

    // 提交按钮固定在页面底部，所以提交逻辑要按「当前页」来执行，而不是绑在某一道题的滑动页里
    fun submitAt(page: Int) {
        val bundle = items[page]
        val question = bundle.question
        val type = QuestionType.fromName(question.type)
        val state = states[page]
        if (state.submitted) return
        if (type.hasOptions && state.selectedLabels.isEmpty()) {
            notify("先选一个答案")
            return
        }
        if (!type.hasOptions && type.autoGraded && state.textAnswer.isBlank()) {
            notify("先填答案")
            return
        }
        if (!type.autoGraded) {
            // 主观题：不判分，直接展开参考答案，等用户自评
            states = states.toMutableList().also { it[page] = state.copy(submitted = true, lastCorrect = null) }
            return
        }
        val userAnswer = if (type.hasOptions) {
            state.selectedLabels.sorted().joinToString("")
        } else {
            state.textAnswer.trim()
        }
        val ok = Grader.isCorrect(type, question.answer, userAnswer)
        states = states.toMutableList().also { it[page] = state.copy(submitted = true, lastCorrect = ok) }
        if (ok) correctCount += 1 else wrongCount += 1
        val elapsed = System.currentTimeMillis() - questionStartedAt
        scope.launch {
            repo.recordAttempt(
                questionId = question.id,
                isCorrect = ok,
                userAnswer = userAnswer,
                durationMs = elapsed,
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = EzDimens.screenPadding, vertical = EzDimens.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${currentPage + 1} / ${items.size}",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "左右滑动翻题",
                style = EzTheme.text.hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = { showOverview = true }) { Text("总览") }
            TextButton(onClick = onExit) { Text("退出") }
        }
        LinearProgressIndicator(
            progress = { (currentPage + 1).toFloat() / items.size },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = EzDimens.screenPadding),
        )

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { page ->
            val bundle = items[page]
            val question = bundle.question
            val type = QuestionType.fromName(question.type)
            val state = states[page]

            fun updateState(transform: (ItemState) -> ItemState) {
                states = states.toMutableList().also { it[page] = transform(it[page]) }
            }

            fun currentUserAnswer(): String = when {
                type.hasOptions -> state.selectedLabels.sorted().joinToString("")
                else -> state.textAnswer.trim()
            }

            fun rate(rating: SelfRating) {
                updateState { it.copy(selfRating = rating.name) }
                when (rating) {
                    SelfRating.Know -> knowCount += 1
                    SelfRating.Fuzzy -> fuzzyCount += 1
                    SelfRating.Unknown -> unknownCount += 1
                }
                scope.launch {
                    repo.recordAttempt(
                        questionId = question.id,
                        isCorrect = rating == SelfRating.Know,
                        userAnswer = state.textAnswer.trim(),
                        selfRating = rating.name,
                        durationMs = System.currentTimeMillis() - questionStartedAt,
                    )
                }
                if (page >= items.lastIndex) {
                    finished = true
                } else {
                    scope.launch { pagerState.animateScrollToPage(page + 1) }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(EzDimens.screenPadding),
                verticalArrangement = Arrangement.spacedBy(EzDimens.m),
            ) {
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SemanticChip(type.label)
                        if (question.numberInt > 0) {
                            Text(
                                text = "  #${question.numberInt}",
                                style = EzTheme.text.hint,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { updateState { s -> s.copy(flagged = !s.flagged) } }) {
                            Text(
                                text = if (state.flagged) "⚑ 存疑" else "⚐ 存疑",
                                color = if (state.flagged) {
                                    EzTheme.color.warning
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                        TextButton(
                            onClick = {
                                val next = question.id !in favoriteIds
                                favoriteIds = if (next) favoriteIds + question.id else favoriteIds - question.id
                                scope.launch { repo.setFavorite(question.id, next) }
                            },
                        ) {
                            Text(
                                text = if (question.id in favoriteIds) "★ 收藏" else "☆ 收藏",
                                color = if (question.id in favoriteIds) {
                                    EzTheme.color.warning
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                        TextButton(onClick = { noteTargetId = question.id }) { Text("笔记") }
                    }
                    Text(text = question.stem, style = EzTheme.text.question)
                }

                // 作答前也能看到自己刚记的笔记（需在设置里打开「做题时展示笔记」，默认隐藏）
                if (showNotes && !state.submitted && notes[question.id].orEmpty().isNotBlank()) {
                    AppCard {
                        Text(text = "我的笔记", style = MaterialTheme.typography.titleMedium)
                        Text(text = notes[question.id].orEmpty(), style = EzTheme.text.analysis)
                    }
                }

                AnswerArea(
                    type = type,
                    bundle = bundle,
                    submitted = state.submitted,
                    selectedLabels = state.selectedLabels,
                    onToggleOption = { label ->
                        if (!state.submitted) {
                            updateState { s ->
                                s.copy(
                                    selectedLabels = if (type == QuestionType.Multiple) {
                                        if (label in s.selectedLabels) {
                                            s.selectedLabels - label
                                        } else {
                                            s.selectedLabels + label
                                        }
                                    } else {
                                        setOf(label)
                                    },
                                )
                            }
                        }
                    },
                    textAnswer = state.textAnswer,
                    onTextChange = { text -> if (!state.submitted) updateState { it.copy(textAnswer = text) } },
                )

                if (state.submitted) {
                    FeedbackArea(
                        type = type,
                        bundle = bundle,
                        lastCorrect = state.lastCorrect,
                        userAnswer = currentUserAnswer(),
                        noteText = if (showNotes) notes[question.id].orEmpty() else "",
                        selfRatingLabel = state.selfRating?.let { name ->
                            SelfRating.entries.firstOrNull { it.name == name }?.label
                        },
                        fromHistory = state.fromHistory,
                    )

                    if (!type.autoGraded && !state.fromHistory && state.selfRating == null) {
                        SelfRatingRow(onRate = { rating -> rate(rating) })
                    }
                }
            }
        }

        // 固定在页面底部的按钮：提交 / 看参考答案 / （最后一题）查看结果
        val bottomBundle = items.getOrNull(currentPage)
        val bottomState = states.getOrNull(currentPage)
        val bottomType = bottomBundle?.let { QuestionType.fromName(it.question.type) }
        if (bottomBundle != null && bottomState != null) {
            if (!bottomState.submitted) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = EzDimens.screenPadding, vertical = EzDimens.s),
                ) {
                    PrimaryButton(
                        text = if (bottomType?.autoGraded == true) "提交" else "看参考答案",
                        onClick = { submitAt(currentPage) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else if (currentPage == items.lastIndex) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = EzDimens.screenPadding, vertical = EzDimens.s),
                ) {
                    PrimaryButton(
                        text = "查看结果",
                        onClick = { finished = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    if (showOverview) {
        val answered = states.count { it.submitted }
        val correct = states.count { it.lastCorrect == true }
        val wrong = states.count { it.lastCorrect == false }
        val flagged = states.count { it.flagged }
        Dialog(onDismissRequest = { showOverview = false }) {
            Surface(
                shape = RoundedCornerShape(EzDimens.cardRadius),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
            ) {
                Column(modifier = Modifier.padding(EzDimens.l)) {
                    Text("本次做题总览", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "已答 $answered / ${items.size}　对 $correct　错 $wrong　存疑 $flagged",
                        style = EzTheme.text.hint,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = EzDimens.xs, bottom = EzDimens.s),
                    )
                    HorizontalDivider()
                    LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                        itemsIndexed(items) { itemIndex, item ->
                            val itemState = states[itemIndex]
                            val (label, tone) = statusOf(itemState)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showOverview = false
                                        scope.launch { pagerState.animateScrollToPage(itemIndex) }
                                    }
                                    .padding(vertical = EzDimens.s),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${itemIndex + 1}.",
                                    style = EzTheme.text.hint,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(32.dp),
                                )
                                Text(
                                    text = item.question.stem,
                                    style = EzTheme.text.hint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                SemanticChip(text = label, tone = tone)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(EzDimens.s),
                    ) {
                        TextButton(
                            onClick = { showOverview = false },
                            modifier = Modifier.weight(1f),
                        ) { Text("关闭") }
                        TextButton(
                            onClick = {
                                showOverview = false
                                finished = true
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("查看结果") }
                    }
                }
            }
        }
    }

    noteTargetId?.let { targetId ->
        MultilineTextDialog(
            title = "记笔记",
            label = "易错点、口诀、补充理解…",
            initialValue = notes[targetId].orEmpty(),
            onDismiss = { noteTargetId = null },
            onConfirm = { text ->
                notes = notes + (targetId to text)
                noteTargetId = null
                scope.launch { repo.saveNote(targetId, text) }
                notify("笔记已保存")
            },
        )
    }
}
@Composable
private fun SelfRatingRow(onRate: (SelfRating) -> Unit) {
    AppCard {
        Text(
            text = "这道题你会了吗？",
            style = MaterialTheme.typography.titleMedium,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(EzDimens.s)) {
            FilterChip(
                selected = false,
                onClick = { onRate(SelfRating.Know) },
                label = { Text("会") },
            )
            FilterChip(
                selected = false,
                onClick = { onRate(SelfRating.Fuzzy) },
                label = { Text("模糊") },
            )
            FilterChip(
                selected = false,
                onClick = { onRate(SelfRating.Unknown) },
                label = { Text("不会") },
            )
        }
    }
}

@Composable
private fun AnswerArea(
    type: QuestionType,
    bundle: QuestionBundle,
    submitted: Boolean,
    selectedLabels: Set<String>,
    onToggleOption: (String) -> Unit,
    textAnswer: String,
    onTextChange: (String) -> Unit,
) {
    val question = bundle.question
    when {
        type.hasOptions -> AppCard {
            bundle.options.sortedBy { it.sortIndex }.forEach { option ->
                val isSelected = option.label in selectedLabels
                val isCorrectOption = option.label in question.answer
                val container: Color = when {
                    submitted && isCorrectOption -> EzTheme.color.successContainer
                    submitted && isSelected && !isCorrectOption -> MaterialTheme.colorScheme.errorContainer
                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                    else -> Color.Transparent
                }
                Surface(
                    color = container,
                    shape = RoundedCornerShape(EzDimens.smallRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !submitted) { onToggleOption(option.label) },
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = EzDimens.s, horizontal = EzDimens.xs),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = "${option.label}. ${option.content}",
                            style = EzTheme.text.option,
                            modifier = Modifier.weight(1f),
                        )
                        if (submitted && isCorrectOption) {
                            Text("✓", color = EzTheme.color.success, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        type == QuestionType.Judge -> AppCard {
            Row(horizontalArrangement = Arrangement.spacedBy(EzDimens.s)) {
                listOf("对", "错").forEach { label ->
                    FilterChip(
                        selected = textAnswer == label,
                        enabled = !submitted,
                        onClick = { onTextChange(if (textAnswer == label) "" else label) },
                        label = { Text(label) },
                    )
                }
            }
        }

        else -> AppCard {
            OutlinedTextField(
                value = textAnswer,
                onValueChange = onTextChange,
                enabled = !submitted,
                label = { Text(if (type == QuestionType.Blank) "你的答案" else "你的作答（可留空直接看答案）") },
                minLines = if (type == QuestionType.Blank) 1 else 3,
                modifier = Modifier.fillMaxWidth(),
            )
            if (type == QuestionType.Blank) {
                Text(
                    text = "多个答案用 | 分隔，判分时会忽略空格和标点。",
                    style = EzTheme.text.hint,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun FeedbackArea(
    type: QuestionType,
    bundle: QuestionBundle,
    lastCorrect: Boolean?,
    userAnswer: String,
    noteText: String,
    selfRatingLabel: String? = null,
    fromHistory: Boolean = false,
) {
    val question = bundle.question
    AppCard(
        containerColor = when {
            lastCorrect == true -> EzTheme.color.successContainer
            lastCorrect == false -> MaterialTheme.colorScheme.errorContainer
            else -> MaterialTheme.colorScheme.surface
        },
    ) {
        Text(
            text = when {
                lastCorrect == true -> if (fromHistory) "上次回答正确" else "回答正确"
                lastCorrect == false -> if (fromHistory) "上次回答错误" else "回答错误"
                else -> if (fromHistory) "上次参考答案" else "参考答案"
            },
            style = MaterialTheme.typography.titleMedium,
            color = when {
                lastCorrect == true -> EzTheme.color.onSuccessContainer
                lastCorrect == false -> MaterialTheme.colorScheme.onErrorContainer
                else -> MaterialTheme.colorScheme.onSurface
            },
        )
        if (type.autoGraded) {
            Text(
                text = "你的答案：${userAnswer.ifBlank { "（空）" }}　正确答案：${question.answer}",
                style = EzTheme.text.analysis,
            )
        } else {
            Text(text = question.answer, style = EzTheme.text.analysis)
        }
        if (selfRatingLabel != null) {
            Text(text = "自评：$selfRatingLabel", style = EzTheme.text.analysis)
        }
    }

    if (question.analysis.isNotBlank()) {
        AppCard {
            Text(text = "解析", style = MaterialTheme.typography.titleMedium)
            Text(text = question.analysis, style = EzTheme.text.analysis)
        }
    }
    if (noteText.isNotBlank()) {
        AppCard {
            Text(text = "我的笔记", style = MaterialTheme.typography.titleMedium)
            Text(text = noteText, style = EzTheme.text.analysis)
        }
    }
}

@Composable
private fun ResultView(
    total: Int,
    correct: Int,
    wrong: Int,
    know: Int,
    fuzzy: Int,
    unknown: Int,
    onExit: () -> Unit,
) {
    val objective = correct + wrong
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(EzDimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(EzDimens.m),
    ) {
        Text(text = "本轮结束", style = MaterialTheme.typography.titleLarge)
        AppCard {
            Text(
                text = if (objective > 0) {
                    "客观题：$correct 对 / $wrong 错，正确率 ${
                        (correct * 100 / objective)
                    }%"
                } else {
                    "本轮没有客观题"
                },
                style = EzTheme.text.question,
            )
            Text(
                text = "共 ${total} 题",
                style = EzTheme.text.hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (know + fuzzy + unknown > 0) {
            AppCard {
                Text(text = "主观题自评", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "会 $know · 模糊 $fuzzy · 不会 $unknown",
                    style = EzTheme.text.analysis,
                )
            }
        }
        PrimaryButton(
            text = "返回",
            onClick = onExit,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

// ---------------- 背题 ----------------

@Composable
private fun ReviewPager(
    items: List<QuestionBundle>,
    startIndex: Int = 0,
    showNotes: Boolean = false,
    onExit: () -> Unit,
    repo: EzRepository,
    notify: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = startIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0)),
        pageCount = { items.size },
    )

    var favoriteIds by remember {
        mutableStateOf(items.filter { it.question.favorite }.map { it.question.id }.toSet())
    }
    var notes by remember { mutableStateOf(items.associate { it.question.id to it.note }) }
    var noteTargetId by remember { mutableStateOf<Long?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = EzDimens.screenPadding, vertical = EzDimens.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${pagerState.currentPage + 1} / ${items.size}",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Text("左右滑动翻题", style = EzTheme.text.hint, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(EzDimens.s))
            TextButton(onClick = onExit) { Text("退出") }
        }

        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            val bundle = items[page]
            ReviewPage(
                bundle = bundle,
                isFavorite = bundle.question.id in favoriteIds,
                noteText = if (showNotes) notes[bundle.question.id].orEmpty() else "",
                onToggleFavorite = {
                    val next = bundle.question.id !in favoriteIds
                    favoriteIds = if (next) {
                        favoriteIds + bundle.question.id
                    } else {
                        favoriteIds - bundle.question.id
                    }
                    scope.launch { repo.setFavorite(bundle.question.id, next) }
                },
                onEditNote = { noteTargetId = bundle.question.id },
            )
        }
    }

    noteTargetId?.let { targetId ->
        MultilineTextDialog(
            title = "记笔记",
            label = "易错点、口诀、补充理解…",
            initialValue = notes[targetId].orEmpty(),
            onDismiss = { noteTargetId = null },
            onConfirm = { text ->
                notes = notes + (targetId to text)
                noteTargetId = null
                scope.launch { repo.saveNote(targetId, text) }
                notify("笔记已保存")
            },
        )
    }
}

@Composable
private fun ReviewPage(
    bundle: QuestionBundle,
    isFavorite: Boolean,
    noteText: String,
    onToggleFavorite: () -> Unit,
    onEditNote: () -> Unit,
) {
    val question = bundle.question
    val type = QuestionType.fromName(question.type)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = EzDimens.screenPadding)
            .padding(bottom = EzDimens.xl),
        verticalArrangement = Arrangement.spacedBy(EzDimens.m),
    ) {
        AppCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SemanticChip(type.label)
                if (question.numberInt > 0) {
                    Text(
                        text = "  #${question.numberInt}",
                        style = EzTheme.text.hint,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onToggleFavorite) {
                    Text(
                        text = if (isFavorite) "★ 已收藏" else "☆ 收藏",
                        color = if (isFavorite) {
                            EzTheme.color.warning
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                TextButton(onClick = onEditNote) { Text("笔记") }
            }
            Text(text = question.stem, style = EzTheme.text.question)
            if (type.hasOptions) {
                bundle.options.sortedBy { it.sortIndex }.forEach { option ->
                    val isCorrect = option.label in question.answer
                    Text(
                        text = "${option.label}. ${option.content}",
                        style = EzTheme.text.option,
                        color = if (isCorrect) EzTheme.color.success else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (isCorrect) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }

        AppCard(containerColor = EzTheme.color.successContainer) {
            Text(
                text = "答案",
                style = MaterialTheme.typography.titleMedium,
                color = EzTheme.color.onSuccessContainer,
            )
            Text(
                text = question.answer.ifBlank { "（暂无答案）" },
                style = EzTheme.text.question,
                color = EzTheme.color.onSuccessContainer,
            )
        }

        if (question.analysis.isNotBlank()) {
            AppCard {
                Text(text = "解析", style = MaterialTheme.typography.titleMedium)
                Text(text = question.analysis, style = EzTheme.text.analysis)
            }
        }

        if (noteText.isNotBlank()) {
            AppCard {
                Text(text = "我的笔记", style = MaterialTheme.typography.titleMedium)
                Text(text = noteText, style = EzTheme.text.analysis)
            }
        }

        if (bundle.tags.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(EzDimens.s)) {
                bundle.tags.forEach { tag -> SemanticChip(tag) }
            }
        }
    }
}