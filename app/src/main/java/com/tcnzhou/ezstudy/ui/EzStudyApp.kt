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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.tcnzhou.ezstudy.data.EzRepository
import com.tcnzhou.ezstudy.ui.bank.BankScreen
import com.tcnzhou.ezstudy.ui.draftbox.DraftBoxScreen
import com.tcnzhou.ezstudy.ui.bank.QuestionEditScreen
import com.tcnzhou.ezstudy.ui.bank.QuestionListScreen
import com.tcnzhou.ezstudy.ui.bank.SubjectDetailScreen
import com.tcnzhou.ezstudy.ui.backup.BackupScreen
import com.tcnzhou.ezstudy.ui.gallery.ComponentGalleryScreen
import com.tcnzhou.ezstudy.ui.history.HistoryScreen
import com.tcnzhou.ezstudy.ui.homework.HomeworkScreen
import com.tcnzhou.ezstudy.ui.importer.ImportScreen
import com.tcnzhou.ezstudy.ui.nav.Destination
import com.tcnzhou.ezstudy.ui.nav.MainTab
import com.tcnzhou.ezstudy.ui.nav.rememberNavState
import com.tcnzhou.ezstudy.ui.practice.PracticeHomeScreen
import com.tcnzhou.ezstudy.ui.profile.ProfileScreen
import com.tcnzhou.ezstudy.ui.quiz.QuizLaunch
import com.tcnzhou.ezstudy.ui.quiz.QuizMode
import com.tcnzhou.ezstudy.ui.quiz.QuizRunnerScreen
import com.tcnzhou.ezstudy.ui.quiz.QuizSetupScreen
import com.tcnzhou.ezstudy.ui.quiz.QuizSource
import com.tcnzhou.ezstudy.ui.settings.AiSettingsScreen
import com.tcnzhou.ezstudy.ui.stats.StatsScreen
import com.tcnzhou.ezstudy.ui.theme.EZstudyTheme
import com.tcnzhou.ezstudy.ui.wrongbook.WrongBookScreen
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EzStudyApp() {
    val nav = rememberNavState()
    val context = LocalContext.current
    val repo = remember(context) { EzRepository(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val notify: (String) -> Unit = { message ->
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    BackHandler(enabled = nav.canPop) { nav.pop() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (nav.top == Destination.Tabs && nav.tab == MainTab.Bank) {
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
            when (val current = nav.top) {
                Destination.Tabs -> when (nav.tab) {
                    MainTab.Practice -> PracticeHomeScreen(
                        repo = repo,
                        onStartQuiz = { nav.push(Destination.QuizSetup) },
                        onStartFavoriteQuiz = {
                            nav.push(
                                Destination.QuizRun(
                                    QuizLaunch(
                                        mode = QuizMode.Practice,
                                        source = QuizSource.Favorite,
                                        count = 9999,
                                        random = true,
                                    ),
                                ),
                            )
                        },
                        onOpenWrongBook = { nav.push(Destination.WrongBook) },
                        onOpenStats = { nav.push(Destination.Stats) },
                        onOpenHistory = { nav.push(Destination.History) },
                        onOpenBank = { nav.selectTab(MainTab.Bank) },
                    )

                    MainTab.Bank -> BankScreen(
                        repo = repo,
                        onOpenSubject = { subjectId -> nav.push(Destination.SubjectDetail(subjectId)) },
                        onOpenAllQuestions = { nav.push(Destination.QuestionList(chapterId = -1, subjectId = -1)) },
                        onOpenImport = { nav.push(Destination.Import) },
                        onOpenDrafts = { nav.push(Destination.DraftBox) },
                        onOpenWrongBook = { nav.push(Destination.WrongBook) },
                        onOpenHistory = { nav.push(Destination.History) },
                        notify = notify,
                    )

                    MainTab.Homework -> HomeworkScreen(repo = repo, notify = notify)

                    MainTab.Profile -> ProfileScreen(
                        repo = repo,
                        onOpenAiSettings = { nav.push(Destination.AiSettings) },
                        onOpenGallery = { nav.push(Destination.ComponentGallery) },
                        onOpenBackup = { nav.push(Destination.Backup) },
                        onOpenWrongBook = { nav.push(Destination.WrongBook) },
                        onOpenStats = { nav.push(Destination.Stats) },
                        notify = notify,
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

                Destination.QuizSetup -> QuizSetupScreen(
                    repo = repo,
                    onStart = { launch -> nav.push(Destination.QuizRun(launch)) },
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

                Destination.Backup -> BackupScreen(repo = repo, notify = notify)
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
