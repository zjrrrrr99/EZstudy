package com.tcnzhou.ezstudy.ui.nav

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import com.tcnzhou.ezstudy.ui.quiz.QuizLaunch

/**
 * 全屏页面。底部 Tab 属于 [Destination.Tabs] 内部状态，不单独占栈。
 *
 * 页面参数直接放在 data class 里，栈用 route 字符串持久化（见 [toRoute]），
 * 这样进程被杀后能恢复到原页面。
 */
sealed interface Destination {
    data object Tabs : Destination
    data object AiSettings : Destination
    data object ComponentGallery : Destination
    data class SubjectDetail(val subjectId: Long) : Destination
    data class QuestionList(val chapterId: Long, val subjectId: Long) : Destination
    data class QuestionEdit(
        val chapterId: Long,
        val subjectId: Long,
        val questionId: Long? = null,
    ) : Destination

    /** 章节做题界面：筛选 + 题号网格。 */
    data class ChapterPractice(val chapterId: Long, val subjectId: Long) : Destination
    data object Settings : Destination
    data object ProfileEdit : Destination
    data object QuizPack : Destination
    data object Favorites : Destination
    data class QuizRun(val launch: QuizLaunch, val runId: Long = 0L) : Destination
    data object WrongBook : Destination
    data object Stats : Destination
    data object Import : Destination
    data object History : Destination
    data object DraftBox : Destination
    data object Backup : Destination
}

/** 底部三个主 Tab。 */
enum class MainTab(val label: String, val icon: ImageVector) {
    Bank("题库", Icons.AutoMirrored.Filled.List),
    Homework("作业", Icons.Filled.Notifications),
    Profile("我的", Icons.Filled.Person),
}

fun Destination.toRoute(): String = when (this) {
    Destination.Tabs -> "tabs"
    Destination.AiSettings -> "ai"
    Destination.ComponentGallery -> "gallery"
    is Destination.SubjectDetail -> "subject:$subjectId"
    is Destination.QuestionList -> "list:$chapterId:$subjectId"
    is Destination.QuestionEdit -> "edit:$chapterId:$subjectId:${questionId ?: -1L}"
    is Destination.ChapterPractice -> "chapter:$chapterId:$subjectId"
    Destination.Favorites -> "favorites"
    is Destination.QuizRun -> "quizrun:$runId:${launch.toRoute()}"
    Destination.WrongBook -> "wrongbook"
    Destination.Stats -> "stats"
    Destination.Import -> "import"
    Destination.History -> "history"
    Destination.DraftBox -> "drafts"
    Destination.Backup -> "backup"
    Destination.Settings -> "settings"
    Destination.ProfileEdit -> "profileedit"
    Destination.QuizPack -> "quizpack"
}

fun destinationFromRoute(route: String): Destination {
    val parts = route.split(":")
    fun at(index: Int): Long = parts.getOrNull(index)?.toLongOrNull() ?: -1L
    return when (parts.firstOrNull()) {
        "ai" -> Destination.AiSettings
        "gallery" -> Destination.ComponentGallery
        "subject" -> Destination.SubjectDetail(at(1))
        "list" -> Destination.QuestionList(chapterId = at(1), subjectId = at(2))
        "edit" -> Destination.QuestionEdit(
            chapterId = at(1),
            subjectId = at(2),
            questionId = at(3).takeIf { it > 0 },
        )

        "chapter" -> Destination.ChapterPractice(chapterId = at(1), subjectId = at(2))
        "favorites" -> Destination.Favorites
        "quizrun" -> Destination.QuizRun(
            launch = QuizLaunch.fromParts(parts.drop(2)),
            runId = parts.getOrNull(1)?.toLongOrNull() ?: 0L,
        )

        // 旧版本的存档（没有 runId），仍能恢复
        "quiz" -> Destination.QuizRun(QuizLaunch.fromParts(parts))
        "wrongbook" -> Destination.WrongBook
        "stats" -> Destination.Stats
        "import" -> Destination.Import
        "history" -> Destination.History
        "drafts" -> Destination.DraftBox
        "backup" -> Destination.Backup
        "settings" -> Destination.Settings
        "profileedit" -> Destination.ProfileEdit
        "quizpack" -> Destination.QuizPack
        else -> Destination.Tabs
    }
}

@Stable
class NavState(
    initialTab: MainTab = MainTab.Bank,
    initialStack: List<Destination> = listOf(Destination.Tabs),
) {
    var tab by mutableStateOf(initialTab)
        private set

    private val stack = mutableStateListOf<Destination>().apply { addAll(initialStack) }

    val top: Destination get() = stack.last()
    val destinations: List<Destination> get() = stack.toList()
    val canPop: Boolean get() = stack.size > 1

    val title: String
        get() = when (val current = top) {
            Destination.Tabs -> tab.label
            Destination.AiSettings -> "AI 接入设置"
            Destination.ComponentGallery -> "组件样例"
            is Destination.SubjectDetail -> "学科"
            is Destination.QuestionList -> if (current.chapterId < 0) "全部题目" else "题目列表"
            is Destination.QuestionEdit -> if (current.questionId == null) "新增题目" else "编辑题目"
            is Destination.ChapterPractice -> "做题"
            Destination.Favorites -> "收藏夹"
            is Destination.QuizRun -> if (current.launch.mode.name == "Review") "背题" else "刷题"
            Destination.WrongBook -> "错题本"
            Destination.Stats -> "刷题统计"
            Destination.Import -> "批量导入"
            Destination.History -> "做题历史"
            Destination.DraftBox -> "草稿箱"
            Destination.Backup -> "备份与恢复"
            Destination.Settings -> "设置"
            Destination.ProfileEdit -> "个人资料"
            Destination.QuizPack -> "题库包"
        }

    fun selectTab(next: MainTab) {
        tab = next
        while (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    fun push(destination: Destination) {
        // 每次进刷题页都换一个新的 runId：route 里带 runId，保存的界面状态 key 也就不同，
        // 不会把上次刷到第几题、哪些已作答的状态恢复出来（退出重进应该重新开始）。
        val next = if (destination is Destination.QuizRun && destination.runId == 0L) {
            destination.copy(runId = System.nanoTime())
        } else {
            destination
        }
        if (stack.last() != next) stack.add(next)
    }

    fun pop() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }
}

@Composable
fun rememberNavState(initialTab: MainTab = MainTab.Bank): NavState {
    val saver = listSaver<NavState, String>(
        save = { nav -> listOf(nav.tab.name) + nav.destinations.map { it.toRoute() } },
        restore = { saved ->
            val tab = MainTab.entries.firstOrNull { it.name == saved.firstOrNull() } ?: initialTab
            val stack = saved.drop(1)
                .map { destinationFromRoute(it) }
                .ifEmpty { listOf(Destination.Tabs) }
            NavState(initialTab = tab, initialStack = stack)
        },
    )
    return rememberSaveable(saver = saver) { NavState(initialTab = initialTab) }
}
