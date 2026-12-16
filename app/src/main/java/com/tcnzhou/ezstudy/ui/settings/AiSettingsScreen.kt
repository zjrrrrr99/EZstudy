package com.tcnzhou.ezstudy.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import com.tcnzhou.ezstudy.data.prefs.SettingsStore
import com.tcnzhou.ezstudy.data.remote.AiApiProbe
import com.tcnzhou.ezstudy.ui.common.AppCard
import com.tcnzhou.ezstudy.ui.common.HintCard
import com.tcnzhou.ezstudy.ui.common.PrimaryButton
import com.tcnzhou.ezstudy.ui.common.SectionTitle
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme
import kotlinx.coroutines.launch

@Composable
fun AiSettingsScreen(onSaved: (String) -> Unit) {
    val context = LocalContext.current
    val store = remember(context) { SettingsStore(context) }
    val scope = rememberCoroutineScope()

    var baseUrl by rememberSaveable { mutableStateOf(store.aiBaseUrl) }
    var apiKey by rememberSaveable { mutableStateOf(store.aiApiKey) }
    var model by rememberSaveable { mutableStateOf(store.aiModel) }
    var revealKey by rememberSaveable { mutableStateOf(false) }

    var testing by remember { mutableStateOf(false) }
    var probeResult by remember { mutableStateOf<AiApiProbe.ProbeResult?>(null) }
    var loadingModels by remember { mutableStateOf(false) }
    var models by remember { mutableStateOf<List<String>>(emptyList()) }
    var showModels by rememberSaveable { mutableStateOf(false) }
    var modelQuery by rememberSaveable { mutableStateOf("") }
    var modelsError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(EzDimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(EzDimens.m),
    ) {
        Text(
            text = "只有「全自动导入」（AI 识别图片）需要这些配置。本地 OCR 和文本导入不填也能用。",
            style = EzTheme.text.analysis,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = baseUrl,
            onValueChange = { baseUrl = it; probeResult = null; modelsError = null },
            label = { Text("Base URL") },
            placeholder = { Text("https://…/v1") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it; probeResult = null; modelsError = null },
            label = { Text("API Key") },
            singleLine = true,
            visualTransformation = if (revealKey) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            trailingIcon = {
                TextButton(onClick = { revealKey = !revealKey }) {
                    Text(if (revealKey) "隐藏" else "显示")
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = model,
            onValueChange = { model = it; probeResult = null; modelsError = null },
            label = { Text("模型名") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(EzDimens.s)) {
            PrimaryButton(
                text = "保存",
                onClick = {
                    store.saveAiConfig(
                        baseUrl = baseUrl.trim(),
                        apiKey = apiKey.trim(),
                        model = model.trim(),
                    )
                    onSaved("AI 配置已保存")
                },
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = {
                    baseUrl = SettingsStore.DEFAULT_BASE_URL
                    model = SettingsStore.DEFAULT_MODEL
                    apiKey = ""
                    store.saveAiConfig(
                        baseUrl = SettingsStore.DEFAULT_BASE_URL,
                        apiKey = "",
                        model = SettingsStore.DEFAULT_MODEL,
                    )
                    onSaved("已恢复默认值，Key 已清空")
                },
            ) {
                Text("恢复默认")
            }
        }

        AppCard {
            SectionTitle("连接测试")
            Text(
                text = "用上面当前填写的值测试（不用先保存）。\n" +
                    "第 1 步 GET /models 不消耗 token；第 2 步用当前模型发一条很短的对话（max_tokens=16）。",
                style = EzTheme.text.hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(EzDimens.s)) {
                TextButton(
                    enabled = !testing && !loadingModels,
                    onClick = {
                        scope.launch {
                            testing = true
                            probeResult = null
                            probeResult = AiApiProbe.probe(baseUrl, apiKey, model)
                            testing = false
                        }
                    },
                ) { Text(if (testing) "测试中…" else "测试联通") }
                TextButton(
                    enabled = !testing && !loadingModels,
                    onClick = {
                        scope.launch {
                            loadingModels = true
                            modelsError = null
                            when (val result = AiApiProbe.fetchModels(baseUrl, apiKey)) {
                                is AiApiProbe.ModelsResult.Success -> {
                                    models = result.models
                                    modelQuery = ""
                                    showModels = true
                                }

                                is AiApiProbe.ModelsResult.Failure -> modelsError = result.message
                            }
                            loadingModels = false
                        }
                    },
                ) { Text(if (loadingModels) "拉取中…" else "拉取模型列表") }
            }
            probeResult?.let { result ->
                Column(verticalArrangement = Arrangement.spacedBy(EzDimens.xs)) {
                    result.steps.forEach { step ->
                        Text(
                            text = "${if (step.ok) "✓" else "✗"} ${step.name}\n    ${step.detail}（${step.elapsedMs} ms）",
                            style = EzTheme.text.hint,
                            color = if (step.ok) EzTheme.color.success else EzTheme.color.danger,
                        )
                    }
                    Text(
                        text = "结论：${result.summary}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (result.ok) EzTheme.color.success else EzTheme.color.danger,
                    )
                }
            }
            modelsError?.let { error ->
                Text(
                    text = "拉取模型列表失败：$error",
                    style = EzTheme.text.hint,
                    color = EzTheme.color.danger,
                )
            }
        }

        HintCard(
            title = "关于 Key 的几件事",
            body = "· Key 只存在这台手机上，不上传任何地方\n" +
                "· 备份包默认不包含 Key，发给朋友不会泄露\n" +
                "· Key 以明文存在本机的 SharedPreferences 里\n" +
                "· 建议用单独的、有额度上限的 Key，别用主账号的无限额度 Key",
        )
    }

    if (showModels) {
        AlertDialog(
            onDismissRequest = { showModels = false },
            title = { Text("选择模型（共 ${models.size} 个）") },
            text = {
                Column(modifier = Modifier.heightIn(max = EzDimens.dialogListMaxHeight)) {
                    OutlinedTextField(
                        value = modelQuery,
                        onValueChange = { modelQuery = it },
                        label = { Text("搜索模型") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(EzDimens.s))
                    val filtered = models.filter {
                        modelQuery.isBlank() || it.contains(modelQuery.trim(), ignoreCase = true)
                    }
                    if (filtered.isEmpty()) {
                        Text(
                            text = "没有匹配的模型",
                            style = EzTheme.text.hint,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxWidth()) {
                            items(filtered) { id ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            model = id
                                            probeResult = null
                                            modelsError = null
                                            showModels = false
                                            onSaved("已选择模型：$id（记得点保存）")
                                        }
                                        .padding(vertical = EzDimens.s),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = id,
                                        style = EzTheme.text.analysis,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (id == model.trim()) {
                                        Text(
                                            text = "当前",
                                            style = EzTheme.text.hint,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showModels = false }) { Text("关闭") }
            },
        )
    }
}
