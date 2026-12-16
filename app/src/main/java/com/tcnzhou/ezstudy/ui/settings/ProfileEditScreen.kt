package com.tcnzhou.ezstudy.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.tcnzhou.ezstudy.data.prefs.SettingsStore
import com.tcnzhou.ezstudy.ui.common.AppCard
import com.tcnzhou.ezstudy.ui.common.AvatarImage
import com.tcnzhou.ezstudy.ui.common.PrimaryButton
import com.tcnzhou.ezstudy.ui.common.SectionTitle
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme
import com.tcnzhou.ezstudy.util.AvatarStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 个人资料：换头像（相册）/ 恢复默认头像 / 改昵称。 */
@Composable
fun ProfileEditScreen(
    onDone: () -> Unit,
    notify: (String) -> Unit,
) {
    val context = LocalContext.current
    val settings = remember { SettingsStore(context) }
    val scope = rememberCoroutineScope()

    var nickname by rememberSaveable { mutableStateOf(settings.nickname) }
    var avatar by remember { mutableStateOf(AvatarStore.load(context)) }
    var saving by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            saving = true
            val ok = withContext(Dispatchers.IO) { AvatarStore.saveFromUri(context, uri) }
            saving = false
            if (ok) {
                avatar = AvatarStore.load(context)
                notify("头像已更换")
            } else {
                notify("图片处理失败，换一张试试")
            }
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = EzDimens.s),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(EzDimens.m),
            ) {
                AvatarImage(bitmap = avatar, size = EzDimens.avatarLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(EzDimens.s)) {
                    TextButton(
                        enabled = !saving,
                        onClick = {
                            picker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                    ) {
                        Text(if (saving) "处理中…" else "从相册选择")
                    }
                    if (avatar != null) {
                        TextButton(
                            onClick = {
                                AvatarStore.clear(context)
                                avatar = null
                                notify("已恢复默认头像")
                            },
                        ) {
                            Text("恢复默认头像")
                        }
                    }
                }
            }
        }

        AppCard {
            SectionTitle("昵称")
            OutlinedTextField(
                value = nickname,
                onValueChange = { nickname = it },
                label = { Text("昵称") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = "留空会显示默认昵称「${SettingsStore.DEFAULT_NICKNAME}」",
                style = EzTheme.text.hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        PrimaryButton(
            text = "保存",
            onClick = {
                settings.nickname = nickname
                notify("已保存")
                onDone()
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
