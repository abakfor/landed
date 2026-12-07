package landed.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * The colours, named for what they are for.
 *
 * Paper and ink rather than a dark console: this is an app someone opens in a queue at a council
 * office. The one saturated colour is the accent, so that the thing to tap is never in doubt.
 */
object Palette {
    val Ground = Color(0xFFF5F4EF)
    val Card = Color(0xFFFFFFFF)
    val Line = Color(0xFFE7E4DA)
    val Rail = Color(0xFFE2E0D8)

    val Ink = Color(0xFF16181D)
    val Muted = Color(0xFF5B5F6B)

    val Accent = Color(0xFF5B3DF5)
    val AccentDeep = Color(0xFF3F25C9)
    val Ticked = Color(0xFF0F766E)

    val LateBack = Color(0xFFFEE4E2)
    val LateInk = Color(0xFF7A1A12)
    val SoonBack = Color(0xFFFDE8D6)
    val SoonInk = Color(0xFF7A3300)
    val CalmBack = Color(0xFFECEAE3)
    val CalmInk = Color(0xFF3E4250)
    val TickedBack = Color(0xFFD9EFEC)
    val TickedInk = Color(0xFF0B3B37)

    val Insight = Color(0xFFDDF2EF)
    val InsightInk = Color(0xFF0B3B37)
    val Locked = Color(0xFFECEAE3)
}

/** One type scale, used everywhere, so nothing is styled twice. */
object Type {
    val Display = TextStyle(fontSize = 32.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold, color = Palette.Ink)
    val Heading = TextStyle(fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, color = Palette.Ink)
    val Section = TextStyle(fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = Palette.Ink)
    val Strong = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink)
    val Body = TextStyle(fontSize = 15.sp, lineHeight = 21.sp, color = Palette.Ink)
    val Small = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, color = Palette.Muted)
    val Pill = TextStyle(fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold)
    val Eyebrow = TextStyle(fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, color = Palette.Muted)
}

@Composable
fun LandedTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Palette.Accent,
            onPrimary = Color.White,
            background = Palette.Ground,
            onBackground = Palette.Ink,
            surface = Palette.Card,
            onSurface = Palette.Ink,
        ),
        content = content,
    )
}
