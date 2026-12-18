package app.realphotostudio.camera

import androidx.camera.view.PreviewView
import androidx.lifecycle.LifecycleOwner
import app.realphotostudio.core.ManualSettings

/**
 * Our own camera interface. The UI only talks to this, so a breaking change in CameraX or
 * Camera2 touches one implementation file (CLAUDE.md, PRD "Built to absorb changes").
 */
interface CameraController {

    /** Start the back camera on [previewView]. [onReady] gets what the bound camera can do. */
    fun bind(lifecycleOwner: LifecycleOwner, previewView: PreviewView, onReady: (CameraInfoSnapshot) -> Unit)

    /** Apply the user's settings; null values in [settings] mean auto. */
    fun apply(settings: ManualSettings)

    /** Take a photo, saved to Pictures/RealPhotoStudio. RAW (DNG) is saved alongside when [CameraInfoSnapshot.rawSupported]. */
    fun capture(onResult: (CaptureOutcome) -> Unit)

    fun unbind()
}

data class CameraInfoSnapshot(
    val minZoom: Float,
    val maxZoom: Float,
    val rawSupported: Boolean,
)

sealed interface CaptureOutcome {
    data class Saved(val withRaw: Boolean) : CaptureOutcome
    data class Failed(val reason: String) : CaptureOutcome
}
