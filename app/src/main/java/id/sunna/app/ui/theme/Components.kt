package id.sunna.app.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.LocalContentColor
import id.sunna.app.R
import java.time.LocalDate

val PanelShape = RoundedCornerShape(20.dp)

/** The dark monochrome mosque photos (see assets/SOURCES.txt). */
val HeroPhotos = listOf(
    R.drawable.hero_kaaba_corner,
    R.drawable.hero_nabawi_umbrella,
    R.drawable.hero_kaaba_arch,
    R.drawable.hero_haram_night,
    R.drawable.hero_nabawi_dome,
)

/** One photo per day, so the home screen changes along with the ayah. */
@DrawableRes
fun heroFor(date: LocalDate): Int = HeroPhotos[Math.floorMod(date.toEpochDay(), HeroPhotos.size.toLong()).toInt()]

/** Flat panel with a hairline border, like the reference: no shadow, no gradient. */
@Composable
fun Panel(modifier: Modifier = Modifier, padding: Dp = 22.dp, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = PanelShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(padding), content = content)
    }
}

/**
 * Photo card with a dark scrim at the bottom. Text on it is always light,
 * because the photos are dark in both app themes.
 */
@Composable
fun PhotoCard(
    @DrawableRes photo: Int,
    modifier: Modifier = Modifier,
    height: Dp = 420.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(PanelShape)
            .background(Ink),
    ) {
        Image(
            painterResource(photo),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Ink.copy(alpha = 0.92f))),
        )
        CompositionLocalProvider(LocalContentColor provides Paper) {
            Box(Modifier.fillMaxSize().padding(22.dp), content = content)
        }
    }
}

/** Small wide-tracked uppercase label. */
@Composable
fun Label(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = color, modifier = modifier)
}
