package com.tcnzhou.ezstudy.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * 语义色：正确 / 存疑 / 逾期 / 错误。
 *
 * 这些颜色**写死**，不跟随系统壁纸取色（D-19）。
 * 原因：如果"正确=绿"会跟着壁纸变成紫色，用户就失去了对错判断的视觉锚点。
 */
@Immutable
data class EzSemanticColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val danger: Color,
    val onDanger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
)

internal val LightSemanticColors = EzSemanticColors(
    success = Green600,
    onSuccess = Color.White,
    successContainer = Green50,
    onSuccessContainer = Green950,
    warning = Amber600,
    warningContainer = Amber50,
    onWarningContainer = Amber950,
    danger = Maroon600,
    onDanger = Color.White,
    dangerContainer = Maroon50,
    onDangerContainer = Maroon950,
)

internal val DarkSemanticColors = EzSemanticColors(
    success = Green200,
    onSuccess = Green950,
    successContainer = Green950,
    onSuccessContainer = Green50,
    warning = Amber200,
    warningContainer = Amber950,
    onWarningContainer = Amber50,
    danger = Maroon200,
    onDanger = Maroon950,
    dangerContainer = Maroon950,
    onDangerContainer = Maroon50,
)

val LocalEzSemantic = staticCompositionLocalOf { LightSemanticColors }
