package com.tcnzhou.ezstudy.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tcnzhou.ezstudy.data.EzRepository
import com.tcnzhou.ezstudy.BuildConfig
import com.tcnzhou.ezstudy.data.prefs.SettingsStore
import com.tcnzhou.ezstudy.ui.common.AppCard
import com.tcnzhou.ezstudy.ui.common.ConfirmDialog
import com.tcnzhou.ezstudy.ui.common.SectionTitle
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme
import kotlinx.coroutines.launch

/**
 * 设置：个人资料（头像/昵称）、显示模式、AI 接入、题库包、备份与恢复、测试工具、关于。
 */
@Composable
fun SettingsScreen(
    repo: EzRepository,
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
    onOpenProfileEdit: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onOpenQuizPack: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenGallery: () -> Unit,
    notify: (String) -> Unit,
) {
    val context = LocalContext.current
    val settings = remember { SettingsStore(context) }
    val scope = rememberCoroutineScope()

    // 隐藏入口：连点"关于"5 次进入组件样例页
    var aboutTapCount by rememberSaveable { mutableIntStateOf(0) }
    var busy by rememberSaveable { mutableStateOf(false) }
    var showClearConfirm by rememberSaveable { mutableStateOf(false) }
    var showThemeDialog by rememberSaveable { mutableStateOf(false) }
    var showNotes by rememberSaveable { mutableStateOf(settings.showNotesInQuiz) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(EzDimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(EzDimens.m),
    ) {
        AppCard(contentPadding = 0.dp, spacing = 0.dp) {
            SettingRow(
                title = "个人资料",
                subtitle = "头像、昵称",
                onClick = onOpenProfileEdit,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SettingRow(
                title = "显示模式",
                subtitle = themeLabel(themeMode),
                onClick = { showThemeDialog = true },
            )
        }

        AppCard(contentPadding = 0.dp, spacing = 0.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = EzDimens.rowMinHeight)
                    .padding(horizontal = EzDimens.l, vertical = EzDimens.m),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(EzDimens.xs),
                ) {
                    Text(
                        text = "做题时展示笔记",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "关闭时做题界面不显示「我的笔记」卡片；点「笔记」仍可查看和编辑",
                        style = EzTheme.text.hint,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = showNotes,
                    onCheckedChange = {
                        showNotes = it
                        settings.showNotesInQuiz = it
                    },
                )
            }
        }

        AppCard(contentPadding = 0.dp, spacing = 0.dp) {
            SettingRow(
                title = "AI 接入设置",
                subtitle = "全自动导入用的地址 / Key / 模型名",
                onClick = onOpenAiSettings,
            )
        }

        AppCard(contentPadding = 0.dp, spacing = 0.dp) {
            SettingRow(
                title = "题库包",
                subtitle = "把一个学科打包给朋友，或导入别人发来的题库包",
                onClick = onOpenQuizPack,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SettingRow(
                title = "备份与恢复",
                subtitle = "完整备份换手机；恢复会覆盖当前全部数据",
                onClick = onOpenBackup,
            )
        }

        AppCard {
            SectionTitle("测试工具（验收用）")
            Text(
                text = "「演示数据」会建 1 个学科 + 1 个章节 + 6 道题，六种题型各一道，带解析、笔记和标签，用来快速看效果。" +
                    "「压测数据」用来验证 1000 题量级下列表是否流畅。验收完都可以整科删掉。",
                style = EzTheme.text.hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(EzDimens.s)) {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        scope.launch {
                            repo.seedDemoData()
                            busy = false
                            notify("已生成演示数据：1 学科 1 章节 6 题")
                        }
                    },
                ) { Text("生成演示数据") }
                TextButton(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        scope.launch {
                            repo.seedFakeData(totalQuestions = 1000, perChapter = 100)
                            busy = false
                            notify("已生成 1000 道压测题（10 个章节）")
                        }
                    },
                ) { Text(if (busy) "生成中…" else "生成 1000 道压测题") }
            }
            TextButton(
                enabled = !busy,
                onClick = { showClearConfirm = true },
            ) {
                Text("清空全部数据", color = MaterialTheme.colorScheme.error)
            }
        }

        AppCard(contentPadding = 0.dp, spacing = 0.dp) {
            SettingRow(
                title = "关于 EZstudy",
                subtitle = if (aboutTapCount == 0) {
                    "版本 ${BuildConfig.VERSION_NAME} · 刷题 + 作业"
                } else {
                    "再点 ${5 - aboutTapCount} 次查看组件样例"
                },
                onClick = {
                    aboutTapCount += 1
                    if (aboutTapCount >= 5) {
                        aboutTapCount = 0
                        onOpenGallery()
                    }
                },
            )
        }

        Text(
            text = "数据只存在这台手机上。换手机请用「备份与恢复」。",
            style = EzTheme.text.hint,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = EzDimens.xs),
        )
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("显示模式") },
            text = {
                Column {
                    listOf(
                        SettingsStore.THEME_SYSTEM to "跟随系统",
                        SettingsStore.THEME_LIGHT to "浅色",
                        SettingsStore.THEME_DARK to "深色",
                    ).forEach { (value, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showThemeDialog = false
                                    onThemeModeChange(value)
                                }
                                .padding(vertical = EzDimens.s),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = themeMode == value,
                                onClick = null,
                            )
                            Spacer(Modifier.width(EzDimens.s))
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) { Text("关闭") }
            },
        )
    }

    if (showClearConfirm) {
        ConfirmDialog(
            title = "清空全部数据？",
            message = "所有学科、章节、题目、笔记、标签都会删除，无法恢复。这个操作只该在你验收完压测数据后用。",
            confirmLabel = "确认清空",
            onDismiss = { showClearConfirm = false },
            onConfirm = {
                showClearConfirm = false
                busy = true
                scope.launch {
                    repo.clearAllData()
                    busy = false
                    notify("已清空全部数据")
                }
            },
        )
    }
}

private fun themeLabel(mode: String): String = when (mode) {
    SettingsStore.THEME_LIGHT -> "浅色"
    SettingsStore.THEME_DARK -> "深色"
    else -> "跟随系统"
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = EzDimens.rowMinHeight)
            .padding(horizontal = EzDimens.l, vertical = EzDimens.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(EzDimens.xs),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = EzTheme.text.hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = "›",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
