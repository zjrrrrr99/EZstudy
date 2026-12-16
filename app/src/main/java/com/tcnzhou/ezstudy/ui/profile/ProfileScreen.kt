package com.tcnzhou.ezstudy.ui.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import com.tcnzhou.ezstudy.data.prefs.SettingsStore
import com.tcnzhou.ezstudy.ui.common.AppCard
import com.tcnzhou.ezstudy.ui.common.AvatarImage
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme
import com.tcnzhou.ezstudy.util.AvatarStore

/**
 * 我的：头像 + 昵称、常用功能宫格、其他功能（设置）。
 * 设置项（AI、备份、题库包、测试工具、关于、显示模式）都在「设置」页里。
 */
@Composable
fun ProfileScreen(
    onOpenWrongBook: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenImport: () -> Unit,
    onOpenDrafts: () -> Unit,
    onOpenAllQuestions: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val settings = remember { SettingsStore(context) }
    val avatar = remember { AvatarStore.load(context) }
    val nickname = settings.nickname

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(EzDimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(EzDimens.m),
    ) {
        AppCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(EzDimens.m),
            ) {
                AvatarImage(bitmap = avatar, size = EzDimens.avatar)
                Text(
                    text = nickname,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Text(
            text = "常用功能",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        AppCard(contentPadding = EzDimens.m) {
            Row(horizontalArrangement = Arrangement.spacedBy(EzDimens.xs)) {
                FeatureCell(Icons.Filled.Close, "错题本", onOpenWrongBook, Modifier.weight(1f))
                FeatureCell(Icons.Filled.Star, "收藏夹", onOpenFavorites, Modifier.weight(1f))
                FeatureCell(Icons.Filled.DateRange, "做题历史", onOpenHistory, Modifier.weight(1f))
                FeatureCell(Icons.Filled.CheckCircle, "刷题统计", onOpenStats, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(EzDimens.xs)) {
                FeatureCell(Icons.Filled.Add, "批量导入", onOpenImport, Modifier.weight(1f))
                FeatureCell(Icons.Filled.Edit, "草稿箱", onOpenDrafts, Modifier.weight(1f))
                FeatureCell(Icons.AutoMirrored.Filled.List, "全部题目", onOpenAllQuestions, Modifier.weight(1f))
                FeatureCell(Icons.Filled.Share, "备份与恢复", onOpenBackup, Modifier.weight(1f))
            }
        }

        Text(
            text = "其他功能",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        AppCard(contentPadding = EzDimens.m) {
            Row(horizontalArrangement = Arrangement.spacedBy(EzDimens.xs)) {
                FeatureCell(Icons.Filled.Settings, "设置", onOpenSettings, Modifier.weight(1f))
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun FeatureCell(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(EzDimens.smallRadius))
            .clickable(onClick = onClick)
            .padding(vertical = EzDimens.s),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(EzDimens.xs),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(EzDimens.icon),
        )
        Text(
            text = label,
            style = EzTheme.text.hint,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
