package com.tcnzhou.ezstudy.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.tcnzhou.ezstudy.data.EzRepository
import com.tcnzhou.ezstudy.ui.backup.BackupRestoreScreen
import com.tcnzhou.ezstudy.ui.backup.QuizPackScreen
import com.tcnzhou.ezstudy.ui.bank.BankScreen
import com.tcnzhou.ezstudy.ui.bank.ChapterPracticeScreen
import com.tcnzhou.ezstudy.ui.bank.FavoritesScreen
import com.tcnzhou.ezstudy.ui.draftbox.DraftBoxScreen
import com.tcnzhou.ezstudy.ui.bank.QuestionEditScreen
import com.tcnzhou.ezstudy.ui.bank.QuestionListScreen
import com.tcnzhou.ezstudy.ui.bank.SubjectDetailScreen
import com.tcnzhou.ezstudy.ui.gallery.ComponentGalleryScreen
import com.tcnzhou.ezstudy.ui.history.HistoryScreen
import com.tcnzhou.ezstudy.ui.homework.HomeworkScreen
import com.tcnzhou.ezstudy.ui.importer.ImportScreen
import com.tcnzhou.ezstudy.ui.nav.Destination
import com.tcnzhou.ezstudy.ui.nav.MainTab
import com.tcnzhou.ezstudy.ui.nav.rememberNavState
import com.tcnzhou.ezstudy.ui.nav.toRoute
import com.tcnzhou.ezstudy.ui.profile.ProfileScreen
import com.tcnzhou.ezstudy.ui.quiz.QuizRunnerScreen
import com.tcnzhou.ezstudy.ui.settings.AiSettingsScreen
import com.tcnzhou.ezstudy.ui.settings.ProfileEditScreen
import com.tcnzhou.ezstudy.ui.settings.SettingsScreen
import com.tcnzhou.ezstudy.ui.stats.StatsScreen
import com.tcnzhou.ezstudy.ui.theme.EZstudyTheme
import com.tcnzhou.ezstudy.ui.wrongbook.WrongBookScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EzStudyApp(
    themeMode: String = "system",
    onThemeModeChange: (String) -> Unit = {},
) {
    val nav = rememberNavState()
    val context = LocalContext.current
    val repo = remember(context) { EzRepository(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val saveableStateHolder = rememberSaveableStateHolder()

    // 提示条显示时长：1 秒自动收起（系统默认 Short 约 4 秒，这里自己计时）
    var notifySeq by remember { mutableIntStateOf(0) }
    val notify: (String) -> Unit = { message ->
        notifySeq += 1
        val seq = notifySeq
        snackbarHostState.currentSnackbarData?.dismiss()
        scope.launch {
            launch {
                snackbarHostState.showSnackbar(
                    message = message,
                    duration = SnackbarDuration.Indefinite,
                )
            }
            delay(SNACKBAR_DURATION_MS)
            if (seq == notifySeq) {
                snackbarHostState.currentSnackbarData?.dismiss()
            }
        }
    }

    BackHandler(enabled = nav.canPop) { nav.pop() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (nav.top is Destination.ChapterPractice) {
                // 做题界面自带顶栏（返回 / 章节名 / 刷新 / 题目管理）
            } else if (nav.top == Destination.Tabs && nav.tab == MainTab.Bank) {
                // 题库首页：左菜单（待定）/ 居中标题 / 右搜索（待定）
                CenterAlignedTopAppBar(
                    title = { Text("题库") },
                    navigationIcon = {
                        IconButton(onClick = { notify("菜单功能待定") }) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = "菜单",
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { notify("搜索功能待定") }) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "搜索",
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                        actionIconContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                )
            } else {
                TopAppBar(
                    title = { Text(nav.title) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                    navigationIcon = {
                        if (nav.canPop) {
                            IconButton(onClick = { nav.pop() }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "返回",
                                )
                            }
                        }
                    },
                )
            }
        },
        bottomBar = {
            if (nav.top == Destination.Tabs) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    MainTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = nav.tab == tab,
                            onClick = { nav.selectTab(tab) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // 按目的地保存 rememberSaveable 状态：从刷题页返回做题界面时，
            // 筛选条件/题号网格状态不丢；切换 Tab 也各存各的。
            val stateKey = if (nav.top == Destination.Tabs) {
                "tabs:${nav.tab.name}"
            } else {
                nav.top.toRoute()
            }
            saveableStateHolder.SaveableStateProvider(stateKey) {
            when (val current = nav.top) {
                Destination.Tabs -> when (nav.tab) {
                    MainTab.Bank -> BankScreen(
                        repo = repo,
                        onOpenChapter = { chapterId, subjectId ->
                            nav.push(Destination.ChapterPractice(chapterId, subjectId))
                        },
                        onOpenAllQuestions = { nav.push(Destination.QuestionList(chapterId = -1, subjectId = -1)) },
                        onOpenImport = { nav.push(Destination.Import) },
                        onOpenDrafts = { nav.push(Destination.DraftBox) },
                        onOpenWrongBook = { nav.push(Destination.WrongBook) },
                        onOpenHistory = { nav.push(Destination.History) },
                        onOpenFavorites = { nav.push(Destination.Favorites) },
                        onManageSubject = { subjectId -> nav.push(Destination.SubjectDetail(subjectId)) },
                        notify = notify,
                    )

                    MainTab.Homework -> HomeworkScreen(repo = repo, notify = notify)

                    MainTab.Profile -> ProfileScreen(
                        onOpenWrongBook = { nav.push(Destination.WrongBook) },
                        onOpenFavorites = { nav.push(Destination.Favorites) },
                        onOpenHistory = { nav.push(Destination.History) },
                        onOpenStats = { nav.push(Destination.Stats) },
                        onOpenImport = { nav.push(Destination.Import) },
                        onOpenDrafts = { nav.push(Destination.DraftBox) },
                        onOpenAllQuestions = {
                            nav.push(Destination.QuestionList(chapterId = -1, subjectId = -1))
                        },
                        onOpenBackup = { nav.push(Destination.Backup) },
                        onOpenSettings = { nav.push(Destination.Settings) },
                    )
                }

                Destination.AiSettings -> AiSettingsScreen(
                    onSaved = { message -> notify(message) },
                )

                Destination.ComponentGallery -> ComponentGalleryScreen()

                is Destination.SubjectDetail -> SubjectDetailScreen(
                    repo = repo,
                    subjectId = current.subjectId,
                    onOpenChapter = { chapterId ->
                        nav.push(
                            Destination.QuestionList(
                                chapterId = chapterId,
                                subjectId = current.subjectId,
                            ),
                        )
                    },
                    onDeleted = { nav.pop() },
                    notify = notify,
                )

                is Destination.QuestionList -> QuestionListScreen(
                    repo = repo,
                    chapterId = current.chapterId,
                    subjectId = current.subjectId,
                    onOpenQuestion = { questionId ->
                        nav.push(
                            Destination.QuestionEdit(
                                chapterId = current.chapterId,
                                subjectId = current.subjectId,
                                questionId = questionId,
                            ),
                        )
                    },
                    onToggleFavorite = { questionId -> scope.launch { repo.toggleFavorite(questionId) } },
                    notify = notify,
                )

                is Destination.QuestionEdit -> QuestionEditScreen(
                    repo = repo,
                    chapterId = current.chapterId,
                    subjectId = current.subjectId,
                    questionId = current.questionId,
                    onSaved = { nav.pop() },
                    notify = notify,
                )

                is Destination.ChapterPractice -> ChapterPracticeScreen(
                    repo = repo,
                    chapterId = current.chapterId,
                    subjectId = current.subjectId,
                    onBack = { nav.pop() },
                    onOpenQuestionList = { chapterId, subjectId ->
                        nav.push(Destination.QuestionList(chapterId = chapterId, subjectId = subjectId))
                    },
                    onStartQuiz = { launch -> nav.push(Destination.QuizRun(launch)) },
                    notify = notify,
                )

                Destination.Favorites -> FavoritesScreen(
                    repo = repo,
                    onStartQuiz = { launch -> nav.push(Destination.QuizRun(launch)) },
                )

                is Destination.QuizRun -> QuizRunnerScreen(
                    repo = repo,
                    launch = current.launch,
                    onExit = { nav.pop() },
                    notify = notify,
                )

                Destination.WrongBook -> WrongBookScreen(
                    repo = repo,
                    onStartQuiz = { launch -> nav.push(Destination.QuizRun(launch)) },
                    onOpenQuestion = { questionId ->
                        nav.push(
                            Destination.QuestionEdit(
                                chapterId = -1,
                                subjectId = -1,
                                questionId = questionId,
                            ),
                        )
                    },
                )

                Destination.Stats -> StatsScreen(repo = repo)

                Destination.History -> HistoryScreen(
                    repo = repo,
                    onOpenQuestion = { subjectId, chapterId, questionId ->
                        nav.push(
                            Destination.QuestionEdit(
                                chapterId = chapterId,
                                subjectId = subjectId,
                                questionId = questionId,
                            ),
                        )
                    },
                )

                Destination.DraftBox -> DraftBoxScreen(
                    repo = repo,
                    onEdit = { subjectId, chapterId, questionId ->
                        nav.push(
                            Destination.QuestionEdit(
                                chapterId = chapterId,
                                subjectId = subjectId,
                                questionId = questionId,
                            ),
                        )
                    },
                )

                Destination.Import -> ImportScreen(repo = repo, notify = notify)

                Destination.Backup -> BackupRestoreScreen(repo = repo, notify = notify)

                Destination.Settings -> SettingsScreen(
                    repo = repo,
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange,
                    onOpenProfileEdit = { nav.push(Destination.ProfileEdit) },
                    onOpenAiSettings = { nav.push(Destination.AiSettings) },
                    onOpenQuizPack = { nav.push(Destination.QuizPack) },
                    onOpenBackup = { nav.push(Destination.Backup) },
                    onOpenGallery = { nav.push(Destination.ComponentGallery) },
                    notify = notify,
                )

                Destination.ProfileEdit -> ProfileEditScreen(
                    onDone = { nav.pop() },
                    notify = notify,
                )

                Destination.QuizPack -> QuizPackScreen(repo = repo, notify = notify)
            }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EzStudyAppPreview() {
    EZstudyTheme {
        EzStudyApp()
    }
}

private const val SNACKBAR_DURATION_MS = 1_000L
