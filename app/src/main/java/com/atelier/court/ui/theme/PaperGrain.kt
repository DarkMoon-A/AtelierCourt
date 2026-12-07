package com.atelier.court.ui.theme

fun clampPaperGrainAlpha(alpha: Float): Float =
    if (alpha.isNaN()) 0f else alpha.coerceIn(0f, 0.025f)
