package app.realphotostudio.camera

import android.content.ContentValues
import android.content.Context
import android.hardware.camera2.CaptureRequest
import android.provider.MediaStore
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import app.realphotostudio.core.ManualSettings
import app.realphotostudio.core.WhiteBalance
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * CameraX for preview and capture; Camera2 interop only for the manual controls.
 * This is the only file that uses Camera2 capture-request keys.
 */
@OptIn(ExperimentalCamera2Interop::class)
class CameraXController(private val context: Context) : CameraController {

    private val mainExecutor = ContextCompat.getMainExecutor(context)
    private var provider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var rawSupported = false
    private var pending: ManualSettings? = null

    override fun bind(lifecycleOwner: LifecycleOwner, previewView: PreviewView, onReady: (CameraInfoSnapshot) -> Unit) {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            val provider = future.get().also { provider = it }
            val selector = CameraSelector.DEFAULT_BACK_CAMERA

            val formats = ImageCapture.getImageCaptureCapabilities(provider.getCameraInfo(selector)).supportedOutputFormats
            rawSupported = ImageCapture.OUTPUT_FORMAT_RAW_JPEG in formats

            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            val capture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                .setOutputFormat(if (rawSupported) ImageCapture.OUTPUT_FORMAT_RAW_JPEG else ImageCapture.OUTPUT_FORMAT_JPEG)
                .build()
            imageCapture = capture

            provider.unbindAll()
            val bound = provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
            camera = bound
            pending?.let { apply(it) }

            val zoom = bound.cameraInfo.zoomState.value
            onReady(
                CameraInfoSnapshot(
                    minZoom = zoom?.minZoomRatio ?: 1f,
                    maxZoom = zoom?.maxZoomRatio ?: 1f,
                    rawSupported = rawSupported,
                )
            )
        }, mainExecutor)
    }

    override fun apply(settings: ManualSettings) {
        pending = settings
        val camera = camera ?: return

        camera.cameraControl.setZoomRatio(settings.zoomRatio)

        val options = CaptureRequestOptions.Builder()
        if (settings.manualExposure) {
            options.setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
            options.setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, settings.iso!!)
            options.setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, settings.exposureNs!!)
        }
        settings.focusDiopters?.let {
            options.setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
            options.setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, it)
        }
        if (settings.whiteBalance != WhiteBalance.AUTO) {
            options.setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, awbMode(settings.whiteBalance))
        }
        // Replaces every option set before, so returning a control to auto just leaves it out.
        Camera2CameraControl.from(camera.cameraControl).setCaptureRequestOptions(options.build())
    }

    override fun capture(onResult: (CaptureOutcome) -> Unit) {
        val capture = imageCapture ?: return onResult(CaptureOutcome.Failed("camera not ready"))
        val name = "RPS_" + SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())

        val callback = object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) = Unit
            override fun onError(exception: ImageCaptureException) =
                onResult(CaptureOutcome.Failed(exception.message ?: "capture failed"))
        }

        if (rawSupported) {
            // RAW+JPEG calls onImageSaved once per file; report when both are written.
            var saved = 0
            capture.takePicture(
                outputOptions(name, "image/x-adobe-dng"),
                outputOptions(name, "image/jpeg"),
                mainExecutor,
                object : ImageCapture.OnImageSavedCallback by callback {
                    override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                        if (++saved == 2) onResult(CaptureOutcome.Saved(withRaw = true))
                    }
                },
            )
        } else {
            capture.takePicture(
                outputOptions(name, "image/jpeg"),
                mainExecutor,
                object : ImageCapture.OnImageSavedCallback by callback {
                    override fun onImageSaved(output: ImageCapture.OutputFileResults) =
                        onResult(CaptureOutcome.Saved(withRaw = false))
                },
            )
        }
    }

    override fun unbind() {
        provider?.unbindAll()
        camera = null
    }

    private fun outputOptions(name: String, mime: String): ImageCapture.OutputFileOptions {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/RealPhotoStudio")
        }
        return ImageCapture.OutputFileOptions.Builder(
            context.contentResolver,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            values,
        ).build()
    }

    private fun awbMode(wb: WhiteBalance): Int = when (wb) {
        WhiteBalance.AUTO -> CaptureRequest.CONTROL_AWB_MODE_AUTO
        WhiteBalance.DAYLIGHT -> CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT
        WhiteBalance.CLOUDY -> CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT
        WhiteBalance.SHADE -> CaptureRequest.CONTROL_AWB_MODE_SHADE
        WhiteBalance.INCANDESCENT -> CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT
        WhiteBalance.FLUORESCENT -> CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT
    }
}
