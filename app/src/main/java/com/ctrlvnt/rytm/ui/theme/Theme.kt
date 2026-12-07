package com.ctrlvnt.rytm.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val RedPrimary = Color(0xFFBF0404)
val RedDark = Color(0xFF8C0303)
val DarkBackground = Color(0xFF121212)
val DarkGrey = Color(0xFF2F2F2F)
val LightGrey = Color(0xFF9D9D9D)
val TextLight = Color(0xFFF2F2F2)
val TextDark = Color(0xFF080F26)

private val DarkColorScheme = darkColorScheme(
    primary = RedPrimary,
    secondary = RedDark,
    background = DarkBackground,
    surface = DarkGrey,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = TextLight,
    onSurface = TextLight
)

private val LightColorScheme = lightColorScheme(
    primary = RedPrimary,
    secondary = RedDark,
    background = DarkBackground,
    surface = DarkGrey,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = TextLight,
    onSurface = TextLight
)

@Composable
fun RYTMTheme(
    darkTheme: Boolean = true, // App uses dark theme default
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colors,
        content = content
    )
}
