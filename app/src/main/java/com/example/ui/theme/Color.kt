package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Royal Walnut & Burnished Brass Dark Palette
val EspressoBg = Color(0xFF120E0B)
val WalnutSurface = Color(0xFF1B1510)
val WalnutElevated = Color(0xFF251D17)
val WalnutContainer = Color(0xFF31261E)
val WalnutOutline = Color(0xFF4B3B2E)

val AntiqueGold = Color(0xFFE0B36B)
val AntiqueGoldLight = Color(0xFFF2D29B)
val AntiqueGoldDark = Color(0xFF9C7232)
val OnGoldDark = Color(0xFF1B1307)

val JadeEmerald = Color(0xFF35B883)
val JadeContainer = Color(0xFF123628)
val RubyCrimson = Color(0xFFE55959)
val RubyContainer = Color(0xFF421616)

val WarmIvory = Color(0xFFF5EDE0)
val WarmIvoryMuted = Color(0xFFBBAE9D)

// Board Themes
data class BoardPalette(
    val id: String,
    val titleFa: String,
    val lightSquare: Color,
    val darkSquare: Color,
    val frameOuter: Color,
    val frameInner: Color,
    val selectedHighlight: Color,
    val lastMoveLight: Color,
    val lastMoveDark: Color,
    val legalDot: Color,
    val checkGlow: Color,
    val isPerspective25D: Boolean = false
)

val BoardThemes = listOf(
    BoardPalette(
        id = "board_25d",
        titleFa = "تخته ۲.۵ بعدی",
        lightSquare = Color(0xFFDFBE8C),
        darkSquare = Color(0xFF6B3E26),
        frameOuter = Color(0xFF1F140D),
        frameInner = Color(0xFF4B2E1A),
        selectedHighlight = Color(0x992ECC71),
        lastMoveLight = Color(0xFFE5C46D),
        lastMoveDark = Color(0xFF9C7235),
        legalDot = Color(0xCC2ECC71),
        checkGlow = Color(0xCCE03838),
        isPerspective25D = true
    ),
    BoardPalette(
        id = "walnut",
        titleFa = "چوب گردو",
        lightSquare = Color(0xFFF0DEC0),
        darkSquare = Color(0xFF8D5B3C),
        frameOuter = Color(0xFF2E1E14),
        frameInner = Color(0xFF563723),
        selectedHighlight = Color(0x99E6B84C),
        lastMoveLight = Color(0xFFE3CA82),
        lastMoveDark = Color(0xFFA67C3E),
        legalDot = Color(0x99267A57),
        checkGlow = Color(0xCCE03838)
    ),
    BoardPalette(
        id = "emerald",
        titleFa = "زمرد کلاسیک",
        lightSquare = Color(0xFFEEEED2),
        darkSquare = Color(0xFF527D5E),
        frameOuter = Color(0xFF1A281E),
        frameInner = Color(0xFF2F4A37),
        selectedHighlight = Color(0x99E6C44C),
        lastMoveLight = Color(0xFFF4F687),
        lastMoveDark = Color(0xFF8CA654),
        legalDot = Color(0x991E3A28),
        checkGlow = Color(0xCCE03838)
    ),
    BoardPalette(
        id = "slate",
        titleFa = "سنگ مرمر",
        lightSquare = Color(0xFFE3E7EC),
        darkSquare = Color(0xFF4D5E72),
        frameOuter = Color(0xFF192029),
        frameInner = Color(0xFF303C4B),
        selectedHighlight = Color(0x99D9AA5B),
        lastMoveLight = Color(0xFFCDD9E5),
        lastMoveDark = Color(0xFF5F7A97),
        legalDot = Color(0x9935B883),
        checkGlow = Color(0xCCE03838)
    )
)
