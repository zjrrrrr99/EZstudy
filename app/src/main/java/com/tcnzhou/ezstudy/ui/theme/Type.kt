package com.tcnzhou.ezstudy.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * 刷题专用的字号阶梯。为什么不用 Material 现成的 role：
 * - 题干必须能连续看半小时不累，20sp / 行高 32sp 是刷题场景的底线；
 * - 选项要和题干有明确层级差；
 * - 解析是参考信息，比选项再小一档。
 *
 * 规则见 docs/06-视觉规范.md。
 */
@Immutable
data class EzTypography(
    /** 题干 20sp / 行高 32sp */
    val question: TextStyle,
    /** 选项 17sp / 行高 26sp */
    val option: TextStyle,
    /** 解析、笔记 15sp / 行高 24sp */
    val analysis: TextStyle,
    /** 辅助说明、时间戳 13sp / 行高 20sp */
    val hint: TextStyle,
)

internal val EzTypographyDefaults = EzTypography(
    question = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 20.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.2.sp,
    ),
    option = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.1.sp,
    ),
    analysis = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 24.sp,
    ),
    hint = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 20.sp,
    ),
)

val LocalEzTypography = staticCompositionLocalOf { EzTypographyDefaults }

/** 全局取用：`EzTheme.text.question`、`EzTheme.color.success`。 */
object EzTheme {
    val text: EzTypography
        @androidx.compose.runtime.Composable
        @ReadOnlyComposable
        get() = LocalEzTypography.current

    val color: EzSemanticColors
        @androidx.compose.runtime.Composable
        @ReadOnlyComposable
        get() = LocalEzSemantic.current
}
