package app.realphotostudio.core

/** Mirrors Camera2's INFO_SUPPORTED_HARDWARE_LEVEL without depending on Android. */
enum class HardwareLevel { LEGACY, LIMITED, EXTERNAL, FULL, LEVEL_3 }

/** What the phone's back camera can do, read once at first launch. */
data class CameraCapabilities(
    val hardwareLevel: HardwareLevel,
    val manualSensor: Boolean,
    val raw: Boolean,
    val minIso: Int,
    val maxIso: Int,
    val minExposureNs: Long,
    val maxExposureNs: Long,
    /** Closest focus in diopters (1 / metres). 0 means fixed focus: no manual focus slider. */
    val minFocusDiopters: Float = 0f,
)

/** PRD "Device check": LEGACY or LIMITED phones get guided mode instead of full manual control. */
enum class DeviceTier {
    FULL_MANUAL,
    GUIDED;

    companion object {
        fun of(caps: CameraCapabilities): DeviceTier = when {
            caps.hardwareLevel == HardwareLevel.LEGACY -> GUIDED
            caps.hardwareLevel == HardwareLevel.LIMITED -> GUIDED
            !caps.manualSensor -> GUIDED
            else -> FULL_MANUAL
        }
    }
}
