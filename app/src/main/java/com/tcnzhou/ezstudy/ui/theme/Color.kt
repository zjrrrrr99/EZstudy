package com.tcnzhou.ezstudy.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * 色板。规则见 docs/06-视觉规范.md。
 *
 * - 品牌色：靛青（长时间看不刺眼，考试复习场景友好）
 * - 中性色：偏冷灰，配靛青不脏
 * - 语义色：**固定值，不随系统壁纸变**（D-19）
 */

// 品牌色 · 靛青
val Indigo900 = Color(0xFF1B3559)
val Indigo800 = Color(0xFF23456E)
val Indigo700 = Color(0xFF2B4C7E)
val Indigo200 = Color(0xFFA9C3EC)
val Indigo100 = Color(0xFFD8E2F5)
val Indigo50 = Color(0xFFEEF3FC)

// 中性色 · 浅色
val Ink900 = Color(0xFF1A1C1E)
val Ink700 = Color(0xFF45484D)
val Ink500 = Color(0xFF6B7078)
val LineLight = Color(0xFFC6CBD4)
val LineSoftLight = Color(0xFFE3E6EB)
val Paper = Color(0xFFFFFFFF)
val PaperDim = Color(0xFFF7F8FA)
val SurfaceTintLight = Color(0xFFEEF1F6)

// 中性色 · 深色
val Night900 = Color(0xFF121417)
val Night800 = Color(0xFF1A1D21)
val Night700 = Color(0xFF24282D)
val Night600 = Color(0xFF2F343A)
val Ink100 = Color(0xFFE6E8EB)
val Ink300 = Color(0xFFB9BEC6)
val LineDark = Color(0xFF4A5058)
val LineSoftDark = Color(0xFF30353B)

// 语义色 · 正确
val Green600 = Color(0xFF2E7D46)
val Green200 = Color(0xFF7FD69B)
val Green50 = Color(0xFFE7F5EC)
val Green950 = Color(0xFF14301F)

// 语义色 · 错误
val Red600 = Color(0xFFB3261E)
val Red200 = Color(0xFFF2B8B5)
val Red50 = Color(0xFFF9DEDC)
val Red950 = Color(0xFF3B1513)

// 语义色 · 存疑 / 预警
val Amber600 = Color(0xFF9A6100)
val Amber200 = Color(0xFFF0C070)
val Amber50 = Color(0xFFFDF0D9)
val Amber950 = Color(0xFF392707)

// 语义色 · 逾期
val Maroon600 = Color(0xFF8E1B1B)
val Maroon200 = Color(0xFFF0A0A0)
val Maroon50 = Color(0xFFFBE3E3)
val Maroon950 = Color(0xFF3A1010)

// 次级色（Material secondary / tertiary）也收进调色板，避免 Theme.kt 里出现裸 Color(0x...)
val Slate600 = Color(0xFF5B6B84)
val Slate200 = Color(0xFFB4C0D6)
val Slate900 = Color(0xFF26313F)
val Plum600 = Color(0xFF6B5B84)
val Plum200 = Color(0xFFCBB8E8)
val Plum900 = Color(0xFF33273F)
