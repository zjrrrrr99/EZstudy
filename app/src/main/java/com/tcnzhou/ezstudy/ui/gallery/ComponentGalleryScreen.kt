package com.tcnzhou.ezstudy.ui.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.tcnzhou.ezstudy.ui.common.AppCard
import com.tcnzhou.ezstudy.ui.common.ChipTone
import com.tcnzhou.ezstudy.ui.common.EmptyState
import com.tcnzhou.ezstudy.ui.common.HintCard
import com.tcnzhou.ezstudy.ui.common.PrimaryButton
import com.tcnzhou.ezstudy.ui.common.SectionTitle
import com.tcnzhou.ezstudy.ui.common.SemanticChip
import com.tcnzhou.ezstudy.ui.common.StageNotice
import com.tcnzhou.ezstudy.ui.theme.EzDimens
import com.tcnzhou.ezstudy.ui.theme.EzTheme

/**
 * 组件样例页（隐藏入口：我的 → 关于 EZstudy 连点 5 次）。
 *
 * 作用：改主题时一眼看出"哪些颜色/字号/组件长什么样"，
 * 避免每次改配色都要进各个业务页面试。
 */
@Composable
fun ComponentGalleryScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(EzDimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(EzDimens.xl),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(EzDimens.m)) {
            SectionTitle("主题色")
            AppCard {
                Swatch("primary 主色", MaterialTheme.colorScheme.primary)
                Swatch("primaryContainer 容器色", MaterialTheme.colorScheme.primaryContainer)
                Swatch("background 页面底色", MaterialTheme.colorScheme.background)
                Swatch("surface 卡片底色", MaterialTheme.colorScheme.surface)
                Swatch("outlineVariant 描边", MaterialTheme.colorScheme.outlineVariant)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(EzDimens.m)) {
            SectionTitle("语义色（固定，不随壁纸变）")
            AppCard {
                Swatch("success 正确", EzTheme.color.success)
                Swatch("warning 存疑", EzTheme.color.warning)
                Swatch("danger 逾期", EzTheme.color.danger)
                Swatch("error 错误", MaterialTheme.colorScheme.error)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(EzDimens.m)) {
            SectionTitle("字号阶梯")
            AppCard {
                Text(
                    text = "题干 20sp：马克思主义的基石是什么？",
                    style = EzTheme.text.question,
                )
                Text(
                    text = "选项 17sp：A. 世界是联系和发展的原理",
                    style = EzTheme.text.option,
                )
                Text(
                    text = "解析 15sp：这道题考的是唯物史观的基本原理，注意区分选项里的干扰项。",
                    style = EzTheme.text.analysis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "辅助 13sp：3 分钟前 · 已刷 12 题",
                    style = EzTheme.text.hint,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(EzDimens.m)) {
            SectionTitle("标签")
            AppCard {
                Row(horizontalArrangement = Arrangement.spacedBy(EzDimens.s)) {
                    SemanticChip("单选题")
                    SemanticChip("正确 绿", ChipTone.Success)
                    SemanticChip("存疑 黄", ChipTone.Warning)
                    SemanticChip("逾期 红", ChipTone.Danger)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(EzDimens.m)) {
            SectionTitle("按钮")
            AppCard {
                PrimaryButton(text = "主按钮（48dp 高）", onClick = {})
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(EzDimens.m)) {
            SectionTitle("卡片")
            AppCard {
                Text("AppCard", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "16dp 圆角、1dp 描边、零阴影、内边距 16dp。全项目所有卡片都用它。",
                    style = EzTheme.text.analysis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            HintCard(
                title = "HintCard（高亮）",
                body = "标题 + 说明 + 可选按钮，内部基于 AppCard，页面里继续用它。",
                actionLabel = "示例按钮",
                onAction = {},
                highlighted = true,
            )
            StageNotice(
                stage = "P0.5",
                title = "StageNotice 阶段提示",
                items = listOf("徽章 + 标题一行", "下面是对齐的要点列表", "P1–P6 的占位页都用它"),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(EzDimens.m)) {
            SectionTitle("空状态")
            AppCard {
                EmptyState(
                    title = "还没有题库",
                    body = "建一个学科，把题目录进去或批量导入。",
                    actionLabel = "去建学科",
                    onAction = {},
                )
            }
        }
    }
}

@Composable
private fun Swatch(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(EzDimens.smallRadius))
                .background(color)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(EzDimens.smallRadius),
                ),
        )
        Spacer(Modifier.width(EzDimens.m))
        Text(
            text = label,
            style = EzTheme.text.analysis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = String.format("#%06X", 0xFFFFFF and color.toArgb()),
            style = EzTheme.text.hint,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
