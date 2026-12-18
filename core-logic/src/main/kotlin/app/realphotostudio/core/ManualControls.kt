package app.realphotostudio.core

import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class ManualControl { ISO, SHUTTER, FOCUS, WHITE_BALANCE, ZOOM }

/** White-balance presets that every Camera2 phone with manual control supports through CONTROL_AWB_MODE. */
enum class WhiteBalance { AUTO, DAYLIGHT, CLOUDY, SHADE, INCANDESCENT, FLUORESCENT }

/**
 * What the user has set. A null value means "auto" for that control.
 * ISO and shutter are manual together: Camera2 turns auto-exposure off for both at once.
 */
data class ManualSettings(
    val iso: Int? = null,
    val exposureNs: Long? = null,
    val focusDiopters: Float? = null,
    val whiteBalance: WhiteBalance = WhiteBalance.AUTO,
    val zoomRatio: Float = 1f,
) {
    val manualExposure: Boolean get() = iso != null && exposureNs != null

    /** Set ISO; the shutter becomes manual too, starting from the indoor-portrait preset if it was auto. */
    fun withIso(value: Int): ManualSettings =
        copy(iso = value, exposureNs = exposureNs ?: DEFAULT_EXPOSURE.exposureNs)

    /** Set the shutter; ISO becomes manual too, starting from the indoor-portrait preset if it was auto. */
    fun withShutter(value: Long): ManualSettings =
        copy(exposureNs = value, iso = iso ?: DEFAULT_EXPOSURE.iso)

    fun autoExposure(): ManualSettings = copy(iso = null, exposureNs = null)

    companion object {
        val DEFAULT_EXPOSURE = ScenePresets.startingPoint(Scene.INDOOR_PORTRAIT)
    }
}

object ManualControls {

    /** Guided-mode phones get zoom only; full-manual phones get everything their camera reports. */
    fun availableFor(caps: CameraCapabilities): List<ManualControl> {
        if (DeviceTier.of(caps) == DeviceTier.GUIDED) return listOf(ManualControl.ZOOM)
        return buildList {
            add(ManualControl.ISO)
            add(ManualControl.SHUTTER)
            if (caps.minFocusDiopters > 0f) add(ManualControl.FOCUS)
            add(ManualControl.WHITE_BALANCE)
            add(ManualControl.ZOOM)
        }
    }

    /** Third-stop ISO values a photographer expects, limited to what the sensor can do. */
    fun isoSteps(caps: CameraCapabilities): List<Int> =
        STANDARD_ISO.filter { it in caps.minIso..caps.maxIso }.ifEmpty { listOf(caps.minIso) }

    /**
     * Standard shutter speeds within the sensor's range, fastest first.
     * [longestNs] caps slow speeds so the preview stays usable (long exposures come with night mode).
     */
    fun shutterSteps(caps: CameraCapabilities, longestNs: Long = NANOS_PER_SECOND): List<Long> {
        val slowest = minOf(caps.maxExposureNs, longestNs)
        return STANDARD_SHUTTER_NS.filter { it in caps.minExposureNs..slowest }.ifEmpty { listOf(slowest) }
    }

    /** Index of the step closest to [value], for placing a slider. */
    fun <T : Comparable<T>> nearestIndex(steps: List<T>, value: T, distance: (T, T) -> Double): Int =
        steps.indices.minByOrNull { distance(steps[it], value) } ?: 0

    /** Focus slider 0..1 to diopters: 0 is infinity, 1 is the closest the lens can focus. */
    fun focusFromSlider(position: Float, caps: CameraCapabilities): Float =
        position.coerceIn(0f, 1f) * caps.minFocusDiopters

    fun sliderFromFocus(diopters: Float, caps: CameraCapabilities): Float =
        if (caps.minFocusDiopters <= 0f) 0f else (diopters / caps.minFocusDiopters).coerceIn(0f, 1f)

    /** "1/250", "1/4", "1 s", "2 s". */
    fun formatShutter(ns: Long): String =
        if (ns < NANOS_PER_SECOND) "1/${(NANOS_PER_SECOND.toDouble() / ns).roundToLong()}"
        else "${(ns.toDouble() / NANOS_PER_SECOND).roundToInt()} s"

    /** "∞", "2.0 m", "35 cm". */
    fun formatFocus(diopters: Float): String {
        if (diopters <= 0.01f) return "∞"
        val metres = 1f / diopters
        return if (metres >= 1f) "${(metres * 10).roundToInt() / 10.0} m" else "${(metres * 100).roundToInt()} cm"
    }

    fun formatZoom(ratio: Float): String = "${(ratio * 10).roundToInt() / 10.0}×"

    private val STANDARD_ISO = listOf(
        50, 64, 80, 100, 125, 160, 200, 250, 320, 400, 500, 640, 800, 1000, 1250, 1600,
        2000, 2500, 3200, 4000, 5000, 6400, 8000, 10000, 12800,
    )

    private val STANDARD_SHUTTER_NS = listOf(8000, 4000, 2000, 1000, 500, 250, 125, 60, 30, 15, 8, 4, 2)
        .map { shutter(it) } + listOf(NANOS_PER_SECOND, 2 * NANOS_PER_SECOND, 4 * NANOS_PER_SECOND, 8 * NANOS_PER_SECOND, 15 * NANOS_PER_SECOND)
}
