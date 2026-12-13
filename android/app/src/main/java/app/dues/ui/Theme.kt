package app.dues.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Design tokens. Mirrored in the iOS `Theme.swift`; see `docs/design-system.md`. */
object Space {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
}

val radius = 16.dp

private val light = lightColorScheme(
    primary = Color(0xFF1F6F5C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF1F6F5C),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD5E8E2),
    onSecondaryContainer = Color(0xFF0E362C),
    background = Color(0xFFF4F4F6),
    surface = Color(0xFFF4F4F6),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFE9E9EC),
    onSurface = Color(0xFF1C1C1E),
    onSurfaceVariant = Color(0xFF66666B),
    error = Color(0xFFB3261E),
)

private val dark = darkColorScheme(
    primary = Color(0xFF5CC2A5),
    onPrimary = Color(0xFF08231C),
    primaryContainer = Color(0xFF174A3D),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF1D4A3F),
    onSecondaryContainer = Color(0xFFD5E8E2),
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    surfaceContainer = Color(0xFF1C1C1E),
    surfaceContainerHigh = Color(0xFF1C1C1E),
    surfaceContainerHighest = Color(0xFF2C2C2E),
    onSurface = Color(0xFFF2F2F7),
    onSurfaceVariant = Color(0xFF9E9EA4),
    error = Color(0xFFFF6B61),
)

private val corners = RoundedCornerShape(radius)

@Composable
fun DuesTheme(isDark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isDark) dark else light,
        shapes = Shapes(small = corners, medium = corners, large = corners),
        content = content,
    )
}
