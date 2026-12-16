package com.tcnzhou.ezstudy.ui.bank

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.tcnzhou.ezstudy.data.EzRepository
import com.tcnzhou.ezstudy.data.QuestionDraft
import com.tcnzhou.ezstudy.data.model.QuestionType
import com.tcnzhou.ezstudy.ui.common.AppCard
import com.tcnzhou.ezstudy.ui.common.ConfirmDialog
import com.tcnzhou.ezstudy.ui.common.PrimaryButton
import com.tcnzhou.ezstudy.ui.common.SectionTitle
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme
import kotlinx.coroutines.launch

private val stringListSaver = listSaver<List<String>, String>(
    save = { it },
    restore = { it },
)

private val stringSetSaver = listSaver<Set<String>, String>(
    save = { it.toList() },
    restore = { it.toSet() },
)

/**
 * 录题 / 改题。六种题型共用这一个页面，按题型显示不同输入区。
 * 校验规则：题干必填；有选项的题至少两个选项且要勾正确答案；判断题必须选对/错。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuestionEditScreen(
    repo: EzRepository,
    chapterId: Long,
    subjectId: Long,
    questionId: Long?,
    onSaved: () -> Unit,
    notify: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()

    var type by rememberSaveable { mutableStateOf(QuestionType.Single) }
    var stem by rememberSaveable { mutableStateOf("") }
    var options by rememberSaveable(stateSaver = stringListSaver) {
        mutableStateOf(listOf("", "", "", ""))
    }
    var correctLabels by rememberSaveable(stateSaver = stringSetSaver) {
        mutableStateOf(emptySet<String>())
    }
    var answer by rememberSaveable { mutableStateOf("") }
    var analysis by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var tagsText by rememberSaveable { mutableStateOf("") }
    var showDelete by rememberSaveable { mutableStateOf(false) }
    var isDraft by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(questionId) {
        if (questionId != null) {
            val bundle = repo.loadQuestion(questionId) ?: return@LaunchedEffect
            isDraft = bundle.question.status == "draft"
            type = QuestionType.fromName(bundle.question.type)
            stem = bundle.question.stem
            analysis = bundle.question.analysis
            answer = bundle.question.answer
            note = bundle.note
            tagsText = bundle.tags.joinToString("，")
            val sorted = bundle.options.sortedBy { it.sortIndex }
            val contents = sorted.map { it.content }
            options = if (contents.isEmpty()) {
                listOf("", "", "", "")
            } else {
                contents + List((4 - contents.size).coerceAtLeast(0)) { "" }
            }
            correctLabels = sorted.filter { it.isCorrect }.map { it.label }.toSet()
        }
    }

    fun labelAt(index: Int): String = ('A' + index).toString()

    fun changeType(next: QuestionType) {
        if (next == type) return
        if (next == QuestionType.Judge || type == QuestionType.Judge) answer = ""
        if (!next.hasOptions) correctLabels = emptySet()
        type = next
    }

    fun toggleCorrect(label: String, checked: Boolean) {
        correctLabels = if (type == QuestionType.Single) {
            if (checked) setOf(label) else emptySet()
        } else {
            if (checked) correctLabels + label else correctLabels - label
        }
    }

    fun validate(): String? {
        if (stem.isBlank()) return "题干不能为空"
        if (type.hasOptions) {
            if (options.count { it.isNotBlank() } < 2) return "至少填两个选项"
            if (correctLabels.isEmpty()) return "请勾选正确答案"
            if (type == QuestionType.Single && correctLabels.size > 1) return "单选题只能有一个正确答案"
        }
        if (type == QuestionType.Judge && answer.isBlank()) return "判断题请选择「对」或「错」"
        return null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(EzDimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(EzDimens.m),
    ) {
        AppCard {
            SectionTitle("题型")
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(EzDimens.s),
            ) {
                QuestionType.entries.forEach { candidate ->
                    FilterChip(
                        selected = type == candidate,
                        onClick = { changeType(candidate) },
                        label = { Text(candidate.label) },
                    )
                }
            }
        }

        AppCard {
            SectionTitle("题干")
            OutlinedTextField(
                value = stem,
                onValueChange = { stem = it },
                label = { Text("题干内容") },
                minLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (type.hasOptions) {
            AppCard {
                SectionTitle("选项")
                options.forEachIndexed { index, content ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = labelAt(index) in correctLabels,
                            onCheckedChange = { checked -> toggleCorrect(labelAt(index), checked) },
                        )
                        OutlinedTextField(
                            value = content,
                            onValueChange = { newValue ->
                                options = options.toMutableList().also { it[index] = newValue }
                            },
                            label = { Text("选项 ${labelAt(index)}") },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(EzDimens.s)) {
                    TextButton(
                        onClick = { if (options.size < 8) options = options + "" },
                    ) { Text("添加选项") }
                    if (options.size > 2) {
                        TextButton(
                            onClick = {
                                val removedLabel = labelAt(options.lastIndex)
                                options = options.dropLast(1)
                                correctLabels = correctLabels - removedLabel
                            },
                        ) { Text("删除末项") }
                    }
                }
                Text(
                    text = "单选只勾一个，多选勾多个。答案会自动取勾选的字母。",
                    style = EzTheme.text.hint,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (type == QuestionType.Judge) {
            AppCard {
                SectionTitle("答案")
                Row(horizontalArrangement = Arrangement.spacedBy(EzDimens.s)) {
                    FilterChip(
                        selected = answer == "对",
                        onClick = { answer = "对" },
                        label = { Text("对") },
                    )
                    FilterChip(
                        selected = answer == "错",
                        onClick = { answer = "错" },
                        label = { Text("错") },
                    )
                }
            }
        }

        if (type == QuestionType.Blank) {
            AppCard {
                SectionTitle("答案")
                OutlinedTextField(
                    value = answer,
                    onValueChange = { answer = it },
                    label = { Text("标准答案") },
                    supportingText = { Text("多个可接受答案用 | 分隔，例如：生产力|社会生产力") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (type == QuestionType.Short || type == QuestionType.Calc) {
            AppCard {
                SectionTitle("参考答案")
                OutlinedTextField(
                    value = answer,
                    onValueChange = { answer = it },
                    label = { Text("参考答案（主观题不自动判分）") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        AppCard {
            SectionTitle("解析")
            OutlinedTextField(
                value = analysis,
                onValueChange = { analysis = it },
                label = { Text("为什么是这个答案") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        AppCard {
            SectionTitle("我的笔记")
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("易错点、记忆口诀…") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        AppCard {
            SectionTitle("标签")
            OutlinedTextField(
                value = tagsText,
                onValueChange = { tagsText = it },
                label = { Text("用逗号分隔") },
                supportingText = { Text("例如：易错，重点，必考") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        PrimaryButton(
            text = "保存",
            onClick = {
                val problem = validate()
                if (problem != null) {
                    notify(problem)
                } else {
                    val finalAnswer = when (type) {
                        QuestionType.Single, QuestionType.Multiple -> correctLabels.sorted().joinToString("")
                        else -> answer.trim()
                    }
                    val draft = QuestionDraft(
                        id = questionId,
                        subjectId = subjectId,
                        chapterId = chapterId,
                        type = type,
                        stem = stem,
                        optionContents = options,
                        correctLabels = correctLabels,
                        answer = finalAnswer,
                        analysis = analysis,
                        note = note,
                        tags = tagsText.split(",", "，").map { it.trim() }.filter { it.isNotBlank() },
                    )
                    scope.launch {
                        repo.saveQuestion(draft)
                        notify(if (isDraft) "已保存到草稿箱" else "已保存")
                        onSaved()
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )

        if (isDraft && questionId != null) {
            TextButton(
                onClick = {
                    val problem = validate()
                    if (problem != null) {
                        notify(problem)
                    } else {
                        val finalAnswer = when (type) {
                            QuestionType.Single, QuestionType.Multiple -> correctLabels.sorted().joinToString("")
                            else -> answer.trim()
                        }
                        val draft = QuestionDraft(
                            id = questionId,
                            subjectId = subjectId,
                            chapterId = chapterId,
                            type = type,
                            stem = stem,
                            optionContents = options,
                            correctLabels = correctLabels,
                            answer = finalAnswer,
                            analysis = analysis,
                            note = note,
                            tags = tagsText.split(",", "，").map { it.trim() }.filter { it.isNotBlank() },
                        )
                        scope.launch {
                            repo.saveQuestion(draft)
                            repo.promoteDraft(questionId)
                            notify("已导入题库，并分配章节序号")
                            onSaved()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("导入题库（补齐后转正）", color = EzTheme.color.success)
            }
        }

        if (questionId != null) {
            TextButton(
                onClick = { showDelete = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (isDraft) "删除这道草稿" else "删除这道题",
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }

    if (showDelete && questionId != null) {
        ConfirmDialog(
            title = "删除这道题？",
            message = "题目、选项、笔记和标签关联都会删掉，无法恢复。",
            onDismiss = { showDelete = false },
            onConfirm = {
                showDelete = false
                scope.launch {
                    repo.deleteQuestion(questionId)
                    notify("已删除")
                    onSaved()
                }
            },
        )
    }
}
