package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Default HOMIE Dark Liquid Glass Theme Palette constants
val HomieObsidian = Color(0xFF07040C)
val HomieMidnight = Color(0xFF0D061A)
val HomieDeepPurple = Color(0xFF190C33)
val HomieCardBg = Color(0x381C0F3A)
val HomieCardBorder = Color(0x33A855F7)
val HomieSurfaceOverlay = Color(0x22FFFFFF)

// Accent Neons
val ElectricBlue = Color(0xFF00E5FF)
val ElectricBlueDeep = Color(0xFF0091EA)
val NeonViolet = Color(0xFFB388FF)
val NeonPink = Color(0xFFFF4081)
val GlowingCyan = Color(0xFF18FFFF)

// Text tokens
val TextPrimary = Color(0xFFF3F0F7)
val TextSecondary = Color(0xFFB5A9C9)
val TextTertiary = Color(0xFF7D7294)

// Default Liquid Gradients
val HomieBackgroundGradient = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF090412),
        Color(0xFF0E071D),
        Color(0xFF07030E)
    )
)

val HomieGlassCardBrush = Brush.linearGradient(
    colors = listOf(
        Color(0x402A1454),
        Color(0x2414072E)
    )
)

val HomieAccentGradient = Brush.horizontalGradient(
    colors = listOf(
        ElectricBlue,
        NeonViolet
    )
)

val HomieButtonGlowGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFF00D2FF),
        Color(0xFF9D4EDD)
    )
)

enum class HomieAppTheme(
    val id: String,
    val displayName: String,
    val subtitle: String
) {
    MIDNIGHT_PURPLE(
        id = "midnight_purple",
        displayName = "Midnight Purple",
        subtitle = "Obsidian & Electric Cyan"
    ),
    CYBER_NEON(
        id = "cyber_neon",
        displayName = "Cyber Neon",
        subtitle = "Hyper Cyan & Hot Magenta"
    ),
    EMERALD_AURORA(
        id = "emerald_aurora",
        displayName = "Emerald Aurora",
        subtitle = "Deep Forest & Mint Glow"
    ),
    SUNSET_CRIMSON(
        id = "sunset_crimson",
        displayName = "Sunset Crimson",
        subtitle = "Velvet Rose & Amber Gold"
    ),
    ROYAL_GOLD(
        id = "royal_gold",
        displayName = "Royal Gold",
        subtitle = "Obsidian Charcoal & Gold"
    ),
    FROSTED_LIGHT(
        id = "frosted_light",
        displayName = "Frosted Daylight",
        subtitle = "Crisp Light Liquid Glass"
    );

    companion object {
        fun fromId(id: String?): HomieAppTheme =
            entries.firstOrNull { it.id == id } ?: MIDNIGHT_PURPLE
    }
}

data class HomiePalette(
    val theme: HomieAppTheme,
    val isDark: Boolean,
    val backgroundTop: Color,
    val backgroundMid: Color,
    val backgroundBottom: Color,
    val surface: Color,
    val surfaceContainer: Color,
    val cardBgStart: Color,
    val cardBgEnd: Color,
    val floatingBgTop: Color,
    val floatingBgBottom: Color,
    val cardBorder: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val highlightAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val onAccent: Color,
    val menuBackground: Color
) {
    val backgroundGradient: Brush
        get() = Brush.verticalGradient(listOf(backgroundTop, backgroundMid, backgroundBottom))

    val accentGradient: Brush
        get() = Brush.horizontalGradient(listOf(primaryAccent, secondaryAccent))

    val buttonGlowGradient: Brush
        get() = Brush.linearGradient(listOf(primaryAccent, secondaryAccent))

    val inactiveChipBackground: Color
        get() = if (isDark) Color(0x331B0D36).copy(alpha = 0.35f) else Color(0x22FFFFFF)

    val subtleTrackColor: Color
        get() = secondaryAccent.copy(alpha = 0.25f)
}

fun HomieAppTheme.toPalette(): HomiePalette = when (this) {
    HomieAppTheme.MIDNIGHT_PURPLE -> HomiePalette(
        theme = this,
        isDark = true,
        backgroundTop = Color(0xFF090412),
        backgroundMid = Color(0xFF0E071D),
        backgroundBottom = Color(0xFF07030E),
        surface = Color(0xFF0D061A),
        surfaceContainer = Color(0xFF190C33),
        cardBgStart = Color(0x381E1038),
        cardBgEnd = Color(0x22120726),
        floatingBgTop = Color(0xCC1A0C36),
        floatingBgBottom = Color(0xE60D061C),
        cardBorder = Color(0x38A855F7),
        primaryAccent = Color(0xFF00E5FF),
        secondaryAccent = Color(0xFFB388FF),
        highlightAccent = Color(0xFFFF4081),
        textPrimary = Color(0xFFF3F0F7),
        textSecondary = Color(0xFFB5A9C9),
        textTertiary = Color(0xFF7D7294),
        onAccent = Color(0xFF06040C),
        menuBackground = Color(0xFF170B2E)
    )

    HomieAppTheme.CYBER_NEON -> HomiePalette(
        theme = this,
        isDark = true,
        backgroundTop = Color(0xFF040711),
        backgroundMid = Color(0xFF070E20),
        backgroundBottom = Color(0xFF03050C),
        surface = Color(0xFF091024),
        surfaceContainer = Color(0xFF101C3B),
        cardBgStart = Color(0x3B0E1D3D),
        cardBgEnd = Color(0x24071024),
        floatingBgTop = Color(0xCC0D1A38),
        floatingBgBottom = Color(0xE8060D1E),
        cardBorder = Color(0x4000F5D4),
        primaryAccent = Color(0xFF00F5D4),
        secondaryAccent = Color(0xFFFF2E93),
        highlightAccent = Color(0xFF7B61FF),
        textPrimary = Color(0xFFF0F7FF),
        textSecondary = Color(0xFFA2B8D4),
        textTertiary = Color(0xFF6B809E),
        onAccent = Color(0xFF040A12),
        menuBackground = Color(0xFF0E1833)
    )

    HomieAppTheme.EMERALD_AURORA -> HomiePalette(
        theme = this,
        isDark = true,
        backgroundTop = Color(0xFF030D09),
        backgroundMid = Color(0xFF071A12),
        backgroundBottom = Color(0xFF020906),
        surface = Color(0xFF071912),
        surfaceContainer = Color(0xFF0E2C20),
        cardBgStart = Color(0x3B0F2E22),
        cardBgEnd = Color(0x24061710),
        floatingBgTop = Color(0xCC0C281D),
        floatingBgBottom = Color(0xE805140E),
        cardBorder = Color(0x3D00E676),
        primaryAccent = Color(0xFF00E676),
        secondaryAccent = Color(0xFF1DE9B6),
        highlightAccent = Color(0xFFFF6E7F),
        textPrimary = Color(0xFFECF9F2),
        textSecondary = Color(0xFFA2C9B6),
        textTertiary = Color(0xFF6C917E),
        onAccent = Color(0xFF03120A),
        menuBackground = Color(0xFF0B241A)
    )

    HomieAppTheme.SUNSET_CRIMSON -> HomiePalette(
        theme = this,
        isDark = true,
        backgroundTop = Color(0xFF120408),
        backgroundMid = Color(0xFF1D0810),
        backgroundBottom = Color(0xFF0B0205),
        surface = Color(0xFF1A070F),
        surfaceContainer = Color(0xFF2D0F1C),
        cardBgStart = Color(0x3B33101E),
        cardBgEnd = Color(0x241B0710),
        floatingBgTop = Color(0xCC2C0E1A),
        floatingBgBottom = Color(0xE816060D),
        cardBorder = Color(0x40FF5252),
        primaryAccent = Color(0xFFFF6B6B),
        secondaryAccent = Color(0xFFFFB74D),
        highlightAccent = Color(0xFFFF4081),
        textPrimary = Color(0xFFFFF2F4),
        textSecondary = Color(0xFFD6AAB5),
        textTertiary = Color(0xFF966E78),
        onAccent = Color(0xFF160408),
        menuBackground = Color(0xFF280B17)
    )

    HomieAppTheme.ROYAL_GOLD -> HomiePalette(
        theme = this,
        isDark = true,
        backgroundTop = Color(0xFF0A0805),
        backgroundMid = Color(0xFF151109),
        backgroundBottom = Color(0xFF070503),
        surface = Color(0xFF141009),
        surfaceContainer = Color(0xFF241D10),
        cardBgStart = Color(0x3B2B2110),
        cardBgEnd = Color(0x24171107),
        floatingBgTop = Color(0xCC221A0D),
        floatingBgBottom = Color(0xE8110D06),
        cardBorder = Color(0x42FFD54F),
        primaryAccent = Color(0xFFFFD54F),
        secondaryAccent = Color(0xFFFFA726),
        highlightAccent = Color(0xFFFF5252),
        textPrimary = Color(0xFFFFFBF0),
        textSecondary = Color(0xFFD2C4A5),
        textTertiary = Color(0xFF92856A),
        onAccent = Color(0xFF141006),
        menuBackground = Color(0xFF1F180B)
    )

    HomieAppTheme.FROSTED_LIGHT -> HomiePalette(
        theme = this,
        isDark = false,
        backgroundTop = Color(0xFFF3F6FF),
        backgroundMid = Color(0xFFEAF0FF),
        backgroundBottom = Color(0xFFF8F9FD),
        surface = Color(0xFFFFFFFF),
        surfaceContainer = Color(0xFFE3E9FA),
        cardBgStart = Color(0xCCFFFFFF),
        cardBgEnd = Color(0x99EEF2FF),
        floatingBgTop = Color(0xF0FFFFFF),
        floatingBgBottom = Color(0xF5EDF1FF),
        cardBorder = Color(0x3D5C6BC0),
        primaryAccent = Color(0xFF3D5AFE),
        secondaryAccent = Color(0xFF7C4DFF),
        highlightAccent = Color(0xFFE91E63),
        textPrimary = Color(0xFF111428),
        textSecondary = Color(0xFF4A5073),
        textTertiary = Color(0xFF777E9E),
        onAccent = Color(0xFFFFFFFF),
        menuBackground = Color(0xFFF8FAFF)
    )
}
