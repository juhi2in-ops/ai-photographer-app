package app.realphotostudio.core

import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceTierTest {
    private fun caps(level: HardwareLevel, manual: Boolean = true) =
        CameraCapabilities(level, manual, raw = false, minIso = 50, maxIso = 3200, minExposureNs = 10_000, maxExposureNs = 30 * NANOS_PER_SECOND)

    @Test fun legacyAndLimitedPhonesGetGuidedMode() {
        assertEquals(DeviceTier.GUIDED, DeviceTier.of(caps(HardwareLevel.LEGACY)))
        assertEquals(DeviceTier.GUIDED, DeviceTier.of(caps(HardwareLevel.LIMITED)))
    }

    @Test fun fullAndLevel3PhonesGetManualControl() {
        assertEquals(DeviceTier.FULL_MANUAL, DeviceTier.of(caps(HardwareLevel.FULL)))
        assertEquals(DeviceTier.FULL_MANUAL, DeviceTier.of(caps(HardwareLevel.LEVEL_3)))
    }

    @Test fun phoneWithoutManualSensorGetsGuidedModeWhateverItsLevel() {
        assertEquals(DeviceTier.GUIDED, DeviceTier.of(caps(HardwareLevel.LEVEL_3, manual = false)))
    }
}
