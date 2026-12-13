package dev.aetheria.ui
import dev.aetheria.ui.effects.touchPhysics

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.aetheria.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * One star of the welcome sky: fixed position, size and base brightness,
 * plus its own twinkle phase and speed and its slow wander (a small
 * bounded drift, so it never leaves its place). Speeds are whole numbers
 * so the motion is continuous when the sky clock wraps around.
 */
private data class WelcomeStar(
    val x: Float,
    val y: Float,
    val radius: Float,
    val alpha: Float,
    val phase: Float,
    val speed: Float,
    val wanderAmp: Float,
    val wanderSpeed: Float,
    val wanderPhase: Float,
)

/**
 * The welcome: three full screens shown once — on a new install and on
 * the first open after updating — before the app itself.
 *
 * Page 1 states the world as it is (paid apps that live off your data),
 * page 2 says what Aetheria is instead (free, open source, private),
 * page 3 welcomes the user in. The design follows the Endel onboarding
 * the user pointed at: a dark full screen, a centred image, a big
 * headline, one supporting line and a single button at the bottom.
 * The image here is the app's own: the eclipse crown logo on a starry
 * black sky — no character, no cute illustration, in line with the
 * rest of the app.
 *
 * The sky is alive, like the rest of the app: the stars twinkle slowly
 * each on its own phase, a few drift almost imperceptibly, and the
 * crown's glow breathes gently. Everything is slow and sober — one sky
 * clock (9 s a turn) drives it all, and only the Canvas and the glow
 * layer move, so nothing else recomposes. No rain or clouds: there is
 * no weather data on first launch, before a place is chosen. Page
 * changes slide and fade in about 300 ms.
 *
 * The logo and the title stay exactly like page 1 on all three
 * pages — the plain white eclipse crown and white text. A warm
 * red-orange-yellow animation on the logo and the title was tried
 * and removed: the user did not like it. (It also had a bug: the
 * tint replaced the black disc with a solid coloured disc, because
 * ColorFilter.tint is SrcIn — it recolours every opaque pixel, not
 * just the white ring. A multiply tint would need BlendMode.Modulate.)
 *
 * The screen is black in both themes (like the launch splash), so the
 * text and the button use fixed colours instead of the theme: white
 * text and a white button with black text, readable on black whatever
 * the theme is.
 */
@Composable
fun WelcomeScreen(onFinish: () -> Unit) {
    // rememberSaveable: rotating mid-welcome reset the user to page 1.
    var page by rememberSaveable { mutableIntStateOf(0) }
    // The starfield is drawn once from a fixed seed, so the stars never
    // jump around between recompositions or pages.
    val stars = remember {
        val random = Random(20261208L)
        List(90) {
            WelcomeStar(
                x = random.nextFloat(),
                y = random.nextFloat(),
                radius = 0.8f + random.nextFloat() * 1.8f,
                alpha = 0.25f + random.nextFloat() * 0.65f,
                phase = random.nextFloat() * (2 * PI).toFloat(),
                speed = if (random.nextBoolean()) 1f else 2f,
                wanderAmp = if (random.nextFloat() < 0.25f) 0.01f + random.nextFloat() * 0.02f else 0f,
                wanderSpeed = if (random.nextBoolean()) 1f else 2f,
                wanderPhase = random.nextFloat() * (2 * PI).toFloat(),
            )
        }
    }
    // The sky clock: 0..2π over 9 s, restarting. Every motion below is
    // a sine or cosine of it (whole-number speeds only), so the restart
    // is seamless — sin(2π + φ) is sin(φ).
    val time by rememberInfiniteTransition(label = "welcome-sky").animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable<Float>(
            animation = tween<Float>(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "welcome-time",
    )
    // Text sizes, 15% / 20% smaller than the preview: the title is
    // headlineSmall (24 sp) at 85% — about 20 sp — and the body is
    // bodyLarge (16 sp) at 80% — about 13 sp.
    val titleStyle = MaterialTheme.typography.headlineSmall.copy(
        fontSize = MaterialTheme.typography.headlineSmall.fontSize * 0.85f,
    )
    val bodyStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = MaterialTheme.typography.bodyLarge.fontSize * 0.80f,
    )
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Canvas(Modifier.fillMaxSize()) {
            stars.forEach { star ->
                // Twinkle: slow, each star on its own phase. Wander: a
                // gentle bounded drift, 0 at both ends of the turn.
                val wander = (1f - cos(time * star.wanderSpeed + star.wanderPhase)) / 2f
                val alpha = star.alpha * (0.55f + 0.45f * sin(time * star.speed + star.phase))
                drawCircle(
                    Color.White.copy(alpha = alpha),
                    radius = star.radius,
                    center = Offset(
                        (star.x + star.wanderAmp * wander) * size.width,
                        (star.y + star.wanderAmp * wander * 0.6f) * size.height,
                    ),
                )
            }
        }
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            // The eclipse crown, large and centred, with a white glow
            // behind it that breathes slowly. The logo is transparent,
            // so it floats on the starry sky with no square behind it.
            // The crown and the glow are plain white on every page,
            // like page 1.
            val glowColors = listOf(Color.White.copy(alpha = 0.35f), Color.Transparent)
            Box(Modifier.size(300.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.fillMaxSize()
                        .graphicsLayer { alpha = 0.5f + 0.3f * sin(time * 0.5f) }
                        .background(
                            Brush.radialGradient(glowColors),
                            shape = CircleShape,
                        ),
                )
                Image(
                    painterResource(R.drawable.aetheria_logo),
                    contentDescription = null,
                    modifier = Modifier.size(220.dp),
                )
            }
            Spacer(Modifier.height(48.dp))
            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(300)) + slideInHorizontally(animationSpec = tween(300)) { it / 4 }) togetherWith
                        (fadeOut(animationSpec = tween(300)) + slideOutHorizontally(animationSpec = tween(300)) { -it / 4 })
                },
                label = "welcome-page",
            ) { current ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        stringResource(
                            when (current) {
                                0 -> R.string.welcome_page1_title
                                1 -> R.string.welcome_page2_title
                                else -> R.string.welcome_page3_title
                            },
                        ),
                        style = titleStyle,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        stringResource(
                            when (current) {
                                0 -> R.string.welcome_page1_body
                                1 -> R.string.welcome_page2_body
                                else -> R.string.welcome_page3_body
                            },
                        ),
                        style = bodyStyle,
                        color = Color.White.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = { if (page < 2) page++ else onFinish() },
                modifier = Modifier.height(48.dp).touchPhysics(),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 32.dp, vertical = 12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black,
                ),
            ) {
                Text(
                    stringResource(if (page < 2) R.string.welcome_continue else R.string.welcome_start),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
