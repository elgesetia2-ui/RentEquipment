package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val RentTapLightColorScheme = lightColorScheme(
  primary = BurgundyPrimary,
  onPrimary = Color.White,
  primaryContainer = BurgundyLight,
  onPrimaryContainer = BurgundyPrimary,
  secondary = BadgeProGreen,
  onSecondary = Color.White,
  secondaryContainer = Color(0xFFE8F5E9),
  onSecondaryContainer = Color(0xFF1B5E20),
  tertiary = BadgeWarningAmber,
  onTertiary = Color.White,
  background = SurfaceWhite,
  onBackground = TextPrimary,
  surface = SurfaceWhite,
  onSurface = TextPrimary,
  surfaceVariant = BackgroundOffWhite,
  onSurfaceVariant = TextSecondary,
  outline = CardBorderLight,
  outlineVariant = DividerLight,
  error = DestructiveRed,
  onError = Color.White
)

private val RentTapShapes = Shapes(
  small = RoundedCornerShape(8.dp),
  medium = RoundedCornerShape(10.dp),
  large = RoundedCornerShape(14.dp),
  extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun RentTapTheme(
  content: @Composable () -> Unit
) {
  MaterialTheme(
    colorScheme = RentTapLightColorScheme,
    typography = Typography,
    shapes = RentTapShapes,
    content = content
  )
}
