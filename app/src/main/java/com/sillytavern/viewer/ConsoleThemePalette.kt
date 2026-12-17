package com.sillytavern.viewer

import android.graphics.drawable.GradientDrawable

/**
 * 方案三「哑光极简控制台」配色与圆角细边框绘制工具（完全去黄字与渐变，兼顾深/浅高对比度）。
 */
data class ConsoleThemePalette(
    val isDark: Boolean,
    val surfaceBase: Int,
    val surfaceTile: Int,
    val surfaceTileActive: Int,
    val surfacePill: Int,
    val surfacePillActive: Int,
    val surfaceInput: Int,
    val borderSubtle: Int,
    val borderActive: Int,
    val divider: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val accent: Int,
    val statusOn: Int,
    val statusOff: Int,
    val btnPrimaryBg: Int,
    val btnPrimaryText: Int,
    val btnSecondaryBg: Int,
    val btnSecondaryText: Int,
    val danger: Int
) {
    fun roundedCard(
        fillColor: Int = surfaceTile,
        strokeColor: Int = borderSubtle,
        strokePx: Int = 1,
        radiusPx: Float
    ): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(fillColor)
            if (strokePx > 0) {
                setStroke(strokePx, strokeColor)
            }
            cornerRadius = radiusPx
        }
    }

    fun topSheetBackground(topRadiusPx: Float, strokePx: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(surfaceBase)
            setStroke(strokePx, borderSubtle)
            cornerRadii = floatArrayOf(
                topRadiusPx, topRadiusPx,
                topRadiusPx, topRadiusPx,
                0f, 0f,
                0f, 0f
            )
        }
    }

    companion object {
        fun forMode(isDark: Boolean): ConsoleThemePalette {
            return if (isDark) {
                ConsoleThemePalette(
                    isDark = true,
                    surfaceBase = 0xFF111315.toInt(),
                    surfaceTile = 0xFF1B1E22.toInt(),
                    surfaceTileActive = 0xFF20262E.toInt(),
                    surfacePill = 0xFF181B1F.toInt(),
                    surfacePillActive = 0xFF212830.toInt(),
                    surfaceInput = 0xFF16191D.toInt(),
                    borderSubtle = 0xFF2A2F36.toInt(),
                    borderActive = 0xFF7E9BB0.toInt(),
                    divider = 0xFF252A31.toInt(),
                    textPrimary = 0xFFE5E9EF.toInt(),
                    textSecondary = 0xFF8D96A3.toInt(),
                    accent = 0xFF7E9BB0.toInt(),
                    statusOn = 0xFF58A67D.toInt(),
                    statusOff = 0xFF5E6672.toInt(),
                    btnPrimaryBg = 0xFF7E9BB0.toInt(),
                    btnPrimaryText = 0xFF0E1114.toInt(),
                    btnSecondaryBg = 0xFF1D2126.toInt(),
                    btnSecondaryText = 0xFFD8DEE6.toInt(),
                    danger = 0xFFD97272.toInt()
                )
            } else {
                ConsoleThemePalette(
                    isDark = false,
                    surfaceBase = 0xFFF4F5F7.toInt(),
                    surfaceTile = 0xFFFFFFFF.toInt(),
                    surfaceTileActive = 0xFFF1F5F8.toInt(),
                    surfacePill = 0xFFFFFFFF.toInt(),
                    surfacePillActive = 0xFFEDF2F6.toInt(),
                    surfaceInput = 0xFFFFFFFF.toInt(),
                    borderSubtle = 0xFFE1E4E8.toInt(),
                    borderActive = 0xFF4A697D.toInt(),
                    divider = 0xFFE6E9ED.toInt(),
                    textPrimary = 0xFF181B20.toInt(),
                    textSecondary = 0xFF636C78.toInt(),
                    accent = 0xFF4A697D.toInt(),
                    statusOn = 0xFF3D8B62.toInt(),
                    statusOff = 0xFF9AA3AF.toInt(),
                    btnPrimaryBg = 0xFF232B33.toInt(),
                    btnPrimaryText = 0xFFFFFFFF.toInt(),
                    btnSecondaryBg = 0xFFFFFFFF.toInt(),
                    btnSecondaryText = 0xFF1E232A.toInt(),
                    danger = 0xFFC24D4D.toInt()
                )
            }
        }
    }
}
