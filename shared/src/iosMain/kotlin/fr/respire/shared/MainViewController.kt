package fr.respire.shared

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.ComposeUIViewController
import kotlin.time.TimeSource
import kotlinx.coroutines.delay
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UIViewController

private const val PREF_IOS_HAPTICS = "respire_ios_haptic_guidance"

private fun readIosHapticsEnabled(): Boolean {
    val defaults = NSUserDefaults.standardUserDefaults
    return if (defaults.objectForKey(PREF_IOS_HAPTICS) == null) {
        true
    } else {
        defaults.boolForKey(PREF_IOS_HAPTICS)
    }
}

private fun saveIosHapticsEnabled(enabled: Boolean) {
    NSUserDefaults.standardUserDefaults.setBool(enabled, forKey = PREF_IOS_HAPTICS)
}

private fun phaseLabelFr(phase: BreathingGuide.Phase): String = when (phase) {
    BreathingGuide.Phase.INHALE -> "Inspirer"
    BreathingGuide.Phase.HOLD -> "Retenir"
    BreathingGuide.Phase.EXHALE -> "Expirer"
}

/** Point d'entrée iOS de Respire (guidage respiratoire multimodal et rappel local ; pas d'interception d'applis tant que l'entitlement Screen Time n'est pas accordé). */
@OptIn(ExperimentalLayoutApi::class)
fun MainViewController(): UIViewController = ComposeUIViewController {
    val dark = isSystemInDarkTheme()
    val bgColor = if (dark) Color(0xFF0E1612) else Color(0xFFEDEEE6)
    val chipColor = if (dark) Color(0xFF1A2821) else Color(0xFFE1E4D9)
    val activeTint = if (dark) Color(0xFF213B2E) else Color(0xFFDCE6DC)
    val activeBorder = if (dark) Color(0xFF9AC2AE) else Color(0xFF3A584B)
    val inactiveBorder = if (dark) Color(0xFF33473C) else Color(0xFFC5CCC0)
    val titleColor = if (dark) Color(0xFFE6EFEA) else Color(0xFF26332C)
    val subColor = if (dark) Color(0xFFA9C3B5) else Color(0xFF3A584B)
    val mutedColor = if (dark) Color(0xFF8FA89B) else Color(0xFF4F6258)
    val circleColor = if (dark) Color(0xFF2D6349) else Color(0xFF2F694D)
    val barFill = if (dark) Color(0xFF7CB89A) else Color(0xFF3A584B)
    val warnColor = if (dark) Color(0xFFE5A98A) else Color(0xFF8A4A2B)

    var elapsedMs by remember { mutableLongStateOf(0L) }
    var reduceMotion by remember { mutableStateOf(UIAccessibilityIsReduceMotionEnabled()) }
    var hapticsEnabled by remember { mutableStateOf(readIosHapticsEnabled()) }
    var reminderState by remember { mutableStateOf(ReminderStateLogic.initial(IosBreathingReminder.isEnabled())) }

    val softHaptic = remember { UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleSoft) }
    val lightHaptic = remember { UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleLight) }

    LaunchedEffect(Unit) {
        val origin = TimeSource.Monotonic.markNow()
        while (true) {
            reduceMotion = UIAccessibilityIsReduceMotionEnabled()
            delay(BreathingGuide.tickIntervalMs(reduceMotion))
            elapsedMs = origin.elapsedNow().inWholeMilliseconds
        }
    }

    val state = BreathingGuide.stateAt(elapsedMs)
    val scale = BreathingGuide.discScaleAt(
        elapsedMs = elapsedMs,
        reduceMotion = reduceMotion,
        minScale = 0.72f,
        maxScale = 1.0f,
        staticScale = 0.88f,
    )

    var previousPhase by remember { mutableStateOf<BreathingGuide.Phase?>(null) }
    LaunchedEffect(state.phase, hapticsEnabled) {
        val cue = BreathingGuide.hapticCueForTransition(
            previous = previousPhase,
            current = state.phase,
            enabled = hapticsEnabled,
        )
        previousPhase = state.phase
        when (cue) {
            BreathingGuide.HapticCue.INHALE_START,
            BreathingGuide.HapticCue.HOLD_START -> {
                softHaptic.prepare()
                softHaptic.impactOccurred()
            }
            BreathingGuide.HapticCue.EXHALE_START -> {
                lightHaptic.prepare()
                lightHaptic.impactOccurred()
            }
            BreathingGuide.HapticCue.NONE -> Unit
        }
    }

    val activePhaseText = phaseLabelFr(state.phase)
    val progressFraction = if (reduceMotion) state.steppedPhaseProgress else state.phaseProgress

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = bgColor) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "Respire",
                    modifier = Modifier.semantics { heading() },
                    color = titleColor,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(28.dp))
                Box(
                    modifier = Modifier.size(180.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(scale)
                            .background(circleColor, CircleShape),
                    )
                    Text(
                        text = "${state.phaseSecondsRemaining} s",
                        modifier = Modifier.clearAndSetSemantics { },
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.height(22.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = activePhaseText,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        color = titleColor,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "· ${state.phaseSecondsRemaining} s",
                        color = subColor,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .widthIn(max = 260.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(chipColor)
                        .clearAndSetSemantics {
                            contentDescription =
                                "Étape ${state.activeStepIndex + 1} sur ${state.totalSteps} : $activePhaseText, ${state.phaseSecondsRemaining} s"
                        },
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                            .clip(RoundedCornerShape(50))
                            .background(barFill),
                    )
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    modifier = Modifier.clearAndSetSemantics { },
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        BreathingGuide.Phase.INHALE,
                        BreathingGuide.Phase.HOLD,
                        BreathingGuide.Phase.EXHALE,
                    ).forEach { step ->
                        val isActive = step == state.phase
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (isActive) activeTint else chipColor)
                                .border(
                                    BorderStroke(if (isActive) 1.5.dp else 1.dp, if (isActive) activeBorder else inactiveBorder),
                                    RoundedCornerShape(50),
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = phaseLabelFr(step),
                                color = if (isActive) titleColor else mutedColor,
                                fontSize = 13.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (reduceMotion) {
                        "Animations réduites : suis les étapes inspirer, retenir, expirer."
                    } else {
                        "Cadence 4 s / 1 s / 5 s : inspirer, retenir, expirer."
                    },
                    color = mutedColor,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                OutlinedButton(
                    onClick = {
                        val next = !hapticsEnabled
                        hapticsEnabled = next
                        saveIosHapticsEnabled(next)
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        text = if (hapticsEnabled) "Repère tactile : activé" else "Repère tactile : désactivé",
                        color = titleColor,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    modifier = Modifier.heightIn(min = 48.dp),
                    onClick = {
                        val requested = reminderState != ReminderState.ENABLED
                        IosBreathingReminder.setEnabled(requested) { granted ->
                            reminderState = ReminderStateLogic.afterToggle(requested, granted)
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        text = if (reminderState == ReminderState.ENABLED) {
                            "Rappel quotidien 18 h : activé"
                        } else {
                            "Activer le rappel quotidien (18 h)"
                        },
                        color = titleColor,
                        textAlign = TextAlign.Center,
                    )
                }
                if (reminderState == ReminderState.PERMISSION_DENIED) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Les notifications sont désactivées pour Respire. Autorise-les dans Réglages > Respire pour activer le rappel quotidien.",
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        color = warnColor,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Sur iPhone : cohérence guidée et rappel local. Le blocage d'applications s'appuiera sur l'API Screen Time d'Apple dès réception de l'entitlement Family Controls.",
                    color = mutedColor,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
