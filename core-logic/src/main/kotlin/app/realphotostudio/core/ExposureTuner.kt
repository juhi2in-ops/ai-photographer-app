package app.realphotostudio.core

/**
 * A luminance histogram of one preview frame: [bins] counts per brightness level,
 * from darkest (index 0) to brightest (last index).
 */
class Histogram(val bins: IntArray) {
    init { require(bins.size >= 2) { "need at least 2 bins" } }

    val total: Long = bins.fold(0L) { acc, n -> acc + n }

    /** Share of pixels in the top bin, i.e. clipped highlights. */
    fun clippedFraction(): Double = if (total == 0L) 0.0 else bins.last().toDouble() / total

    /** Mean brightness from 0.0 (black) to 1.0 (white). */
    fun meanBrightness(): Double {
        if (total == 0L) return 0.0
        val weighted = bins.foldIndexed(0.0) { i, acc, n -> acc + i.toDouble() * n }
        return weighted / total / (bins.size - 1)
    }
}

/**
 * Fine-tunes a preset from the live histogram, one step per frame (PRD: "lower exposure until the
 * brightest pixels stop clipping"). Pure function, so the same input always gives the same output.
 */
object ExposureTuner {

    /** Above this share of clipped pixels we darken. For the moon this is the disc itself. */
    const val CLIP_LIMIT = 0.002

    /** Below this mean brightness, and nothing clipped, we brighten. */
    const val DARK_LIMIT = 0.25

    /** Each step changes exposure by a third of a stop. */
    const val STEP = 1.26

    fun nextStep(current: CaptureSettings, histogram: Histogram, scene: Scene, caps: CameraCapabilities): CaptureSettings {
        val minIso = caps.minIso
        val maxIso = minOf(caps.maxIso, ScenePresets.maxIso(scene))
        val longest = minOf(caps.maxExposureNs, ScenePresets.longestShutter(scene))

        return when {
            histogram.clippedFraction() > CLIP_LIMIT -> darker(current, minIso, caps.minExposureNs)
            histogram.meanBrightness() < DARK_LIMIT -> brighter(current, maxIso, longest)
            else -> current
        }
    }

    /** Lower ISO first (less noise), then use a faster shutter. */
    private fun darker(s: CaptureSettings, minIso: Int, shortest: Long): CaptureSettings =
        if (s.iso > minIso) s.copy(iso = maxOf(minIso, (s.iso / STEP).toInt()))
        else s.copy(exposureNs = maxOf(shortest, (s.exposureNs / STEP).toLong()))

    /** Slower shutter first (less noise), up to the scene's limit, then raise ISO. */
    private fun brighter(s: CaptureSettings, maxIso: Int, longest: Long): CaptureSettings =
        if (s.exposureNs < longest) s.copy(exposureNs = minOf(longest, (s.exposureNs * STEP).toLong()))
        else s.copy(iso = minOf(maxIso, (s.iso * STEP).toInt()))
}
