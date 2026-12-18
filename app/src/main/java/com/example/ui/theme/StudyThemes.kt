package com.example.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class StudyPalette(
    val id: String,
    val name: String,
    val isDark: Boolean,
    val bg: Color,
    val card: Color,
    val cardHover: Color,
    val border: Color,
    val accent: Color,
    val accentHover: Color,
    val accent2: Color,
    val ringTrack: Color,
    val emptyCell: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val textSubtle: Color,
    val emerald: Color,
    val amber: Color,
    val rose: Color,
    val onAccent: Color = Color.White
) {
    val accentSoft: Color get() = accent.copy(alpha = if (isDark) 0.16f else 0.12f)
    val accentBorder: Color get() = accent.copy(alpha = 0.45f)
    val modeLabel: String get() = if (isDark) "dark" else "light"
}

object StudyThemes {
    private val DarkTextPrimary = Color(0xFFFFFFFF)
    private val DarkTextSecondary = Color(0xFFE2E8F0)
    private val DarkTextMuted = Color(0xFF94A3B8)
    private val DarkTextSubtle = Color(0xFF64748B)
    private val DarkEmerald = Color(0xFF34D399)
    private val DarkAmber = Color(0xFFFBBF24)
    private val DarkRose = Color(0xFFFB7185)

    private val LightTextPrimary = Color(0xFF0F172A)
    private val LightTextSecondary = Color(0xFF334155)
    private val LightTextMuted = Color(0xFF475569)
    private val LightTextSubtle = Color(0xFF64748B)
    private val LightEmerald = Color(0xFF059669)
    private val LightAmber = Color(0xFFD97706)
    private val LightRose = Color(0xFFE11D48)

    val MidnightBlue = StudyPalette(
        id = "midnight_blue",
        name = "Midnight Blue",
        isDark = true,
        bg = Color(0xFF131622),
        card = Color(0xFF1B1F2E),
        cardHover = Color(0xFF24293D),
        border = Color(0xFF2D344C),
        accent = Color(0xFF4F7DF3),
        accentHover = Color(0xFF3E6CE5),
        accent2 = Color(0xFF06B6D4),
        ringTrack = Color(0xFF22273A),
        emptyCell = Color(0xFF252B40),
        textPrimary = DarkTextPrimary,
        textSecondary = DarkTextSecondary,
        textMuted = DarkTextMuted,
        textSubtle = DarkTextSubtle,
        emerald = DarkEmerald,
        amber = DarkAmber,
        rose = DarkRose
    )

    val EmeraldForest = StudyPalette(
        id = "emerald_forest",
        name = "Emerald Forest",
        isDark = true,
        bg = Color(0xFF111C18),
        card = Color(0xFF182722),
        cardHover = Color(0xFF21342D),
        border = Color(0xFF2B443B),
        accent = Color(0xFF10B981),
        accentHover = Color(0xFF059669),
        accent2 = Color(0xFF38BDF8),
        ringTrack = Color(0xFF1F312A),
        emptyCell = Color(0xFF233830),
        textPrimary = DarkTextPrimary,
        textSecondary = DarkTextSecondary,
        textMuted = DarkTextMuted,
        textSubtle = DarkTextSubtle,
        emerald = DarkEmerald,
        amber = DarkAmber,
        rose = DarkRose
    )

    val AmethystDusk = StudyPalette(
        id = "amethyst_dusk",
        name = "Amethyst Dusk",
        isDark = true,
        bg = Color(0xFF161324),
        card = Color(0xFF1F1B32),
        cardHover = Color(0xFF292442),
        border = Color(0xFF363054),
        accent = Color(0xFFA855F7),
        accentHover = Color(0xFF9333EA),
        accent2 = Color(0xFFF472B6),
        ringTrack = Color(0xFF26213D),
        emptyCell = Color(0xFF2A2444),
        textPrimary = DarkTextPrimary,
        textSecondary = DarkTextSecondary,
        textMuted = DarkTextMuted,
        textSubtle = DarkTextSubtle,
        emerald = DarkEmerald,
        amber = DarkAmber,
        rose = DarkRose
    )

    val NordicSky = StudyPalette(
        id = "nordic_sky",
        name = "Nordic Sky",
        isDark = true,
        bg = Color(0xFF131C26),
        card = Color(0xFF1B2735),
        cardHover = Color(0xFF233344),
        border = Color(0xFF2E4257),
        accent = Color(0xFF38BDF8),
        accentHover = Color(0xFF0EA5E9),
        accent2 = Color(0xFF818CF8),
        ringTrack = Color(0xFF213040),
        emptyCell = Color(0xFF253647),
        textPrimary = DarkTextPrimary,
        textSecondary = DarkTextSecondary,
        textMuted = DarkTextMuted,
        textSubtle = DarkTextSubtle,
        emerald = DarkEmerald,
        amber = DarkAmber,
        rose = DarkRose
    )

    val DaylightPaper = StudyPalette(
        id = "daylight_paper",
        name = "Daylight Paper",
        isDark = false,
        bg = Color(0xFFF3F6FB),
        card = Color(0xFFFFFFFF),
        cardHover = Color(0xFFEEF2F9),
        border = Color(0xFFDCE3F0),
        accent = Color(0xFF3B68E8),
        accentHover = Color(0xFF2954D1),
        accent2 = Color(0xFF0EA5E9),
        ringTrack = Color(0xFFE6ECF7),
        emptyCell = Color(0xFFE2E8F0),
        textPrimary = LightTextPrimary,
        textSecondary = LightTextSecondary,
        textMuted = LightTextMuted,
        textSubtle = LightTextSubtle,
        emerald = LightEmerald,
        amber = LightAmber,
        rose = LightRose
    )

    val WarmSand = StudyPalette(
        id = "warm_sand",
        name = "Warm Sand",
        isDark = false,
        bg = Color(0xFFFAF6F0),
        card = Color(0xFFFFFFFF),
        cardHover = Color(0xFFF5EDE1),
        border = Color(0xFFE7DCCB),
        accent = Color(0xFFD97706),
        accentHover = Color(0xFFB45309),
        accent2 = Color(0xFF0D9488),
        ringTrack = Color(0xFFEFE6D8),
        emptyCell = Color(0xFFECE2D3),
        textPrimary = LightTextPrimary,
        textSecondary = LightTextSecondary,
        textMuted = LightTextMuted,
        textSubtle = LightTextSubtle,
        emerald = LightEmerald,
        amber = LightAmber,
        rose = LightRose
    )

    val MintBreeze = StudyPalette(
        id = "mint_breeze",
        name = "Mint Breeze",
        isDark = false,
        bg = Color(0xFFEFF8F4),
        card = Color(0xFFFFFFFF),
        cardHover = Color(0xFFE4F3EC),
        border = Color(0xFFCFE4DA),
        accent = Color(0xFF059669),
        accentHover = Color(0xFF047857),
        accent2 = Color(0xFF0284C7),
        ringTrack = Color(0xFFDCF0E6),
        emptyCell = Color(0xFFD8ECE2),
        textPrimary = LightTextPrimary,
        textSecondary = LightTextSecondary,
        textMuted = LightTextMuted,
        textSubtle = LightTextSubtle,
        emerald = LightEmerald,
        amber = LightAmber,
        rose = LightRose
    )

    val LavenderMist = StudyPalette(
        id = "lavender_mist",
        name = "Lavender Mist",
        isDark = false,
        bg = Color(0xFFF5F3FF),
        card = Color(0xFFFFFFFF),
        cardHover = Color(0xFFECE7FE),
        border = Color(0xFFDFD8F7),
        accent = Color(0xFF7C3AED),
        accentHover = Color(0xFF6D28D9),
        accent2 = Color(0xFFEC4899),
        ringTrack = Color(0xFFE8E2FC),
        emptyCell = Color(0xFFE5DFF8),
        textPrimary = LightTextPrimary,
        textSecondary = LightTextSecondary,
        textMuted = LightTextMuted,
        textSubtle = LightTextSubtle,
        emerald = LightEmerald,
        amber = LightAmber,
        rose = LightRose
    )

    val ALL = listOf(
        MidnightBlue, EmeraldForest, AmethystDusk, NordicSky,
        DaylightPaper, WarmSand, MintBreeze, LavenderMist
    )

    fun byId(id: String): StudyPalette = ALL.find { it.id == id } ?: MidnightBlue
}

val LocalStudyPalette = staticCompositionLocalOf { StudyThemes.MidnightBlue }

fun parseHexColor(hex: String, fallback: Color = Color(0xFF4F7DF3)): Color {
    return try {
        val clean = hex.trim().removePrefix("#")
        val value = clean.toLong(16)
        when (clean.length) {
            6 -> Color(0xFF000000L or value)
            8 -> Color(value)
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}
