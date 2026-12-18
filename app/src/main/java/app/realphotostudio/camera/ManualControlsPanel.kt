package app.realphotostudio.camera

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.realphotostudio.R
import app.realphotostudio.core.CameraCapabilities
import app.realphotostudio.core.ManualControl
import app.realphotostudio.core.ManualControls
import app.realphotostudio.core.ManualSettings
import app.realphotostudio.core.WhiteBalance
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToInt

/** Control chips with their current value, and one slider (or presets) for the selected control. */
@Composable
fun ManualControlsPanel(
    controls: List<ManualControl>,
    caps: CameraCapabilities,
    info: CameraInfoSnapshot,
    settings: ManualSettings,
    onChange: (ManualSettings) -> Unit,
) {
    var selected by remember { mutableStateOf<ManualControl?>(null) }
    val isoSteps = remember(caps) { ManualControls.isoSteps(caps) }
    val shutterSteps = remember(caps) { ManualControls.shutterSteps(caps) }
    val auto = stringResource(R.string.auto)

    Column(
        Modifier.fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(8.dp)
    ) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (control in controls) {
                val value = when (control) {
                    ManualControl.ISO -> settings.iso?.toString() ?: auto
                    ManualControl.SHUTTER -> settings.exposureNs?.let(ManualControls::formatShutter) ?: auto
                    ManualControl.FOCUS -> settings.focusDiopters?.let(ManualControls::formatFocus) ?: auto
                    ManualControl.WHITE_BALANCE -> wbLabel(settings.whiteBalance)
                    ManualControl.ZOOM -> ManualControls.formatZoom(settings.zoomRatio)
                }
                FilterChip(
                    selected = selected == control,
                    onClick = { selected = if (selected == control) null else control },
                    label = { Text("${controlLabel(control)} $value") },
                )
            }
        }

        when (selected) {
            ManualControl.ISO -> StepSlider(
                index = settings.iso?.let { iso -> ManualControls.nearestIndex(isoSteps, iso) { a, b -> abs(a - b).toDouble() } },
                count = isoSteps.size,
                onIndex = { onChange(settings.withIso(isoSteps[it])) },
                onAuto = { onChange(settings.autoExposure()) },
            )
            ManualControl.SHUTTER -> StepSlider(
                index = settings.exposureNs?.let { ns -> ManualControls.nearestIndex(shutterSteps, ns) { a, b -> abs(ln(a.toDouble() / b)) } },
                count = shutterSteps.size,
                onIndex = { onChange(settings.withShutter(shutterSteps[it])) },
                onAuto = { onChange(settings.autoExposure()) },
            )
            ManualControl.FOCUS -> AutoSlider(
                value = settings.focusDiopters?.let { ManualControls.sliderFromFocus(it, caps) },
                onValue = { onChange(settings.copy(focusDiopters = ManualControls.focusFromSlider(it, caps))) },
                onAuto = { onChange(settings.copy(focusDiopters = null)) },
            )
            ManualControl.WHITE_BALANCE -> Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (wb in WhiteBalance.entries) {
                    FilterChip(
                        selected = settings.whiteBalance == wb,
                        onClick = { onChange(settings.copy(whiteBalance = wb)) },
                        label = { Text(wbLabel(wb)) },
                    )
                }
            }
            ManualControl.ZOOM -> Slider(
                value = settings.zoomRatio,
                onValueChange = { onChange(settings.copy(zoomRatio = it)) },
                valueRange = info.minZoom..maxOf(info.minZoom + 0.01f, info.maxZoom),
            )
            null -> Unit
        }
    }
}

/** A slider over a list of steps, with an Auto button. [index] null means auto. */
@Composable
private fun StepSlider(index: Int?, count: Int, onIndex: (Int) -> Unit, onAuto: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Slider(
            value = (index ?: (count / 2)).toFloat(),
            onValueChange = { onIndex(it.roundToInt().coerceIn(0, count - 1)) },
            valueRange = 0f..maxOf(1, count - 1).toFloat(),
            steps = maxOf(0, count - 2),
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onAuto, enabled = index != null) { Text(stringResource(R.string.auto)) }
    }
}

@Composable
private fun AutoSlider(value: Float?, onValue: (Float) -> Unit, onAuto: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Slider(value = value ?: 0f, onValueChange = onValue, modifier = Modifier.weight(1f))
        TextButton(onClick = onAuto, enabled = value != null) { Text(stringResource(R.string.auto)) }
    }
}

@Composable
fun ShutterButton(enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.take_photo)
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        border = BorderStroke(4.dp, Color.White),
        modifier = modifier.size(76.dp).semantics { contentDescription = description },
    ) {}
}

@Composable
private fun controlLabel(control: ManualControl): String = stringResource(
    when (control) {
        ManualControl.ISO -> R.string.control_iso
        ManualControl.SHUTTER -> R.string.control_shutter
        ManualControl.FOCUS -> R.string.control_focus
        ManualControl.WHITE_BALANCE -> R.string.control_wb
        ManualControl.ZOOM -> R.string.control_zoom
    }
)

@Composable
private fun wbLabel(wb: WhiteBalance): String = stringResource(
    when (wb) {
        WhiteBalance.AUTO -> R.string.auto
        WhiteBalance.DAYLIGHT -> R.string.wb_daylight
        WhiteBalance.CLOUDY -> R.string.wb_cloudy
        WhiteBalance.SHADE -> R.string.wb_shade
        WhiteBalance.INCANDESCENT -> R.string.wb_incandescent
        WhiteBalance.FLUORESCENT -> R.string.wb_fluorescent
    }
)
