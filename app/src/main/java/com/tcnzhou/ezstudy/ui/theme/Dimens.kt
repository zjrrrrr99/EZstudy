package com.tcnzhou.ezstudy.ui.theme

import androidx.compose.ui.unit.dp

/**
 * 间距、圆角、控件高度刻度。
 *
 * 规则：页面代码里**只准用这里的值**，不准出现 `padding(13.dp)` 这种魔法数字。
 * 需要新刻度时先改这里，再改文档。
 */
object EzDimens {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp

    /** 页面左右留白 */
    val screenPadding = l

    /** 卡片圆角 */
    val cardRadius = 16.dp

    /** 按钮圆角与高度 */
    val buttonRadius = 12.dp
    val buttonHeight = 48.dp

    /** 小圆角（输入框、标签、缩略图） */
    val smallRadius = 8.dp

    /** 列表项最小高度 */
    val rowMinHeight = 56.dp

    /** 功能按钮图标尺寸 */
    val icon = 24.dp

    /** 头像尺寸：列表头 / 资料编辑页 */
    val avatar = 64.dp
    val avatarLarge = 96.dp

    /** 弹窗里长列表的最大高度 */
    val dialogListMaxHeight = 360.dp
}
