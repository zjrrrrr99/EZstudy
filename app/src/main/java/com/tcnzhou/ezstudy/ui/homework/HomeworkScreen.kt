package com.tcnzhou.ezstudy.ui.homework

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.tcnzhou.ezstudy.data.EzRepository
import com.tcnzhou.ezstudy.data.local.HomeworkEntity
import com.tcnzhou.ezstudy.ui.common.AppCard
import com.tcnzhou.ezstudy.ui.common.ChipTone
import com.tcnzhou.ezstudy.ui.common.ConfirmDialog
import com.tcnzhou.ezstudy.ui.common.EmptyState
import com.tcnzhou.ezstudy.ui.common.PrimaryButton
import com.tcnzhou.ezstudy.ui.common.SectionTitle
import com.tcnzhou.ezstudy.ui.common.SemanticChip
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme
import com.tcnzhou.ezstudy.util.TimeText
import kotlinx.coroutines.launch

@Composable
fun HomeworkScreen(
    repo: EzRepository,
    notify: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val homeworkFlow = remember { repo.observeHomeworks() }
    val items by homeworkFlow.collectAsState(initial = emptyList())

    var editing by remember { mutableStateOf<HomeworkEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<HomeworkEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(EzDimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(EzDimens.m),
    ) {
        Text(
            text = "记平台、课程、作业名和截止时间。长按作业卡片可以写日历、编辑或删除。",
            style = EzTheme.text.analysis,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        AppCard {
            SectionTitle("怎么提醒")
            Text(
                text = "点作业卡片长按菜单里的「写日历」，把截止时间写进系统日历，" +
                    "由日历 App 负责提醒——这是最可靠的方式，也不受后台限制影响。",
                style = EzTheme.text.hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        PrimaryButton(
            text = "新增作业",
            onClick = {
                editing = null
                showEditor = true
            },
            modifier = Modifier.fillMaxWidth(),
        )

        if (items.isEmpty()) {
            EmptyState(
                title = "还没有作业",
                body = "点上面「新增作业」，把平台、课程、截止时间填上。",
            )
        } else {
            items.forEach { homework ->
                HomeworkCard(
                    homework = homework,
                    onEdit = {
                        editing = homework
                        showEditor = true
                    },
                    onToggleDone = {
                        scope.launch {
                            val next = if (homework.status == "done") "active" else "done"
                            repo.setHomeworkStatus(homework.id, next)
                        }
                    },
                    onDelete = { pendingDelete = homework },
                    onCalendar = { addToCalendar(context, homework, notify) },
                )
            }
        }
    }

    if (showEditor) {
        HomeworkEditorDialog(
            initial = editing,
            onDismiss = { showEditor = false },
            onSave = { entity ->
                scope.launch {
                    repo.saveHomework(entity)
                    showEditor = false
                    notify(if (entity.id == 0L) "已添加作业" else "已保存")
                }
            },
        )
    }

    pendingDelete?.let { target ->
        ConfirmDialog(
            title = "删除这条作业？",
            message = "「${target.title}」将被删除，无法恢复。",
            onDismiss = { pendingDelete = null },
            onConfirm = {
                pendingDelete = null
                scope.launch {
                    repo.deleteHomework(target.id)
                    notify("已删除作业")
                }
            },
        )
    }
}

@Composable
private fun HomeworkCard(
    homework: HomeworkEntity,
    onEdit: () -> Unit,
    onToggleDone: () -> Unit,
    onDelete: () -> Unit,
    onCalendar: () -> Unit,
) {
    val done = homework.status == "done"
    val urgency = TimeText.urgency(homework.dueAt)
    var menuOpen by remember { mutableStateOf(false) }

    AppCard(
        onLongClick = { menuOpen = true },
        containerColor = if (done) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.Top) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(EzDimens.xs),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SemanticChip(homework.platform, ChipTone.Neutral)
                        when {
                            done -> SemanticChip(
                                "已完成",
                                ChipTone.Success,
                                modifier = Modifier.padding(start = EzDimens.s),
                            )

                            urgency == 0 -> SemanticChip(
                                "已逾期",
                                ChipTone.Danger,
                                modifier = Modifier.padding(start = EzDimens.s),
                            )

                            urgency <= 1 -> SemanticChip(
                                "紧急",
                                ChipTone.Warning,
                                modifier = Modifier.padding(start = EzDimens.s),
                            )
                        }
                    }

                    Text(
                        text = homework.title,
                        style = EzTheme.text.option,
                        textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${homework.course} · 截止 ${TimeText.dueLabel(homework.dueAt)}",
                        style = EzTheme.text.hint,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = if (done) "已完成" else TimeText.countdown(homework.dueAt),
                        style = EzTheme.text.hint,
                        color = when {
                            done -> MaterialTheme.colorScheme.onSurfaceVariant
                            urgency == 0 -> EzTheme.color.danger
                            urgency == 1 -> EzTheme.color.danger
                            urgency == 2 -> EzTheme.color.warning
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    if (homework.note.isNotBlank()) {
                        Text(
                            text = homework.note,
                            style = EzTheme.text.hint,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // 最右边只放"标记完成"，其余操作收进长按菜单
                TextButton(onClick = onToggleDone) {
                    Text(
                        text = if (done) "撤销完成" else "标记完成",
                        color = if (done) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            EzTheme.color.success
                        },
                    )
                }
            }

            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
            ) {
                DropdownMenuItem(
                    text = { Text("写日历") },
                    onClick = {
                        menuOpen = false
                        onCalendar()
                    },
                )
                DropdownMenuItem(
                    text = { Text("编辑") },
                    onClick = {
                        menuOpen = false
                        onEdit()
                    },
                )
                DropdownMenuItem(
                    text = { Text("删除", color = MaterialTheme.colorScheme.error) },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    },
                )
            }
        }
    }
}

// ---------------- 编辑弹窗 ----------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeworkEditorDialog(
    initial: HomeworkEntity?,
    onDismiss: () -> Unit,
    onSave: (HomeworkEntity) -> Unit,
) {
    var platform by rememberSaveable { mutableStateOf(initial?.platform ?: "") }
    var course by rememberSaveable { mutableStateOf(initial?.course ?: "") }
    var title by rememberSaveable { mutableStateOf(initial?.title ?: "") }
    var note by rememberSaveable { mutableStateOf(initial?.note ?: "") }
    var dueAt by rememberSaveable { mutableLongStateOf(initial?.dueAt ?: TimeText.tonight()) }
    var hoursInput by rememberSaveable { mutableStateOf("") }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        androidx.compose.material3.Surface(
            shape = androidx.compose.foundation.shape.RoundedCornerShape(EzDimens.cardRadius),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(EzDimens.l),
                verticalArrangement = Arrangement.spacedBy(EzDimens.s),
            ) {
                Text(
                    text = if (initial == null) "新增作业" else "编辑作业",
                    style = MaterialTheme.typography.titleMedium,
                )

                OutlinedTextField(
                    value = platform,
                    onValueChange = { platform = it },
                    label = { Text("平台（学习通 / 雨课堂…）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = course,
                    onValueChange = { course = it },
                    label = { Text("课程") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("作业名") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                SectionTitle("截止时间")
                Text(
                    text = TimeText.fullLabel(dueAt),
                    style = EzTheme.text.question,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(EzDimens.xs)) {
                    TextButton(onClick = { showDatePicker = true }) { Text("选日期") }
                    TextButton(onClick = { showTimePicker = true }) { Text("选时间") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(EzDimens.xs)) {
                    TextButton(onClick = { dueAt = TimeText.tonight() }) { Text("今晚 23:59") }
                    TextButton(onClick = { dueAt = TimeText.afterHours(24.0) }) { Text("24 小时后") }
                    TextButton(onClick = { dueAt = TimeText.afterHours(72.0) }) { Text("3 天后") }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = hoursInput,
                        onValueChange = { hoursInput = it },
                        label = { Text("还有几小时") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            val hours = hoursInput.toDoubleOrNull()
                            if (hours == null || hours <= 0) return@TextButton
                            dueAt = TimeText.afterHours(hours)
                            hoursInput = ""
                        },
                    ) { Text("按小时设") }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("备注（可选）") },
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(EzDimens.s)) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    PrimaryButton(
                        text = "保存",
                        onClick = {
                            if (title.isBlank()) return@PrimaryButton
                            onSave(
                                HomeworkEntity(
                                    id = initial?.id ?: 0L,
                                    platform = platform.trim().ifBlank { "未填平台" },
                                    course = course.trim().ifBlank { "未填课程" },
                                    title = title.trim(),
                                    dueAt = dueAt,
                                    status = initial?.status ?: "active",
                                    note = note.trim(),
                                    leadMinutes = "",
                                    createdAt = initial?.createdAt ?: System.currentTimeMillis(),
                                ),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = dueAt)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { dueAt = TimeText.mergeDate(dueAt, it) }
                    showDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消") }
            },
        ) {
            DatePicker(state = state)
        }
    }

    if (showTimePicker) {
        val state = rememberTimePickerState(
            initialHour = TimeText.hourOf(dueAt),
            initialMinute = TimeText.minuteOf(dueAt),
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dueAt = TimeText.mergeTime(dueAt, state.hour, state.minute)
                    showTimePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("取消") }
            },
            text = { TimePicker(state = state) },
        )
    }
}

// ---------------- 写日历 ----------------

private fun addToCalendar(context: Context, homework: HomeworkEntity, notify: (String) -> Unit) {
    val intent = Intent(Intent.ACTION_INSERT).apply {
        data = CalendarContract.Events.CONTENT_URI
        putExtra(CalendarContract.Events.TITLE, "交作业：${homework.title}")
        putExtra(CalendarContract.Events.DESCRIPTION, "${homework.platform} · ${homework.course}")
        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, homework.dueAt - 30 * 60 * 1000)
        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, homework.dueAt)
        putExtra(CalendarContract.Events.EVENT_LOCATION, homework.platform)
        putExtra(CalendarContract.Reminders.MINUTES, 30)
        putExtra(CalendarContract.Reminders.EVENT_ID, 0)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        android.util.Log.e("EzHomework", "写日历失败", e)
        notify("写日历失败：${e.message ?: e.javaClass.simpleName}")
    }
}
