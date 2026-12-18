package app.realphotostudio.core

enum class Scene { FULL_MOON, INDOOR_PORTRAIT, OUTDOOR_DAY, LOW_LIGHT_HANDHELD, NIGHT_SKY_TRIPOD }

enum class FocusMode { INFINITY, FACE_TRACKING, FACE_OR_CENTRE, CONTINUOUS }

data class CaptureSettings(
    val iso: Int,
    val exposureNs: Long,
    val focus: FocusMode,
    val burstFrames: Int = 1,
)

const val NANOS_PER_SECOND = 1_000_000_000L

/** Shutter time as a fraction of a second, e.g. shutter(250) = 1/250 s. */
fun shutter(denominator: Int): Long = NANOS_PER_SECOND / denominator

/**
 * Starting presets from the PRD's "Moon mode & auto-settings" table. They are starting points:
 * [ExposureTuner] fine-tunes them from the live histogram, and they should be tuned on real phones.
 */
object ScenePresets {

    fun startingPoint(scene: Scene): CaptureSettings = when (scene) {
        Scene.FULL_MOON -> CaptureSettings(iso = 50, exposureNs = shutter(250), focus = FocusMode.INFINITY, burstFrames = 25)
        Scene.INDOOR_PORTRAIT -> CaptureSettings(iso = 400, exposureNs = shutter(100), focus = FocusMode.FACE_TRACKING)
        Scene.OUTDOOR_DAY -> CaptureSettings(iso = 50, exposureNs = shutter(500), focus = FocusMode.FACE_OR_CENTRE)
        Scene.LOW_LIGHT_HANDHELD -> CaptureSettings(iso = 1600, exposureNs = shutter(30), focus = FocusMode.CONTINUOUS)
        Scene.NIGHT_SKY_TRIPOD -> CaptureSettings(iso = 1200, exposureNs = 8 * NANOS_PER_SECOND, focus = FocusMode.INFINITY)
    }

    /** Lowest shutter time allowed for a scene (the "≥ 1/250 s" / "≥ 1/30 s" limits in the PRD). */
    fun longestShutter(scene: Scene): Long = when (scene) {
        Scene.FULL_MOON -> shutter(250)
        Scene.INDOOR_PORTRAIT -> shutter(60)
        Scene.OUTDOOR_DAY -> shutter(250)
        Scene.LOW_LIGHT_HANDHELD -> shutter(30)
        Scene.NIGHT_SKY_TRIPOD -> 15 * NANOS_PER_SECOND
    }

    fun maxIso(scene: Scene): Int = when (scene) {
        Scene.FULL_MOON -> 100
        Scene.INDOOR_PORTRAIT -> 800
        Scene.OUTDOOR_DAY -> 100
        Scene.LOW_LIGHT_HANDHELD -> 3200
        Scene.NIGHT_SKY_TRIPOD -> 1600
    }

    /**
     * The preset for this scene on this phone: clamped to the sensor's real ranges.
     * Night sky needs a still phone (gyro); otherwise it falls back to low-light handheld.
     */
    fun forDevice(scene: Scene, caps: CameraCapabilities, phoneIsStill: Boolean): CaptureSettings {
        val effective = if (scene == Scene.NIGHT_SKY_TRIPOD && !phoneIsStill) Scene.LOW_LIGHT_HANDHELD else scene
        return clamp(startingPoint(effective), caps)
    }

    fun clamp(s: CaptureSettings, caps: CameraCapabilities): CaptureSettings = s.copy(
        iso = s.iso.coerceIn(caps.minIso, caps.maxIso),
        exposureNs = s.exposureNs.coerceIn(caps.minExposureNs, caps.maxExposureNs),
    )
}
