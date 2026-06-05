package app.beacon.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val BeaconColors: ColorScheme = darkColorScheme(
    primary = Color(0xFF6DA8FF),
    onPrimary = Color(0xFF041225),
    primaryContainer = Color(0xFF11213D),
    onPrimaryContainer = Color(0xFFD8E7FF),
    secondary = Color(0xFF58D3FF),
    onSecondary = Color(0xFF04131A),
    secondaryContainer = Color(0xFF0B2433),
    onSecondaryContainer = Color(0xFFD4F5FF),
    tertiary = Color(0xFF2DD4BF),
    onTertiary = Color(0xFF031614),
    tertiaryContainer = Color(0xFF0A2522),
    onTertiaryContainer = Color(0xFFD7FFF8),
    background = Color(0xFF050816),
    onBackground = Color(0xFFEAF2FF),
    surface = Color(0xFF0B1020),
    onSurface = Color(0xFFEAF2FF),
    surfaceVariant = Color(0xFF121A31),
    onSurfaceVariant = Color(0xFFAAB8D6),
    error = Color(0xFFFF6B7A),
    onError = Color(0xFF23050B),
    errorContainer = Color(0xFF34111A),
    onErrorContainer = Color(0xFFFFD9DE),
    outline = Color(0xFF31405F),
    outlineVariant = Color(0xFF1C2844)
)

private val BeaconShapes = Shapes(
    extraSmall = RoundedCornerShape(14.dp),
    small = RoundedCornerShape(18.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

private val BeaconTypography = Typography(
    headlineSmall = TextStyle(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 19.sp),
    labelLarge = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)
)

@Composable
fun BeaconTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BeaconColors,
        typography = BeaconTypography,
        shapes = BeaconShapes,
        content = content
    )
}
