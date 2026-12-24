package fr.respire.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import fr.respire.app.R
import fr.respire.shared.CoherenceTiming
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
    breathingPhase: CoherenceTiming.Phase? = null,
    reducedMotion: Boolean = false,
    elapsedMsProvider: (() -> Long)? = null,
) {
    var selectedReason by rememberSaveable { mutableStateOf<Int?>(null) }
    // L'écran défile (petit écran, police agrandie) ; la hauteur minimale garde les Spacer à poids
    // en place quand tout tient : Column utilise alors cette hauteur minimale comme cible.
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Calme.Ground)
            .systemBarsPadding(),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = maxHeight)
                .verticalScroll(rememberScrollState())
                .padding(start = 28.dp, end = 28.dp, top = 28.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppChip(ui.appLabel, ui.appIcon)

            Spacer(Modifier.weight(0.6f))

            BreathingCircles(
                Modifier
                    .fillMaxWidth(0.72f)
                    .widthIn(max = 300.dp)
                    .aspectRatio(1f),
                reducedMotion = reducedMotion,
                elapsedMsProvider = elapsedMsProvider,
            ) {
                if (remaining > 0) {
                    Text(
                        remaining.toString(),
                        fontFamily = Fraunces,
                        fontWeight = FontWeight.Normal,
                        fontSize = 64.sp,
                        color = Calme.Ink,
                    )
                }
            }

            if (remaining > 0 && breathingPhase != null && !ui.blocked && !ui.riskBlocked) {
                Text(
                    text = stringResource(
                        if (breathingPhase == CoherenceTiming.Phase.INHALE) {
                            R.string.pause_phase_inhale
                        } else {
                            R.string.pause_phase_exhale
                        }
                    ),
                    modifier = Modifier
                        .padding(top = 16.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    fontFamily = Nunito,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp,
                    color = Calme.Ink,
                    textAlign = TextAlign.Center,
                )
            }

            Text(
                text = when {
                    ui.riskBlocked -> stringResource(R.string.pause_hint_risk)
                    ui.blocked -> stringResource(R.string.pause_hint_blocked)
                    remaining > 0 && reducedMotion -> stringResource(R.string.pause_hint_breathe_static)
                    remaining > 0 -> stringResource(R.string.pause_hint_breathe)
                    else -> stringResource(R.string.pause_hint_ready)
                },
                modifier = Modifier.padding(top = if (remaining > 0 && breathingPhase != null && !ui.blocked && !ui.riskBlocked) 8.dp else 20.dp),
                fontFamily = Nunito,
                fontSize = 15.sp,
                color = Calme.Muted,
                textAlign = TextAlign.Center,
            )

            Text(
                text = when {
                    ui.riskBlocked -> stringResource(R.string.pause_title_risk, ui.riskEnd)
                    ui.blocked -> stringResource(R.string.pause_title_blocked)
                    ui.sessionEnd -> stringResource(R.string.pause_title_session)
                    else -> stringResource(R.string.pause_title_open)
                },
                modifier = Modifier.padding(top = 32.dp),
                fontFamily = Fraunces,
                fontWeight = FontWeight.SemiBold,
                fontSize = 28.sp,
                lineHeight = 34.sp,
                color = Calme.Ink,
                textAlign = TextAlign.Center,
            )

            if (ui.sessionEnd && ui.usageOpens > 0) {
                Text(
                    text = pluralStringResource(R.plurals.pause_usage, ui.usageOpens, ui.usageMinutes, ui.usageOpens),
                    modifier = Modifier.padding(top = 12.dp),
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
                modifier = Modifier.padding(top = 12.dp),
                fontFamily = Nunito,
                fontSize = 15.sp,
                color = Calme.Muted,
            )

            if (!ui.blocked && !ui.sessionEnd) {
                val reasons = listOf(
                    R.string.pause_reason_msg,
                    R.string.pause_reason_lookup,
                    R.string.pause_reason_habit,
                )
                // FlowRow et non Row : trois pastilles ne tiennent pas toujours sur une ligne (écran étroit, police agrandie).
                // Avec une Row, la dernière était écrasée et son libellé coupé lettre par lettre ; ici la pastille passe à la ligne entière.
                FlowRow(
                    Modifier.padding(top = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    reasons.forEachIndexed { idx, resId ->
                        val chosen = selectedReason == idx
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (chosen) Calme.SageTint else Calme.Chip)
                                .clickable(role = Role.RadioButton) { selectedReason = if (chosen) null else idx }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                stringResource(resId),
                                fontFamily = Nunito,
                                fontWeight = if (chosen) FontWeight.Bold else FontWeight.SemiBold,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                color = if (chosen) Calme.SageDark else Calme.InkSoft,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            PillButton(stringResource(R.string.pause_close), onClick = onClose)

            if (!ui.blocked) {
                val verb = stringResource(if (ui.sessionEnd) R.string.pause_continue else R.string.pause_open)
                TextButton(
                    onClick = onOpen,
                    enabled = remaining == 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .height(48.dp),
                ) {
                    Text(
                        if (remaining > 0) stringResource(R.string.pause_wait, verb, remaining) else verb,
                        fontFamily = Nunito,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = if (remaining == 0) Calme.SageDark else Calme.Muted,
                    )
                }
            }
        }
    }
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
