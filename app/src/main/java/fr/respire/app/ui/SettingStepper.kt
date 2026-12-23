package fr.respire.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.respire.app.R
import kotlin.math.roundToInt

/** Calculs purs d'incrément borné pour les réglages avec curseur et boutons − / +. */
internal object SettingStepper {
    fun stepValue(current: Int, delta: Int, min: Int, max: Int): Int {
        require(min <= max) { "min ($min) must be <= max ($max)" }
        return (current.toLong() + delta.toLong())
            .coerceIn(min.toLong(), max.toLong())
            .toInt()
    }

    fun canStepDown(current: Int, min: Int): Boolean = current > min

    fun canStepUp(current: Int, max: Int): Boolean = current < max
}

/**
 * Curseur doublé de boutons − et + (cibles ≥ 48 dp) pour régler une valeur
 * en un appui simple, sans geste de glissement obligatoire (WCAG 2.5.7).
 */
@Composable
internal fun SettingSliderWithStepper(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    valueDescription: String,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StepperButton(
            symbol = "\u2212",
            description = stringResource(R.string.cd_decrease, label),
            enabled = SettingStepper.canStepDown(value, min),
            onClick = { onChange(SettingStepper.stepValue(value, -1, min, max)) },
        )
        Slider(
            value = value.coerceIn(min, max).toFloat(),
            onValueChange = { onChange(it.roundToInt().coerceIn(min, max)) },
            valueRange = min.toFloat()..max.toFloat(),
            steps = (max - min - 1).coerceAtLeast(0),
            modifier = Modifier
                .weight(1f)
                .semantics { stateDescription = valueDescription },
            colors = SliderDefaults.colors(
                thumbColor = Calme.Sage,
                activeTrackColor = Calme.Sage,
                inactiveTrackColor = Calme.Chip,
                activeTickColor = Calme.Sage,
                inactiveTickColor = Calme.Chip,
            ),
        )
        StepperButton(
            symbol = "+",
            description = stringResource(R.string.cd_increase, label),
            enabled = SettingStepper.canStepUp(value, max),
            onClick = { onChange(SettingStepper.stepValue(value, 1, min, max)) },
        )
    }
}

@Composable
private fun StepperButton(
    symbol: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(CircleShape)
            .background(if (enabled) Calme.Chip else Calme.Ground)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            modifier = Modifier.clearAndSetSemantics {},
            fontFamily = Nunito,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = if (enabled) Calme.Ink else Calme.Muted,
        )
    }
}
