package com.tcnzhou.ezstudy.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme

/**
 * 卡片：全项目统一用它，不要直接用 Card。
 * 圆角、边框、内边距都来自 EzDimens，避免出现一次性的魔法数字。
 *
 * @param onClick 单击（可空）
 * @param onLongClick 长按（可空）；作业卡片用它弹上下文菜单
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentPadding: Dp = EzDimens.l,
    spacing: Dp = EzDimens.s,
    content: @Composable ColumnScope.() -> Unit,
) {
    val base = modifier.fillMaxWidth()
    val interactive = if (onClick != null || onLongClick != null) {
        base.combinedClickable(
            onClick = { onClick?.invoke() },
            onLongClick = { onLongClick?.invoke() },
        )
    } else {
        base
    }
    Card(
        modifier = interactive,
        shape = RoundedCornerShape(EzDimens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing),
            content = content,
        )
    }
}

/** 区块标题，右侧可挂"查看全部"之类的动作。 */
@Composable
fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}

/** 主按钮：高度、圆角统一，别用裸 Button。 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(EzDimens.buttonRadius),
        contentPadding = PaddingValues(horizontal = EzDimens.l),
        modifier = modifier.height(EzDimens.buttonHeight),
    ) {
        Text(text = text, style = MaterialTheme.typography.titleMedium)
    }
}

enum class ChipTone { Neutral, Success, Warning, Danger }

/** 小标签：题型、正确率、剩余时间等状态标记。 */
@Composable
fun SemanticChip(
    text: String,
    tone: ChipTone = ChipTone.Neutral,
    modifier: Modifier = Modifier,
) {
    val background: Color
    val foreground: Color
    when (tone) {
        ChipTone.Success -> {
            background = EzTheme.color.successContainer
            foreground = EzTheme.color.onSuccessContainer
        }

        ChipTone.Warning -> {
            background = EzTheme.color.warningContainer
            foreground = EzTheme.color.onWarningContainer
        }

        ChipTone.Danger -> {
            background = EzTheme.color.dangerContainer
            foreground = EzTheme.color.onDangerContainer
        }

        ChipTone.Neutral -> {
            background = MaterialTheme.colorScheme.surfaceVariant
            foreground = MaterialTheme.colorScheme.onSurfaceVariant
        }
    }
    Surface(
        color = background,
        contentColor = foreground,
        shape = RoundedCornerShape(EzDimens.smallRadius),
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = EzTheme.text.hint,
            modifier = Modifier.padding(horizontal = EzDimens.s, vertical = EzDimens.xs),
        )
    }
}

/** 空状态：列表没数据时的统一表现。 */
@Composable
fun EmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = EzDimens.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(EzDimens.m),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = body,
            style = EzTheme.text.analysis,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            PrimaryButton(text = actionLabel, onClick = onAction)
        }
    }
}
