package id.sunna.app.ui.theme

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle

/** iOS-like springs: quick, a touch of bounce, no overshoot drama. */
object Motion {
    fun <T> soft() = spring<T>(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
    fun <T> snappy() = spring<T>(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium)
    val ease = FastOutSlowInEasing
}

/**
 * Shrinks a little while pressed and springs back on release, like iOS buttons and cards.
 * Pass the same [interaction] to the clickable so the press is tracked.
 */
fun Modifier.pressScale(interaction: MutableInteractionSource, pressed: Float = 0.97f): Modifier = composed {
    val isPressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) pressed else 1f, Motion.snappy(), label = "press")
    graphicsLayer { scaleX = scale; scaleY = scale }
}

/** Fades and lifts content in once, after [delayMs], for staggered entrances. */
fun Modifier.enter(delayMs: Int = 0): Modifier = composed {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(520, delayMs, Motion.ease)) }
    graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 24f * density
    }
}

/**
 * Text whose characters roll vertically when they change, like the iOS timer.
 * Only the characters that differ animate; a bigger number rolls up, a smaller one rolls down.
 */
@Composable
fun RollingText(text: String, style: TextStyle, modifier: Modifier = Modifier) {
    Row(modifier) {
        text.forEachIndexed { i, ch ->
            AnimatedContent(
                targetState = ch,
                transitionSpec = {
                    val up = targetState > initialState || (initialState == '9' && targetState == '0')
                    val dir = if (up) 1 else -1
                    (slideInVertically(Motion.soft()) { h -> h * dir / 2 } + fadeIn(tween(180)))
                        .togetherWith(slideOutVertically(Motion.soft()) { h -> -h * dir / 2 } + fadeOut(tween(140)))
                },
                label = "roll$i",
            ) { c -> Text(c.toString(), style = style) }
        }
    }
}
