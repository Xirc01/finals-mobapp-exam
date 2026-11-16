package compose.project.tutorapp.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

private val SkyBlue = Color(0xFF3C9BE8)
private val DeepBlue = Color(0xFF1269AF)
private val PaleBlue = Color(0xFFEAF6FF)
private val SoftBlue = Color(0xFFD7EEFF)
private val Ink = Color(0xFF18324A)
private val MutedInk = Color(0xFF597287)

val LightColorScheme = lightColorScheme(
    primary = SkyBlue,
    onPrimary = Color.White,
    primaryContainer = SoftBlue,
    onPrimaryContainer = DeepBlue,
    secondary = DeepBlue,
    onSecondary = Color.White,
    secondaryContainer = PaleBlue,
    onSecondaryContainer = Ink,
    background = Color.White,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = PaleBlue,
    onSurfaceVariant = MutedInk,
    outline = Color(0xFFB9D7EA),
    error = Color(0xFFB42318)
)

val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF8BCBFF),
    onPrimary = Color(0xFF003354),
    primaryContainer = Color(0xFF064B78),
    onPrimaryContainer = Color(0xFFD5EEFF),
    secondary = Color(0xFFB4D9F5),
    onSecondary = Color(0xFF173247),
    secondaryContainer = Color(0xFF203F56),
    onSecondaryContainer = Color(0xFFD3E8F8),
    background = Color(0xFF0D1B27),
    onBackground = Color(0xFFE3F1FA),
    surface = Color(0xFF142633),
    onSurface = Color(0xFFE3F1FA),
    surfaceVariant = Color(0xFF203A4E),
    onSurfaceVariant = Color(0xFFB8D0E0),
    outline = Color(0xFF526D80),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)
