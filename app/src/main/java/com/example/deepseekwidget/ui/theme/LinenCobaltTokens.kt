package com.example.deepseekwidget.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.deepseekwidget.R

/**
 * Linen Cobalt 统一设计令牌（Single Source of Truth）
 * 字体体系还原自 main 分支：
 * - DisplayFontFamily (SpaceGrotesk)：展示标题、品牌微标与等宽数字
 * - LinenUiFont (FontFamily.SansSerif)：系统默认无衬线中文与正文
 * - LinenMonoFont (FontFamily.Monospace)：API Key 掩码与密钥输入框
 */
@OptIn(ExperimentalTextApi::class)
val DisplayFontFamily = FontFamily(
    Font(
        resId = R.font.space_grotesk,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        resId = R.font.space_grotesk,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
        resId = R.font.space_grotesk,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
    Font(resId = R.font.space_grotesk_bold, weight = FontWeight.Bold),
)

val LinenUiFont: FontFamily = FontFamily.SansSerif
val LinenMonoFont: FontFamily = FontFamily.Monospace

@Immutable
data class LinenCobaltColors(
    val isDark: Boolean,
    val paper: Color,
    val card: Color,
    val drawer: Color,
    val floatingBar: Color,
    val well: Color,
    val hairline: Color,
    val ink: Color,
    val text: Color,
    val secondary: Color,
    val tertiary: Color,
    val cobalt: Color,
    val cobaltFill: Color,
    val cobaltSoft: Color,
    val cobaltRest: Color,
    val onCobalt: Color,
    val danger: Color,
    val dangerSoft: Color,
    val success: Color,
    val successSoft: Color,
)

val LightLinenCobaltColors = LinenCobaltColors(
    isDark = false,
    paper = Color(0xFFF2F4F8),
    card = Color(0xFFFFFFFF),
    drawer = Color(0xFFF6F8FB),
    floatingBar = Color(0xFFFFFFFF),
    well = Color(0xFFEEF1F6),
    hairline = Color(0xFFE2E6EF),
    ink = Color(0xFF0F1115),
    text = Color(0xFF2C313A),
    secondary = Color(0xFF68707D),
    tertiary = Color(0xFF9AA1AE),
    cobalt = Color(0xFF3B5BFD),
    cobaltFill = Color(0xFF3B5BFD),
    cobaltSoft = Color(0x143B5BFD),
    cobaltRest = Color(0x383B5BFD),
    onCobalt = Color(0xFFFFFFFF),
    danger = Color(0xFFDC2626),
    dangerSoft = Color(0x14DC2626),
    success = Color(0xFF059669),
    successSoft = Color(0x14059669),
)

val DarkLinenCobaltColors = LinenCobaltColors(
    isDark = true,
    paper = Color(0xFF0C0D10),
    card = Color(0xFF16181D),
    drawer = Color(0xFF121419),
    floatingBar = Color(0xFF1E2128),
    well = Color(0xFF22252C),
    hairline = Color(0xFF2A2E37),
    ink = Color(0xFFF5F7FA),
    text = Color(0xFFD5D9E2),
    secondary = Color(0xFF9BA3B3),
    tertiary = Color(0xFF768092),
    cobalt = Color(0xFF8BA2FF),
    cobaltFill = Color(0xFF4C62F5),
    cobaltSoft = Color(0x268BA2FF),
    cobaltRest = Color(0x524C62F5),
    onCobalt = Color(0xFFFFFFFF),
    danger = Color(0xFFF87171),
    dangerSoft = Color(0x24F87171),
    success = Color(0xFF34D399),
    successSoft = Color(0x2434D399),
)

object LinenCobaltTypography {
    val largeTitle = TextStyle(
        fontFamily = DisplayFontFamily,
        fontSize = 29.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 35.sp,
        letterSpacing = (-0.5).sp,
    )
    val heroFigure = TextStyle(
        fontFamily = DisplayFontFamily,
        fontSize = 40.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 40.sp,
        letterSpacing = (-1).sp,
        fontFeatureSettings = "tnum",
    )
    val statFigure = TextStyle(
        fontFamily = DisplayFontFamily,
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 28.6.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum",
    )
    val sectionHead = TextStyle(
        fontFamily = DisplayFontFamily,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 25.sp,
        letterSpacing = (-0.3).sp,
    )
    val field = TextStyle(
        fontFamily = LinenUiFont,
        fontSize = 18.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 22.sp,
    )
    val cardTitle = TextStyle(
        fontFamily = LinenUiFont,
        fontSize = 17.5.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 22.sp,
    )
    val rowLabel = TextStyle(
        fontFamily = LinenUiFont,
        fontSize = 15.5.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 21.sp,
    )
    val optionTitle = TextStyle(
        fontFamily = LinenUiFont,
        fontSize = 15.5.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 21.sp,
    )
    val body = TextStyle(
        fontFamily = LinenUiFont,
        fontSize = 15.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 22.sp,
    )
    val action = TextStyle(
        fontFamily = LinenUiFont,
        fontSize = 14.5.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 18.sp,
    )
    val optionDesc = TextStyle(
        fontFamily = LinenUiFont,
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 19.sp,
    )
    val rowSub = TextStyle(
        fontFamily = LinenUiFont,
        fontSize = 13.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 18.sp,
    )
    val countPill = TextStyle(
        fontFamily = DisplayFontFamily,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 14.sp,
        fontFeatureSettings = "tnum",
    )
    val caption = TextStyle(
        fontFamily = LinenUiFont,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 17.sp,
        letterSpacing = 0.3.sp,
    )
    val chartLabel = TextStyle(
        fontFamily = DisplayFontFamily,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 15.sp,
        fontFeatureSettings = "tnum",
    )
    val mono = TextStyle(
        fontFamily = LinenMonoFont,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum",
    )
    val monoSmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 14.sp,
        fontFeatureSettings = "tnum",
    )
    val microBrand = TextStyle(
        fontFamily = DisplayFontFamily,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 14.sp,
        letterSpacing = 1.6.sp,
    )
}

object LinenCobaltRadius {
    val bar = 5.dp
    val field = 11.dp
    val card = 16.dp
    val full = 9999.dp

    val CardShape = RoundedCornerShape(card)
    val FieldShape = RoundedCornerShape(field)
    val PillShape = CircleShape
}

object LinenCobaltSpacing {
    val margin = 20.dp
    val cardPadding = 16.dp
    val rowHeight = 62.dp
    val rowHeightCompact = 50.dp
    val iconSlot = 26.dp
    val iconTextGap = 12.dp
    val sectionGap = 24.dp
    val headToCard = 12.dp
    val formGroupGap = 20.dp
    val insetDividerStart = 54.dp
}

val LocalLinenColors = staticCompositionLocalOf { LightLinenCobaltColors }
val LocalDarkTheme = staticCompositionLocalOf { false }
