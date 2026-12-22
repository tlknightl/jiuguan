package com.sillytavern.viewer

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * 控制台外观栏位（轻量索引保存在 SharedPreferences，完整 JSON 独立落在 filesDir/console_themes/<id>.json）
 * - 支持无上限导入自定义 JSON（含嵌入背景图），不撑爆 SharedPreferences 内存；
 * - 默认初始化 4 个栏位（外观1~外观4，其中外观4为雪霁樱灰），全部可删除、可替换、可拖动排序；
 * - 支持勾选多个栏位开启轮换。
 */
data class ConsoleThemeSlot(
    val id: String,
    val name: String,
    val baseStyle: Int = ConsoleThemePalette.STYLE_MATTE,
    val dynamicBase: Boolean = false,
    val jsonFileName: String? = null,
    val rotation: Boolean = false,
    val previewBase: Int = 0xFF111315.toInt(),
    val previewTile: Int = 0xFF1B1E22.toInt(),
    val previewAccent: Int = 0xFF7E9BB0.toInt()
)

object ConsoleThemeStore {
    const val KEY_SLOTS_INDEX = "console_theme_slots_index_v1"
    const val KEY_ACTIVE_ID = "console_theme_active_id_v1"
    const val KEY_ROTATION_ENABLED = "console_theme_rotation_enabled_v1"
    private const val KEY_SEEDED = "console_theme_slots_seeded_v1"
    private const val LEGACY_IMPORTED_KEY = "imported_console_theme_json"
    private const val LEGACY_STYLE_KEY = "console_style"
    private const val THEMES_DIR = "console_themes"

    private const val DEFAULT_SAKURA_JSON = """
{
  "name": "外观4",
  "baseStyle": 0,
  "colors": {
    "surfaceBase": "#F4EEF0",
    "surfaceTile": "#C2FFFBFC",
    "surfaceTileActive": "#E8F5E5EA",
    "surfacePill": "#FFF9FAFC",
    "surfacePillActive": "#F2E1E6",
    "surfaceInput": "#FFFFFF",
    "borderSubtle": "#E1D3D8",
    "borderActive": "#A66F81",
    "divider": "#E7DCE0",
    "textPrimary": "#2B2226",
    "textSecondary": "#7B6970",
    "accent": "#A66F81",
    "statusOn": "#65967B",
    "statusOff": "#B7A7AD",
    "btnPrimaryBg": "#8B5A6B",
    "btnPrimaryText": "#FFF8FA",
    "btnSecondaryBg": "#F9F3F5",
    "btnSecondaryText": "#3A2C32",
    "danger": "#B85A64",
    "pixelShadow": "#D7C5CC",
    "pixelHighlight": "#99FFFFFF"
  },
  "layout": {
    "sheetRadiusDp": 26,
    "cardRadiusDp": 18,
    "pillRadiusDp": 20,
    "inputRadiusDp": 14,
    "badgeRadiusDp": 12,
    "cardStrokeDp": 1,
    "pillStrokeDp": 1,
    "sheetStrokeDp": 1,
    "tileGapDp": 10,
    "sectionGapDp": 15,
    "cardPaddingDp": 14,
    "rootPaddingHorizontalDp": 18,
    "rowMinHeightDp": 50,
    "tileColumns": 2,
    "cardShadowOffsetDp": 0,
    "cardShadowColor": "#D7C5CC",
    "cardHighlightColor": "#99FFFFFF",
    "cardHighlightHeightDp": 0,
    "dividerThicknessPx": 1,
    "fontFamily": "serif",
    "titleSizeSp": 18.5,
    "tileTitleSizeSp": 14,
    "rowTitleSizeSp": 13.5,
    "summarySizeSp": 11.5,
    "indicatorShape": "diamond",
    "showFooterHint": false,
    "showDividers": true,
    "showStatusDots": true,
    "showVersionBadge": true,
    "titleText": "手账",
    "verBadgeText": "春",
    "order": ["bookmarks", "tiles", "perf", "pip", "rows", "easter"],
    "hiddenSections": ["footer"]
  },
  "backdrop": {
    "type": "gradient",
    "gradientStart": "#FAF4F6",
    "gradientEnd": "#ECE2E6",
    "gradientAngle": "tl_br",
    "patternColor": "#A66F81",
    "patternOpacity": 0.14,
    "patternSpacingDp": 20,
    "cornerText": "樱",
    "cornerTextColor": "#A66F81",
    "cornerTextOpacity": 0.18,
    "bgImageOpacity": 0.25,
    "bgImageScale": "crop"
  },
  "dark": {
    "colors": {
      "surfaceBase": "#191518",
      "surfaceTile": "#E0231D21",
      "surfaceTileActive": "#EB32262C",
      "surfacePill": "#E01F191D",
      "surfacePillActive": "#EB362930",
      "surfaceInput": "#161215",
      "borderSubtle": "#3D3037",
      "borderActive": "#C98FA2",
      "divider": "#30262B",
      "textPrimary": "#F0E6EA",
      "textSecondary": "#AA939C",
      "accent": "#C98FA2",
      "statusOn": "#74A88B",
      "statusOff": "#695960",
      "btnPrimaryBg": "#C98FA2",
      "btnPrimaryText": "#1C1418",
      "btnSecondaryBg": "#272025",
      "btnSecondaryText": "#E8DCE1",
      "danger": "#D97A82",
      "pixelShadow": "#0D0A0C",
      "pixelHighlight": "#24FFFFFF"
    },
    "backdrop": {
      "type": "gradient",
      "gradientStart": "#1F191D",
      "gradientEnd": "#141013",
      "gradientAngle": "tl_br",
      "patternColor": "#C98FA2",
      "patternOpacity": 0.12,
      "patternSpacingDp": 20,
      "cornerText": "樱",
      "cornerTextColor": "#C98FA2",
      "cornerTextOpacity": 0.18,
      "bgImageOpacity": 0.22,
      "bgImageScale": "crop"
    }
  },
  "light": {
    "colors": {
      "surfaceBase": "#F4EEF0",
      "surfaceTile": "#C2FFFBFC",
      "surfaceTileActive": "#E8F5E5EA",
      "surfacePill": "#FFF9FAFC",
      "surfacePillActive": "#F2E1E6",
      "surfaceInput": "#FFFFFF",
      "borderSubtle": "#E1D3D8",
      "borderActive": "#A66F81",
      "divider": "#E7DCE0",
      "textPrimary": "#2B2226",
      "textSecondary": "#7B6970",
      "accent": "#A66F81",
      "statusOn": "#65967B",
      "statusOff": "#B7A7AD",
      "btnPrimaryBg": "#8B5A6B",
      "btnPrimaryText": "#FFF8FA",
      "btnSecondaryBg": "#F9F3F5",
      "btnSecondaryText": "#3A2C32",
      "danger": "#B85A64",
      "pixelShadow": "#D7C5CC",
      "pixelHighlight": "#99FFFFFF"
    },
    "backdrop": {
      "type": "gradient",
      "gradientStart": "#FAF4F6",
      "gradientEnd": "#ECE2E6",
      "gradientAngle": "tl_br",
      "patternColor": "#A66F81",
      "patternOpacity": 0.14,
      "patternSpacingDp": 20,
      "cornerText": "樱",
      "cornerTextColor": "#A66F81",
      "cornerTextOpacity": 0.18,
      "bgImageOpacity": 0.25,
      "bgImageScale": "crop"
    }
  }
}
"""

    private fun themesDir(context: Context): File {
        val dir = File(context.filesDir, THEMES_DIR)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun buildDefaultSlots(context: Context): MutableList<ConsoleThemeSlot> {
        val s1 = ConsoleThemePalette.forMode(isDark = true, style = ConsoleThemePalette.STYLE_MATTE)
        val s2 = ConsoleThemePalette.forMode(isDark = false, style = ConsoleThemePalette.STYLE_INK)
        val s3 = ConsoleThemePalette.forMode(isDark = true, style = ConsoleThemePalette.STYLE_PIXEL_WINTER)

        val sakuraFile = "default_4_${UUID.randomUUID().toString().take(8)}.json"
        writeThemeJsonFile(context, sakuraFile, DEFAULT_SAKURA_JSON.trim())
        val sakuraParsed = ConsoleThemePalette.parseImportedThemeJson(DEFAULT_SAKURA_JSON)
        val sakuraPal = ConsoleThemePalette.applyColorOverrides(s1, sakuraParsed?.colors)

        return mutableListOf(
            ConsoleThemeSlot(
                id = "default_1",
                name = "外观1",
                baseStyle = ConsoleThemePalette.STYLE_MATTE,
                dynamicBase = true,
                jsonFileName = null,
                rotation = false,
                previewBase = s1.surfaceBase,
                previewTile = s1.surfaceTile,
                previewAccent = s1.accent
            ),
            ConsoleThemeSlot(
                id = "default_2",
                name = "外观2",
                baseStyle = ConsoleThemePalette.STYLE_INK,
                dynamicBase = true,
                jsonFileName = null,
                rotation = false,
                previewBase = s2.surfaceBase,
                previewTile = s2.surfaceTile,
                previewAccent = s2.accent
            ),
            ConsoleThemeSlot(
                id = "default_3",
                name = "外观3",
                baseStyle = ConsoleThemePalette.STYLE_PIXEL_WINTER,
                dynamicBase = true,
                jsonFileName = null,
                rotation = false,
                previewBase = s3.surfaceBase,
                previewTile = s3.surfaceTile,
                previewAccent = s3.accent
            ),
            ConsoleThemeSlot(
                id = "default_4",
                name = "外观4",
                baseStyle = ConsoleThemePalette.STYLE_MATTE,
                dynamicBase = false,
                jsonFileName = sakuraFile,
                rotation = false,
                previewBase = sakuraPal.surfaceBase,
                previewTile = sakuraPal.surfaceTile,
                previewAccent = sakuraPal.accent
            )
        )
    }

    fun loadSlots(context: Context, prefs: SharedPreferences): MutableList<ConsoleThemeSlot> {
        val seeded = prefs.getBoolean(KEY_SEEDED, false)
        if (!seeded) {
            val defaults = buildDefaultSlots(context)
            var activeId = "default_${(prefs.getInt(LEGACY_STYLE_KEY, 0).coerceIn(0, 2)) + 1}"
            val legacyJson = prefs.getString(LEGACY_IMPORTED_KEY, null)
            if (!legacyJson.isNullOrBlank()) {
                val parsed = ConsoleThemePalette.parseImportedThemeJson(legacyJson)
                if (parsed != null) {
                    val slot = createSlotFromJson(context, legacyJson, parsed)
                    if (slot != null) {
                        defaults.add(slot)
                        activeId = slot.id
                    }
                }
            }
            saveSlots(prefs, defaults)
            prefs.edit()
                .putBoolean(KEY_SEEDED, true)
                .putString(KEY_ACTIVE_ID, activeId)
                .apply()
            return defaults
        }

        val raw = prefs.getString(KEY_SLOTS_INDEX, null).orEmpty()
        val list = mutableListOf<ConsoleThemeSlot>()
        if (raw.isNotBlank()) {
            try {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    if (id.isEmpty()) continue
                    val fileName = o.optString("jsonFileName", "").trim().takeIf { it.isNotEmpty() }
                    list.add(
                        ConsoleThemeSlot(
                            id = id,
                            name = o.optString("name", "外观").ifBlank { "外观" }.take(24),
                            baseStyle = o.optInt("baseStyle", 0).coerceIn(0, 2),
                            dynamicBase = o.optBoolean("dynamicBase", false),
                            jsonFileName = fileName,
                            rotation = o.optBoolean("rotation", false),
                            previewBase = o.optInt("previewBase", 0xFF111315.toInt()),
                            previewTile = o.optInt("previewTile", 0xFF1B1E22.toInt()),
                            previewAccent = o.optInt("previewAccent", 0xFF7E9BB0.toInt())
                        )
                    )
                }
            } catch (_: Exception) {
            }
        }
        if (list.isEmpty()) {
            val defaults = buildDefaultSlots(context)
            saveSlots(prefs, defaults)
            prefs.edit().putString(KEY_ACTIVE_ID, defaults.first().id).apply()
            return defaults
        }
        return list
    }

    fun saveSlots(prefs: SharedPreferences, slots: List<ConsoleThemeSlot>) {
        val arr = JSONArray()
        for (s in slots) {
            val o = JSONObject().apply {
                put("id", s.id)
                put("name", s.name)
                put("baseStyle", s.baseStyle)
                put("dynamicBase", s.dynamicBase)
                put("jsonFileName", s.jsonFileName ?: "")
                put("rotation", s.rotation)
                put("previewBase", s.previewBase)
                put("previewTile", s.previewTile)
                put("previewAccent", s.previewAccent)
            }
            arr.put(o)
        }
        prefs.edit().putString(KEY_SLOTS_INDEX, arr.toString()).apply()
    }

    fun resolveActiveSlot(prefs: SharedPreferences, slots: List<ConsoleThemeSlot>): ConsoleThemeSlot {
        val activeId = prefs.getString(KEY_ACTIVE_ID, null)
        return slots.firstOrNull { it.id == activeId } ?: slots.first()
    }

    fun setActiveSlot(prefs: SharedPreferences, slotId: String) {
        prefs.edit().putString(KEY_ACTIVE_ID, slotId).apply()
    }

    fun isRotationEnabled(prefs: SharedPreferences): Boolean {
        return prefs.getBoolean(KEY_ROTATION_ENABLED, false)
    }

    fun setRotationEnabled(prefs: SharedPreferences, enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ROTATION_ENABLED, enabled).apply()
    }

    fun advanceRotationIfNeeded(context: Context, prefs: SharedPreferences): ConsoleThemeSlot {
        val slots = loadSlots(context, prefs)
        if (!isRotationEnabled(prefs)) {
            return resolveActiveSlot(prefs, slots)
        }
        val rotating = slots.filter { it.rotation }
        if (rotating.size < 2) {
            return resolveActiveSlot(prefs, slots)
        }
        val curId = prefs.getString(KEY_ACTIVE_ID, null)
        val curIdx = rotating.indexOfFirst { it.id == curId }
        val next = rotating[(curIdx + 1) % rotating.size]
        setActiveSlot(prefs, next.id)
        return next
    }

    fun createSlotFromJson(
        context: Context,
        jsonText: String,
        parsed: ImportedConsoleTheme
    ): ConsoleThemeSlot? {
        val id = "custom_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val fileName = "$id.json"
        if (!writeThemeJsonFile(context, fileName, jsonText)) return null
        val preview = computePreviewPalette(parsed)
        return ConsoleThemeSlot(
            id = id,
            name = parsed.name.ifBlank { "JSON" }.take(24),
            baseStyle = parsed.baseStyle ?: ConsoleThemePalette.STYLE_MATTE,
            dynamicBase = false,
            jsonFileName = fileName,
            rotation = false,
            previewBase = preview.surfaceBase,
            previewTile = preview.surfaceTile,
            previewAccent = preview.accent
        )
    }

    fun replaceSlotWithJson(
        context: Context,
        prefs: SharedPreferences,
        slotId: String,
        jsonText: String,
        parsed: ImportedConsoleTheme
    ): ConsoleThemeSlot? {
        val slots = loadSlots(context, prefs)
        val idx = slots.indexOfFirst { it.id == slotId }
        if (idx < 0) return null
        val old = slots[idx]
        val fileName = old.jsonFileName ?: "slot_${old.id}_${UUID.randomUUID().toString().take(6)}.json"
        if (!writeThemeJsonFile(context, fileName, jsonText)) return null
        val preview = computePreviewPalette(parsed)
        val updated = old.copy(
            name = parsed.name.ifBlank { old.name }.take(24),
            baseStyle = parsed.baseStyle ?: old.baseStyle,
            dynamicBase = false,
            jsonFileName = fileName,
            previewBase = preview.surfaceBase,
            previewTile = preview.surfaceTile,
            previewAccent = preview.accent
        )
        slots[idx] = updated
        saveSlots(prefs, slots)
        return updated
    }

    fun deleteSlot(context: Context, prefs: SharedPreferences, slotId: String): Boolean {
        val slots = loadSlots(context, prefs)
        if (slots.size <= 1) return false
        val idx = slots.indexOfFirst { it.id == slotId }
        if (idx < 0) return false
        val removed = slots.removeAt(idx)
        removed.jsonFileName?.let { deleteThemeJsonFile(context, it) }
        saveSlots(prefs, slots)
        if (prefs.getString(KEY_ACTIVE_ID, null) == slotId) {
            setActiveSlot(prefs, slots.first().id)
        }
        return true
    }

    fun resetToDefaults(context: Context, prefs: SharedPreferences): List<ConsoleThemeSlot> {
        val oldSlots = loadSlots(context, prefs)
        oldSlots.forEach { it.jsonFileName?.let { fn -> deleteThemeJsonFile(context, fn) } }
        val defaults = buildDefaultSlots(context)
        saveSlots(prefs, defaults)
        setActiveSlot(prefs, defaults.first().id)
        setRotationEnabled(prefs, false)
        return defaults
    }

    fun readSlotJson(context: Context, slot: ConsoleThemeSlot): String? {
        val fn = slot.jsonFileName ?: return null
        val file = File(themesDir(context), fn)
        if (!file.exists()) return null
        return try {
            file.readText(Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    fun buildPaletteForSlot(
        context: Context,
        slot: ConsoleThemeSlot,
        isDark: Boolean
    ): ConsoleThemePalette {
        if (slot.dynamicBase) {
            return ConsoleThemePalette.forMode(isDark, slot.baseStyle)
        }
        val raw = readSlotJson(context, slot)
        val parsed = raw?.let { ConsoleThemePalette.parseImportedThemeJson(it) }
        val effectiveStyle = parsed?.baseStyle ?: slot.baseStyle
        var pal = ConsoleThemePalette.forMode(isDark, effectiveStyle)
        if (parsed != null) {
            pal = ConsoleThemePalette.applyColorOverrides(pal, parsed.colorsForMode(isDark))
            val resolvedBackdrop = parsed.backdropForMode(isDark)
            if (parsed.layout != null || resolvedBackdrop != null || parsed.effects != null ||
                parsed.eyeCare != null || parsed.easter != null
            ) {
                val embeddedFont = parsed.layout?.customFontBase64?.let {
                    ConsoleThemePalette.loadFontFromBase64(context, it)
                }
                pal = pal.copy(
                    layoutConfig = parsed.layout,
                    backdropConfig = resolvedBackdrop,
                    effectsConfig = parsed.effects,
                    eyeCareConfig = parsed.eyeCare,
                    easterConfig = parsed.easter,
                    customFontTypeface = embeddedFont
                )
            }
        }
        return pal
    }

    private fun computePreviewPalette(parsed: ImportedConsoleTheme): ConsoleThemePalette {
        val preferredDark = parsed.darkVariant != null || (parsed.baseStyle ?: 0) != ConsoleThemePalette.STYLE_INK
        val base = ConsoleThemePalette.forMode(
            isDark = preferredDark,
            style = parsed.baseStyle ?: ConsoleThemePalette.STYLE_MATTE
        )
        return ConsoleThemePalette.applyColorOverrides(base, parsed.colorsForMode(preferredDark))
    }

    private fun writeThemeJsonFile(context: Context, fileName: String, content: String): Boolean {
        return try {
            val file = File(themesDir(context), fileName)
            file.writeText(content, Charsets.UTF_8)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun deleteThemeJsonFile(context: Context, fileName: String) {
        try {
            val file = File(themesDir(context), fileName)
            if (file.exists()) file.delete()
        } catch (_: Exception) {
        }
    }
}
