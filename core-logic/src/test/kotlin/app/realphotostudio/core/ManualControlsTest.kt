package app.realphotostudio.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ManualControlsTest {
    private val flagship = CameraCapabilities(
        HardwareLevel.LEVEL_3, manualSensor = true, raw = true,
        minIso = 50, maxIso = 3200, minExposureNs = 20_000, maxExposureNs = 30 * NANOS_PER_SECOND,
        minFocusDiopters = 10f,
    )

    @Test fun guidedPhonesGetZoomOnly() {
        val budget = flagship.copy(hardwareLevel = HardwareLevel.LIMITED)
        assertEquals(listOf(ManualControl.ZOOM), ManualControls.availableFor(budget))
    }

    @Test fun fullPhonesGetEverythingTheyReport() {
        assertEquals(ManualControl.entries.toList(), ManualControls.availableFor(flagship))
        val fixedFocus = flagship.copy(minFocusDiopters = 0f)
        assertFalse(ManualControl.FOCUS in ManualControls.availableFor(fixedFocus))
    }

    @Test fun isoStepsStayInsideTheSensorRange() {
        val steps = ManualControls.isoSteps(flagship.copy(minIso = 100, maxIso = 800))
        assertEquals(100, steps.first())
        assertEquals(800, steps.last())
        assertEquals(10, steps.size)
    }

    @Test fun shutterStepsAreFastestFirstAndCappedAtOneSecond() {
        val steps = ManualControls.shutterSteps(flagship)
        assertEquals(shutter(8000), steps.first())
        assertEquals(NANOS_PER_SECOND, steps.last())
        assertTrue(steps.zipWithNext().all { (a, b) -> a < b })
        val slowSensor = flagship.copy(minExposureNs = shutter(1000), maxExposureNs = shutter(8))
        assertEquals(shutter(1000), ManualControls.shutterSteps(slowSensor).first())
        assertEquals(shutter(8), ManualControls.shutterSteps(slowSensor).last())
    }

    @Test fun settingIsoOrShutterMakesBothManual() {
        val s = ManualSettings().withIso(800)
        assertTrue(s.manualExposure)
        assertEquals(ManualSettings.DEFAULT_EXPOSURE.exposureNs, s.exposureNs)
        val t = ManualSettings().withShutter(shutter(500))
        assertEquals(ManualSettings.DEFAULT_EXPOSURE.iso, t.iso)
        val back = t.autoExposure()
        assertNull(back.iso); assertNull(back.exposureNs); assertFalse(back.manualExposure)
    }

    @Test fun focusSliderMapsToDioptersBothWays() {
        assertEquals(0f, ManualControls.focusFromSlider(0f, flagship), 0f)
        assertEquals(10f, ManualControls.focusFromSlider(1f, flagship), 0f)
        assertEquals(0.5f, ManualControls.sliderFromFocus(5f, flagship), 1e-6f)
        assertEquals(1f, ManualControls.focusFromSlider(3f, flagship) / 10f, 0f)
    }

    @Test fun nearestIndexFindsTheClosestStep() {
        val steps = ManualControls.isoSteps(flagship)
        val i = ManualControls.nearestIndex(steps, 420) { a, b -> kotlin.math.abs(a - b).toDouble() }
        assertEquals(400, steps[i])
    }

    @Test fun labels() {
        assertEquals("1/250", ManualControls.formatShutter(shutter(250)))
        assertEquals("1/4", ManualControls.formatShutter(shutter(4)))
        assertEquals("2 s", ManualControls.formatShutter(2 * NANOS_PER_SECOND))
        assertEquals("∞", ManualControls.formatFocus(0f))
        assertEquals("2.0 m", ManualControls.formatFocus(0.5f))
        assertEquals("25 cm", ManualControls.formatFocus(4f))
        assertEquals("2.5×", ManualControls.formatZoom(2.5f))
    }
}
