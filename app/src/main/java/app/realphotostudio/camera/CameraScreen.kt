package app.realphotostudio.camera

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.realphotostudio.R
import app.realphotostudio.core.DeviceTier
import app.realphotostudio.core.ManualControls
import app.realphotostudio.core.ManualSettings

@Composable
fun CameraScreen() {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        if (granted) {
            CameraContent()
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.camera_permission_rationale))
                Button(
                    onClick = { launcher.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.padding(top = 16.dp),
                ) { Text(stringResource(R.string.grant_camera)) }
            }
        }
    }
}

@Composable
private fun CameraContent() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val controller = remember { CameraXController(context) }
    val caps = remember { DeviceCapabilityReader.backCamera(context) }
    val controls = remember(caps) { caps?.let(ManualControls::availableFor).orEmpty() }

    var info by remember { mutableStateOf<CameraInfoSnapshot?>(null) }
    var settings by remember { mutableStateOf(ManualSettings()) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(settings) { controller.apply(settings) }
    DisposableEffect(Unit) { onDispose { controller.unbind() } }

    val savedText = stringResource(R.string.photo_saved)
    val savedRawText = stringResource(R.string.photo_saved_raw)
    val failedText = stringResource(R.string.capture_failed)

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PreviewView(ctx).also { view -> controller.bind(lifecycleOwner, view) { info = it } }
            },
        )

        if (caps != null) {
            Text(
                text = stringResource(
                    if (DeviceTier.of(caps) == DeviceTier.FULL_MANUAL) R.string.device_tier_full
                    else R.string.device_tier_guided
                ),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 48.dp),
            )
        }

        Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp)) {
            val ready = info
            if (caps != null && ready != null) {
                ManualControlsPanel(
                    controls = controls,
                    caps = caps,
                    info = ready,
                    settings = settings,
                    onChange = { settings = it },
                )
            }
            ShutterButton(
                enabled = ready != null && !busy,
                onClick = {
                    busy = true
                    controller.capture { outcome ->
                        busy = false
                        val message = when (outcome) {
                            is CaptureOutcome.Saved -> if (outcome.withRaw) savedRawText else savedText
                            is CaptureOutcome.Failed -> "$failedText: ${outcome.reason}"
                        }
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 16.dp),
            )
        }
    }
}
