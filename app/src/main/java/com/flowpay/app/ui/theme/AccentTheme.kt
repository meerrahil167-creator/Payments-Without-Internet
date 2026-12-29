// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Flowpay

package com.flowpay.app.ui.theme

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

data class FlowpayAccentTheme(
    val id: String,
    val primary: Color,
    val primaryDark: Color,
    val headerGradientStart: Color,
    val headerGradientEnd: Color,
    val accent: Color,
    val accentLight: Color
)

val BlueAccentTheme = FlowpayAccentTheme(
    id = "blue",
    primary = Color(0xFF5B8DEF),
    primaryDark = Color(0xFF1976D2),
    headerGradientStart = Color(0xFF7BA8F5),
    headerGradientEnd = Color(0xFF6A96EE),
    accent = Color(0xFF4A90E2),
    accentLight = Color(0xFF4A9EFF)
)

val EmeraldAccentTheme = FlowpayAccentTheme(
    id = "emerald",
    primary = Color(0xFF34C77B),
    primaryDark = Color(0xFF1B8E54),
    headerGradientStart = Color(0xFF43D18A),
    headerGradientEnd = Color(0xFF2BAE6E),
    accent = Color(0xFF2ECC71),
    accentLight = Color(0xFF5AE095)
)

val VioletAccentTheme = FlowpayAccentTheme(
    id = "violet",
    primary = Color(0xFF9B7CF6),
    primaryDark = Color(0xFF6D4AD6),
    headerGradientStart = Color(0xFFAC91F8),
    headerGradientEnd = Color(0xFF8362EC),
    accent = Color(0xFF8C6BF2),
    accentLight = Color(0xFFB59FFA)
)

val AmberAccentTheme = FlowpayAccentTheme(
    id = "amber",
    primary = Color(0xFFF2A93B),
    primaryDark = Color(0xFFC47E1A),
    headerGradientStart = Color(0xFFF5B85B),
    headerGradientEnd = Color(0xFFE0952A),
    accent = Color(0xFFEC9F2D),
    accentLight = Color(0xFFF7C677)
)

val accentThemeOptions: List<FlowpayAccentTheme> = listOf(
    BlueAccentTheme,
    EmeraldAccentTheme,
    VioletAccentTheme,
    AmberAccentTheme
)

fun accentThemeFor(id: String?): FlowpayAccentTheme =
    accentThemeOptions.find { it.id == id } ?: BlueAccentTheme

val LocalFlowpayAccentTheme = compositionLocalOf { BlueAccentTheme }
