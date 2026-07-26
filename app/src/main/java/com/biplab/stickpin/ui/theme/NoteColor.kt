package com.biplab.stickpin.ui.theme

import androidx.compose.ui.graphics.Color

/** User-selectable sticky note background colors, persisted by [name] in Room. */
enum class NoteColor(val light: Color, val dark: Color, val onLight: Color, val onDark: Color) {
    YELLOW(NoteYellow, Color(0xFF5C5427), Color(0xFF3D3814), Color(0xFFFFF9C4)),
    GREEN(NoteGreen, Color(0xFF2E4B31), Color(0xFF1B331D), Color(0xFFC8E6C9)),
    PINK(NotePink, Color(0xFF5C2B3B), Color(0xFF3D1826), Color(0xFFF8BBD9)),
    BLUE(NoteBlue, Color(0xFF223A5C), Color(0xFF10233D), Color(0xFFBBDEFB)),
    PURPLE(NotePurple, Color(0xFF442C55), Color(0xFF2C1A3D), Color(0xFFE1BEE7)),
    GRAY(NoteGray, Color(0xFF3A3A3A), Color(0xFF212121), Color(0xFFEEEEEE)),
    CHARCOAL(NoteCharcoal, Color(0xFF1B1B1B), Color(0xFFEEEEEE), Color(0xFFCFCFCF)),
    ;

    /** Card background for the current theme. */
    fun background(darkTheme: Boolean): Color = if (darkTheme) dark else light

    /** Readable text/icon color on top of [background]. */
    fun onBackground(darkTheme: Boolean): Color = if (darkTheme) onDark else onLight

    companion object {
        val Default = YELLOW
    }
}
