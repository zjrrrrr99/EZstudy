package com.tcnzhou.ezstudy.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.tcnzhou.ezstudy.data.prefs.SettingsStore
import com.tcnzhou.ezstudy.ui.common.HintCard
import com.tcnzhou.ezstudy.ui.common.PrimaryButton
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme

@Composable
fun AiSettingsScreen(onSaved: (String) -> Unit) {
    val context = LocalContext.current
    val store = remember(context) { SettingsStore(context) }

    var baseUrl by rememberSaveable { mutableStateOf(store.aiBaseUrl) }
    var apiKey by rememberSaveable { mutableStateOf(store.aiApiKey) }
    var model by rememberSaveable { mutableStateOf(store.aiModel) }
    var revealKey by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(EzDimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(EzDimens.m),
    ) {
        Text(
            text = "只有「全自动导入」需要这些配置。半自动模式走本地 OCR，不填也能用。",
            style = EzTheme.text.analysis,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = baseUrl,
            onValueChange = { baseUrl = it },
            label = { Text("Base URL") },
            placeholder = { Text("https://…/v1") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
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
            onValueChange = { model = it },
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

        HintCard(
            title = "关于 Key 的几件事",
            body = "· Key 只存在这台手机上，不上传任何地方\n" +
                "· 备份包默认不包含 Key，发给朋友不会泄露\n" +
                "· 当前是明文存储，P5 会改成加密存储\n" +
                "· 建议用单独的、有额度上限的 Key，别用主账号的无限额度 Key",
        )

        HintCard(
            title = "连通性测试",
            body = "P3 做导入时会在这里加一个「测试连接」按钮，现在还没有任何联网代码。",
        )
    }
}
