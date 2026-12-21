package com.spamcheck.app

import android.content.Context
import android.graphics.drawable.GradientDrawable

internal object Palette {
    val INK = 0xFF12233D.toInt()
    val MUTED = 0xFF5B6B82.toInt()
    val LINE = 0xFFDBE2EC.toInt()
    val PAGE = 0xFFF2F5F9.toInt()
    val CARD = 0xFFFFFFFF.toInt()
    val WHITE = 0xFFFFFFFF.toInt()
    val HEADER_SUB = 0xFFB9C6D8.toInt()
    val SPAM = 0xFFC8102E.toInt()
    val SPAM_BG = 0xFFFDECEE.toInt()
    val SAFE = 0xFF0E7C4A.toInt()
    val SAFE_BG = 0xFFE8F5EE.toInt()
    val CAUTION = 0xFFA65A06.toInt()
    val CAUTION_BG = 0xFFFDF3E4.toInt()
    val NEUTRAL_BG = 0xFFEEF2F7.toInt()
    val LOGO_BG = 0xFF1F3A63.toInt()
    val SPAM_LINE = 0xFFF3B5BF.toInt()
    val SPAM_CARD = 0xFFFFFAFA.toInt()
    val HINT = 0xFF8A97AA.toInt()
    val BODY = 0xFF33435A.toInt()
}

internal fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

internal fun Context.rounded(fill: Int, radiusDp: Int, strokeColor: Int? = null, strokeDp: Int = 1): GradientDrawable =
    GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radiusDp).toFloat()
        if (strokeColor != null) setStroke(dp(strokeDp), strokeColor)
    }

internal fun circle(fill: Int): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(fill)
    }
