package com.tcnzhou.ezstudy.ui.bank

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.tcnzhou.ezstudy.data.local.TodayStatsRow
import com.tcnzhou.ezstudy.ui.common.AppCard
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme
import com.tcnzhou.ezstudy.util.TimeText

/** 今日统计卡：标题 + 更新时间 + 刷新；下方四等分。 */
@Composable
fun TodayStatsCard(
    stats: TodayStatsRow,
    updatedAt: Long,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accuracy = if (stats.total > 0) stats.correct * 100 / stats.total else 0

    AppCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "今日统计",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = " 更新于 ${TimeText.clockLabel(updatedAt)}",
                style = EzTheme.text.hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = EzDimens.xs),
            )
            IconButton(onClick = onRefresh) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "刷新",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Row(modifier = Modifier.fillMaxWidth()) {
            StatCell(TimeText.durationShort(stats.durationMs), "答题时长", Modifier.weight(1f))
            StatCell("${stats.total} 题", "做题数量", Modifier.weight(1f))
            StatCell("$accuracy%", "今日正确率", Modifier.weight(1f))
            StatCell("${stats.wrong} 题", "今日错题数", Modifier.weight(1f))
        }
    }
}

@Composable
private fun StatCell(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(EzDimens.xs),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = label,
            style = EzTheme.text.hint,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
