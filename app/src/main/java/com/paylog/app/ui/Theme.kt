package com.paylog.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.paylog.app.model.PayApp

/** All colours live here so screens never carry raw hex values. */
object Pal {
    // Neutral base (the 60%)
    val Ink = Color(0xFF1C1B22)
    val Muted = Color(0xFF5C5A66)
    val Bg = Color(0xFFF6F6F9)
    val Line = Color(0xFFE4E2EA)
    val White = Color(0xFFFFFFFF)

    // Meaning colours
    val Error = Color(0xFFB3261E)
    val Ok = Color(0xFF1E8E3E)

    // PhonePe page colours
    val PhonePe = Color(0xFF5F259F)
    val PhonePeDeep = Color(0xFF4A1C7E)
    val PhonePeLavender = Color(0xFFF4EEFB)
    val PhonePeTint = Color(0xFFEFE6FA)
    val PhonePeBorder = Color(0xFFC9B3E6)
    val PhonePeField = Color(0xFFFBF8FE)
    val PhonePeHeaderSoft = Color(0xFFE9DDF7)

    // Google Pay page colours
    val GBlue = Color(0xFF1A73E8)
    val GBlueDeep = Color(0xFF174EA6)
    val GBlueTint = Color(0xFFE8F0FE)
    val GRed = Color(0xFFEA4335)
    val GYellow = Color(0xFFFBBC04)
    val GGreen = Color(0xFF34A853)
    val GGrey = Color(0xFFF1F3F4)
    val GLine = Color(0xFFDADCE0)
    val GText = Color(0xFF202124)
    val GTextSoft = Color(0xFF3C4043)
    val GMuted = Color(0xFF5F6368)

    // PhonePe bank-transfer receipt (dark, as the real app shows it)
    val DarkBg = Color(0xFF111113)
    val DarkCard = Color(0xFF1B1B1D)
    val DarkLine = Color(0xFF3A3A3D)
    val DarkText = Color(0xFFF2F2F4)
    val DarkMuted = Color(0xFFB4B4BA)
    val PurpleDot = Color(0xFF3B1B63)
    val PurpleIcon = Color(0xFF9B6BE8)
    val BankBlue = Color(0xFF1D5BD6)
    val BankRed = Color(0xFFD7263D)
    val AvatarPurple = Color(0xFFA66CF2)

    // Success screens
    val SuccessGreen = Color(0xFF0B7A2D)
    val TickGreen = Color(0xFF2E9E4F)
    val Cream = Color(0xFFFFF59D)
    val GNavy = Color(0xFF1E2130)
    val GNavyText = Color(0xFFC7C9D6)
    val GBadgeLavender = Color(0xFFB9B4F0)
    val GBadgeBlue = Color(0xFF4F6BED)
    val GBadgeBlueSoft = Color(0xFF8FA2F7)
    val GBadgeGlyph = Color(0xFF3D5AFE)
}

/** Colours for one app's own pages. */
class AppTheme(
    val page: Color,
    val header: Color,
    val onHeader: Color,
    val onHeaderSoft: Color,
    val darkHeaderIcons: Boolean,
    val card: Color,
    val label: Color,
    val field: Color,
    val fieldBorder: Color,
    val accent: Color,
    val tint: Color,
    val tintText: Color,
    val formTitle: String,
    val txnLabel: String,
)

fun themeOf(app: PayApp): AppTheme = when (app) {
    PayApp.PHONEPE -> AppTheme(
        page = Pal.PhonePeLavender,
        header = Pal.PhonePe,
        onHeader = Pal.White,
        onHeaderSoft = Pal.PhonePeHeaderSoft,
        darkHeaderIcons = false,
        card = Pal.White,
        label = Pal.PhonePeDeep,
        field = Pal.PhonePeField,
        fieldBorder = Pal.PhonePeBorder,
        accent = Pal.PhonePe,
        tint = Pal.PhonePeTint,
        tintText = Pal.PhonePeDeep,
        formTitle = "PhonePe payment",
        txnLabel = "PhonePe Transaction ID",
    )
    PayApp.GPAY -> AppTheme(
        page = Pal.White,
        header = Pal.White,
        onHeader = Pal.GText,
        onHeaderSoft = Pal.GMuted,
        darkHeaderIcons = true,
        card = Pal.GGrey,
        label = Pal.GTextSoft,
        field = Pal.White,
        fieldBorder = Pal.GLine,
        accent = Pal.GBlue,
        tint = Pal.GBlueTint,
        tintText = Pal.GBlueDeep,
        formTitle = "Google Pay payment",
        txnLabel = "UPI transaction ID",
    )
}

@Composable
fun PayLogTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Pal.Ink,
            onPrimary = Pal.White,
            background = Pal.Bg,
            onBackground = Pal.Ink,
            surface = Pal.White,
            onSurface = Pal.Ink,
            error = Pal.Error,
        ),
        content = content,
    )
}
