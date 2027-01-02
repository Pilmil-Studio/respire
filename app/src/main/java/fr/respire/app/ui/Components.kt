package fr.respire.app.ui

import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import fr.respire.shared.BreathingGuide
import fr.respire.shared.CoherenceTiming
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Trois disques concentriques guidés par la cadence respiratoire (inspirer / retenir / expirer),
 * légèrement décalés. Quand [elapsedMs] est fourni, les disques partagent exactement la même
 * horloge que le guidage textuel et haptique ; en mode [reduceMotion], ils restent immobiles.
 */
@Composable
fun BreathingCircles(
    modifier: Modifier = Modifier,
    elapsedMs: Long? = null,
    clockRunning: Boolean = true,
    pattern: BreathingGuide.Pattern = BreathingGuide.Pattern.COHERENCE,
    reduceMotion: Boolean = rememberSystemReduceMotion(),
    content: @Composable BoxScope.() -> Unit,
) {
    val s1: Float
    val s2: Float
    val s3: Float

    if (reduceMotion) {
        s1 = BreathingGuide.discScaleAt(0L, 0L, pattern, reduceMotion = true)
        s2 = s1
        s3 = s1
    } else if (elapsedMs != null) {
        var frameDeltaMs by remember(elapsedMs, clockRunning) { mutableLongStateOf(0L) }
        if (clockRunning) {
            LaunchedEffect(elapsedMs, clockRunning, pattern, reduceMotion) {
                var startFrameMs = -1L
                while (true) {
                    withFrameMillis { now ->
                        if (startFrameMs < 0L) startFrameMs = now
                        frameDeltaMs = (now - startFrameMs).coerceAtLeast(0L)
                    }
                }
            }
        }
        val smoothMs = fr.respire.app.PauseClock.interpolateBreathElapsedMs(
            anchorElapsedMs = elapsedMs,
            frameDeltaMs = frameDeltaMs,
            clockRunning = clockRunning,
        )
        s1 = BreathingGuide.discScaleAt(smoothMs, 0L, pattern, reduceMotion = false)
        s2 = BreathingGuide.discScaleAt(smoothMs, 400L, pattern, reduceMotion = false)
        s3 = BreathingGuide.discScaleAt(smoothMs, 800L, pattern, reduceMotion = false)
    } else {
        val transition = rememberInfiniteTransition(label = "respiration")
        val a1 by transition.breath(0)
        val a2 by transition.breath(400)
        val a3 by transition.breath(800)
        s1 = a1
        s2 = a2
        s3 = a3
    }

    Box(modifier, contentAlignment = Alignment.Center) {
        Disc(1f, s1, Calme.Ring1)
        Disc(0.714f, s2, Calme.Ring2)
        Disc(0.4f, s3, Calme.Ring3)
        content()
    }
}

@Composable
internal fun rememberSystemReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        } catch (_: Throwable) {
            false
        }
    }
}

@Composable
private fun InfiniteTransition.breath(offsetMs: Int) = animateFloat(
    initialValue = 0.62f,
    targetValue = 0.62f,
    animationSpec = infiniteRepeatable(
        animation = keyframes {
            durationMillis = CoherenceTiming.CYCLE_MS.toInt()
            0.62f at 0 using FastOutSlowInEasing
            1f at CoherenceTiming.INHALE_MS.toInt() using FastOutSlowInEasing
            0.62f at CoherenceTiming.CYCLE_MS.toInt()
        },
        repeatMode = RepeatMode.Restart,
        initialStartOffset = StartOffset(offsetMs),
    ),
    label = "cercle$offsetMs",
)

@Composable
private fun BoxScope.Disc(fraction: Float, scale: Float, color: Color) {
    Box(
        Modifier
            .align(Alignment.Center)
            .fillMaxSize(fraction)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .background(color, CircleShape)
    )
}

@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 56.dp,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = height),
        shape = RoundedCornerShape(4.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Calme.Sage,
            contentColor = Color.White,
            disabledContainerColor = Calme.Chip,
            disabledContentColor = Calme.Muted,
        ),
    ) {
        Text(text, fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 17.sp)
    }
}

@Composable
fun CalmeCard(
    modifier: Modifier = Modifier,
    radius: Dp = 4.dp,
    padding: Dp = 22.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(radius))
            .background(Calme.Card)
            .padding(padding),
        content = content,
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier
            .padding(start = 4.dp, top = 8.dp, bottom = 8.dp)
            .semantics { heading() },
        fontFamily = Nunito,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        color = Calme.Ink,
    )
}

object RespireIcons {
    val Apps: ImageVector by lazy {
        stroke(
            "Apps",
            "M4 4h6v6H4z", "M14 4h6v6h-6z", "M4 14h6v6H4z", "M14 14h6v6h-6z",
        )
    }
    val Chart: ImageVector by lazy {
        stroke("Chart", "M5 20V10", "M12 20V4", "M19 20v-7")
    }
    val Settings: ImageVector by lazy {
        stroke(
            "Settings",
            "M4 21v-7", "M4 10V3", "M12 21v-9", "M12 8V3", "M20 21v-5", "M20 12V3",
            "M1 14h6", "M9 8h6", "M17 16h6",
        )
    }

    private fun stroke(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            paths.forEach { d ->
                addPath(
                    pathData = PathParser().parsePathString(d).toNodes(),
                    fill = null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
}
