package app.realphotostudio.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExposureTunerTest {
    private val caps = CameraCapabilities(HardwareLevel.FULL, true, true, minIso = 50, maxIso = 6400, minExposureNs = 10_000, maxExposureNs = 30 * NANOS_PER_SECOND)

    /** 256 bins: [clipped] pixels at full white, the rest spread at [level]. */
    private fun frame(level: Int, clipped: Int = 0, pixels: Int = 100_000): Histogram {
        val bins = IntArray(256)
        bins[level] = pixels - clipped
        bins[255] += clipped
        return Histogram(bins)
    }

    @Test fun histogramMaths() {
        val h = frame(level = 0, clipped = 1_000)
        assertEquals(0.01, h.clippedFraction(), 1e-9)
        assertEquals(0.5, Histogram(intArrayOf(1, 0, 1)).meanBrightness(), 1e-9)
        assertEquals(0.0, Histogram(IntArray(4)).clippedFraction(), 0.0)
    }

    @Test fun moonDarkensUntilTheDiscStopsClipping() {
        var s = ScenePresets.startingPoint(Scene.FULL_MOON)
        val clippedMoon = frame(level = 5, clipped = 5_000)
        repeat(20) { s = ExposureTuner.nextStep(s, clippedMoon, Scene.FULL_MOON, caps) }
        assertEquals("ISO goes to the sensor minimum first", 50, s.iso)
        assertTrue("then the shutter gets faster", s.exposureNs < shutter(250))
        assertTrue(s.exposureNs >= caps.minExposureNs)
    }

    @Test fun wellExposedFrameIsLeftAlone() {
        val s = ScenePresets.startingPoint(Scene.INDOOR_PORTRAIT)
        assertEquals(s, ExposureTuner.nextStep(s, frame(level = 128), Scene.INDOOR_PORTRAIT, caps))
    }

    @Test fun darkHandheldFrameNeverGoesSlowerThanOneThirtieth() {
        var s = ScenePresets.startingPoint(Scene.LOW_LIGHT_HANDHELD)
        repeat(50) { s = ExposureTuner.nextStep(s, frame(level = 10), Scene.LOW_LIGHT_HANDHELD, caps) }
        assertTrue(s.exposureNs <= shutter(30))
        assertEquals("ISO tops out at the scene limit", 3200, s.iso)
    }
}
