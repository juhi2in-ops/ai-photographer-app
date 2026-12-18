package app.realphotostudio.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScenePresetsTest {
    private val wide = CameraCapabilities(HardwareLevel.FULL, true, true, minIso = 50, maxIso = 6400, minExposureNs = 10_000, maxExposureNs = 30 * NANOS_PER_SECOND)

    @Test fun presetsMatchThePrdTable() {
        val moon = ScenePresets.startingPoint(Scene.FULL_MOON)
        assertTrue(moon.iso in 50..100)
        assertTrue(moon.exposureNs in shutter(500)..shutter(250))
        assertEquals(FocusMode.INFINITY, moon.focus)
        assertTrue(moon.burstFrames in 20..30)

        val indoor = ScenePresets.startingPoint(Scene.INDOOR_PORTRAIT)
        assertTrue(indoor.iso in 200..800)
        assertTrue(indoor.exposureNs in shutter(125)..shutter(60))

        val night = ScenePresets.startingPoint(Scene.NIGHT_SKY_TRIPOD)
        assertTrue(night.iso in 800..1600)
        assertTrue(night.exposureNs in 4 * NANOS_PER_SECOND..15 * NANOS_PER_SECOND)
    }

    @Test fun everyStartingPointRespectsItsOwnSceneLimits() {
        for (scene in Scene.entries) {
            val s = ScenePresets.startingPoint(scene)
            assertTrue("$scene iso", s.iso <= ScenePresets.maxIso(scene))
            assertTrue("$scene shutter", s.exposureNs <= ScenePresets.longestShutter(scene))
        }
    }

    @Test fun nightSkyFallsBackToHandheldWhenPhoneMoves() {
        val s = ScenePresets.forDevice(Scene.NIGHT_SKY_TRIPOD, wide, phoneIsStill = false)
        assertEquals(ScenePresets.startingPoint(Scene.LOW_LIGHT_HANDHELD), s)
    }

    @Test fun presetsAreClampedToTheSensor() {
        val budget = wide.copy(minIso = 100, maxIso = 800, maxExposureNs = NANOS_PER_SECOND)
        val moon = ScenePresets.forDevice(Scene.FULL_MOON, budget, phoneIsStill = true)
        assertEquals(100, moon.iso)
        val night = ScenePresets.forDevice(Scene.NIGHT_SKY_TRIPOD, budget, phoneIsStill = true)
        assertEquals(800, night.iso)
        assertEquals(NANOS_PER_SECOND, night.exposureNs)
    }
}
