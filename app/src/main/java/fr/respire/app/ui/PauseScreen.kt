package fr.respire.app.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.respire.app.R
import fr.respire.shared.BreathingGuide

data class PauseUi(
    val appLabel: String,
    val appIcon: ImageBitmap?,
    val sessionEnd: Boolean,
    val blocked: Boolean,
    val opensToday: Int,
    val quota: Int,
    val usageMinutes: Long = 0L,
    val usageOpens: Int = 0,
    /** Bloqué par les heures à risque (et non par le quota du jour). */
    val riskBlocked: Boolean = false,
    val riskEnd: String = "",
    /** Ouvertures depuis le début de la plage en cours, ou null hors plage. */
    val riskOpens: Int? = null,
    val riskQuota: Int = 0,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PauseScreen(
    ui: PauseUi,
    remaining: Int,
    onClose: () -> Unit,
    onOpen: () -> Unit,
    breathElapsedMs: Long = 0L,
    clockRunning: Boolean = true,
    pattern: BreathingGuide.Pattern = BreathingGuide.Pattern.COHERENCE,
    reduceMotion: Boolean = rememberSystemReduceMotion(),
    hapticsEnabled: Boolean = true,
    onToggleHaptics: ((Boolean) -> Unit)? = null,
) {
    var selectedReason by rememberSaveable { mutableStateOf<Int?>(null) }
    val breath = BreathingGuide.stateAt(breathElapsedMs, pattern)
    val guidingActive = !ui.blocked && remaining > 0

    val view = LocalView.current
    var previousPhase by remember { mutableStateOf<BreathingGuide.Phase?>(null) }
    LaunchedEffect(breath.phase, hapticsEnabled, guidingActive) {
        if (!guidingActive) {
            previousPhase = null
            return@LaunchedEffect
        }
        val cue = BreathingGuide.hapticCueForTransition(
            previous = previousPhase,
            current = breath.phase,
            enabled = hapticsEnabled,
        )
        previousPhase = breath.phase
        when (cue) {
            BreathingGuide.HapticCue.INHALE_START ->
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            BreathingGuide.HapticCue.HOLD_START ->
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            BreathingGuide.HapticCue.EXHALE_START ->
                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
            BreathingGuide.HapticCue.NONE -> Unit
        }
    }

    // Les boutons d'action (« Fermer » / « Ouvrir ») restent ancrés en bas hors de la zone défilante :
    // même sur un petit écran (360×740 dp) ou à grande police, la sortie est toujours visible.
    Column(
        Modifier
            .fillMaxSize()
            .background(Calme.Ground)
            .systemBarsPadding(),
    ) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AppChip(ui.appLabel, ui.appIcon)

            Spacer(Modifier.height(14.dp))

            BreathingCircles(
                modifier = Modifier
                    .fillMaxWidth(0.56f)
                    .widthIn(max = 220.dp)
                    .aspectRatio(1f),
                elapsedMs = breathElapsedMs,
                clockRunning = clockRunning,
                pattern = pattern,
                reduceMotion = reduceMotion,
            ) {
                if (remaining > 0) {
                    val countdownCd = stringResource(R.string.fmt_seconds, remaining)
                    Text(
                        remaining.toString(),
                        modifier = Modifier.semantics { contentDescription = countdownCd },
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 48.sp,
                        color = Calme.Ink,
                    )
                }
            }

            if (guidingActive) {
                BreathingPhaseGuide(
                    state = breath,
                    pattern = pattern,
                    reduceMotion = reduceMotion,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                )
            }

            Text(
                text = when {
                    ui.riskBlocked -> stringResource(R.string.pause_hint_risk)
                    ui.blocked -> stringResource(R.string.pause_hint_blocked)
                    remaining > 0 && reduceMotion -> stringResource(R.string.pause_hint_breathe_static)
                    remaining > 0 -> stringResource(R.string.pause_hint_breathe)
                    else -> stringResource(R.string.pause_hint_ready)
                },
                modifier = Modifier.padding(top = 10.dp),
                fontFamily = PlusJakartaSans,
                fontSize = 15.sp,
                color = Calme.Muted,
                textAlign = TextAlign.Center,
            )

            if (onToggleHaptics != null && !ui.blocked) {
                val hapticsLabel = stringResource(
                    if (hapticsEnabled) R.string.pause_haptics_on else R.string.pause_haptics_off,
                )
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (hapticsEnabled) Calme.SageTint else Calme.Chip)
                        .border(
                            BorderStroke(
                                if (hapticsEnabled) 1.5.dp else 1.dp,
                                if (hapticsEnabled) Calme.SageDark else Calme.Divider,
                            ),
                            RoundedCornerShape(4.dp),
                        )
                        .toggleable(
                            value = hapticsEnabled,
                            role = Role.Switch,
                            onValueChange = onToggleHaptics,
                        )
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = hapticsLabel,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = if (hapticsEnabled) Calme.SageDark else Calme.InkSoft,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Text(
                text = when {
                    ui.riskBlocked -> stringResource(R.string.pause_title_risk, ui.riskEnd)
                    ui.blocked -> stringResource(R.string.pause_title_blocked)
                    ui.sessionEnd -> stringResource(R.string.pause_title_session)
                    else -> stringResource(R.string.pause_title_open)
                },
                modifier = Modifier
                    .padding(top = 16.dp)
                    .semantics { heading() },
                fontFamily = Fraunces,
                fontWeight = FontWeight.SemiBold,
                fontSize = 26.sp,
                lineHeight = 32.sp,
                color = Calme.Ink,
                textAlign = TextAlign.Center,
            )

            if (ui.sessionEnd && ui.usageOpens > 0) {
                Text(
                    text = pluralStringResource(R.plurals.pause_usage, ui.usageOpens, ui.usageMinutes, ui.usageOpens),
                    modifier = Modifier.padding(top = 8.dp),
                    fontFamily = Nunito,
                    fontSize = 15.sp,
                    color = Calme.Ink,
                    textAlign = TextAlign.Center,
                )
            }

            Text(
                text = if (ui.riskOpens != null) {
                    stringResource(R.string.pause_opens_risk, ui.riskOpens, ui.riskQuota)
                } else if (ui.quota > 0) {
                    stringResource(R.string.pause_opens_quota, ui.opensToday, ui.quota)
                } else {
                    stringResource(R.string.pause_opens, ui.opensToday)
                },
                modifier = Modifier.padding(top = 8.dp),
                fontFamily = Nunito,
                fontSize = 15.sp,
                color = Calme.Muted,
                textAlign = TextAlign.Center,
            )

            if (!ui.blocked && !ui.sessionEnd) {
                val reasons = listOf(
                    R.string.pause_reason_msg,
                    R.string.pause_reason_lookup,
                    R.string.pause_reason_habit,
                )
                // FlowRow et non Row : trois pastilles ne tiennent pas toujours sur une ligne (écran étroit, police agrandie).
                FlowRow(
                    Modifier.padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    reasons.forEachIndexed { idx, resId ->
                        val chosen = selectedReason == idx
                        Box(
                            Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (chosen) Calme.SageTint else Calme.Chip)
                                .selectable(
                                    selected = chosen,
                                    role = Role.RadioButton,
                                    onClick = { selectedReason = if (chosen) null else idx },
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                stringResource(resId),
                                fontFamily = Nunito,
                                fontWeight = if (chosen) FontWeight.Bold else FontWeight.SemiBold,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                                color = if (chosen) Calme.SageDark else Calme.InkSoft,
                            )
                        }
                    }
                }
            }
        }

        Column(
            Modifier
                .fillMaxWidth()
                .background(Calme.Ground)
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PillButton(stringResource(R.string.pause_close), onClick = onClose)

            if (!ui.blocked) {
                val verb = stringResource(if (ui.sessionEnd) R.string.pause_continue else R.string.pause_open)
                TextButton(
                    onClick = onOpen,
                    enabled = remaining == 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .heightIn(min = 48.dp),
                ) {
                    Text(
                        if (remaining > 0) stringResource(R.string.pause_wait, verb, remaining) else verb,
                        fontFamily = Nunito,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                        color = if (remaining == 0) Calme.SageDark else Calme.Muted,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BreathingPhaseGuide(
    state: BreathingGuide.State,
    pattern: BreathingGuide.Pattern,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val activeLabel = phaseLabel(state.phase)
    val secondsLabel = stringResource(R.string.fmt_seconds, state.phaseSecondsRemaining)
    val progressFraction = if (reduceMotion) state.steppedPhaseProgress else state.phaseProgress

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Seul le nom de phase porte liveRegion = Polite : TalkBack annonce chaque changement
        // de phase une seule fois, sans répéter toutes les secondes.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = activeLabel,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                color = Calme.Ink,
            )
            Text(
                text = "· $secondsLabel",
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                color = Calme.SageDark,
            )
        }

        // Progression calme (lisse en mode normal, par paliers d'une seconde en reduceMotion).
        // Masquée à TalkBack car phase et secondes sont déjà lues juste au-dessus.
        Box(
            modifier = Modifier
                .padding(top = 8.dp)
                .fillMaxWidth(0.72f)
                .widthIn(max = 260.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Calme.Chip)
                .clearAndSetSemantics { },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                    .clip(RoundedCornerShape(4.dp))
                    .background(Calme.Sage),
            )
        }

        // Frise des étapes construite depuis le rythme actif, lisible sans couleur ni animation.
        FlowRow(
            modifier = Modifier
                .padding(top = 8.dp)
                .clearAndSetSemantics { },
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            pattern.phases.forEach { step ->
                val isActive = step == state.phase
                val border = if (isActive) {
                    BorderStroke(1.5.dp, Calme.SageDark)
                } else {
                    BorderStroke(1.dp, Calme.Divider)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isActive) Calme.SageTint else Calme.Chip)
                        .border(border, RoundedCornerShape(4.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = phaseLabel(step),
                        fontFamily = PlusJakartaSans,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 13.sp,
                        color = if (isActive) Calme.SageDark else Calme.InkSoft,
                    )
                }
            }
        }
    }
}

@Composable
private fun phaseLabel(phase: BreathingGuide.Phase): String = when (phase) {
    BreathingGuide.Phase.INHALE -> stringResource(R.string.pause_phase_inhale)
    BreathingGuide.Phase.HOLD -> stringResource(R.string.pause_phase_hold)
    BreathingGuide.Phase.EXHALE -> stringResource(R.string.pause_phase_exhale)
}

@Composable
private fun AppChip(label: String, icon: ImageBitmap?) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Calme.Chip)
            .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (icon != null) {
            Image(icon, contentDescription = null, modifier = Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)))
        } else {
            Box(Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)).background(Calme.Ring2))
        }
        Text(label, fontFamily = Nunito, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Calme.InkSoft)
    }
}
