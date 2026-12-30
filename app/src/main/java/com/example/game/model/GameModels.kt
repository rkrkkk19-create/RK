package com.example.game.model

enum class ScreenMode {
    MAIN_MENU,
    PLAYING,
}

enum class EquipmentType(
    val displayName: String,
    val shortName: String,
    val workWidth: Float,
    val hitchOffsetZ: Float,
    val isTrailer: Boolean,
    val hasPto: Boolean,
    val hasTipper: Boolean,
    val hasWaterSpray: Boolean,
    val draftLoad: Float,
    val description: String,
) {
    SMALL_ROTAVATOR(
        displayName = "Small Rotavator",
        shortName = "S. ROTAVATOR",
        workWidth = 2.6f,
        hitchOffsetZ = -2.35f,
        isTrailer = false,
        hasPto = true,
        hasTipper = false,
        hasWaterSpray = false,
        draftLoad = 0.28f,
        description = "5-ft rotary tiller for fine seedbed prep.",
    ),
    LARGE_ROTAVATOR(
        displayName = "Large Rotavator",
        shortName = "L. ROTAVATOR",
        workWidth = 4.2f,
        hitchOffsetZ = -2.55f,
        isTrailer = false,
        hasPto = true,
        hasTipper = false,
        hasWaterSpray = false,
        draftLoad = 0.45f,
        description = "8-ft heavy-duty rotavator for wide coverage.",
    ),
    CULTIVATOR(
        displayName = "9-Tine Cultivator",
        shortName = "CULTIVATOR",
        workWidth = 3.6f,
        hitchOffsetZ = -2.45f,
        isTrailer = false,
        hasPto = false,
        hasTipper = false,
        hasWaterSpray = false,
        draftLoad = 0.34f,
        description = "Spring-loaded tines to break hard soil.",
    ),
    PLOUGH(
        displayName = "MB Plough",
        shortName = "PLOUGH",
        workWidth = 2.8f,
        hitchOffsetZ = -2.6f,
        isTrailer = false,
        hasPto = false,
        hasTipper = false,
        hasWaterSpray = false,
        draftLoad = 0.52f,
        description = "3-bottom mouldboard plough for deep furrows.",
    ),
    TRACTOR_TROLLEY(
        displayName = "Tractor Trolley",
        shortName = "TROLLEY",
        workWidth = 0f,
        hitchOffsetZ = -3.85f,
        isTrailer = true,
        hasPto = false,
        hasTipper = true,
        hasWaterSpray = false,
        draftLoad = 0.25f,
        description = "Punjabi painted hydraulic tipping trolley.",
    ),
    WATER_TANKER(
        displayName = "Water Tanker",
        shortName = "TANKER",
        workWidth = 4.6f,
        hitchOffsetZ = -3.75f,
        isTrailer = true,
        hasPto = false,
        hasTipper = false,
        hasWaterSpray = true,
        draftLoad = 0.30f,
        description = "Spray tanker to irrigate and darken field soil.",
    ),
}

enum class Gear(val label: String, val ratio: Float, val maxSpeedKmh: Float) {
    REVERSE("R", -1.45f, 14f),
    NEUTRAL("N", 0f, 0f),
    FIRST("1", 1.0f, 8f),
    SECOND("2", 1.65f, 15f),
    THIRD("3", 2.45f, 25f),
    FOURTH("4", 3.40f, 38f),
}

enum class RangeMode(val label: String, val multiplier: Float) {
    LOW("L", 0.52f),
    HIGH("H", 1.0f),
}

enum class CameraMode(val label: String) {
    OUTSIDE("Outside"),
    CABIN("Cabin"),
    FRONT("Front"),
    REAR("Rear"),
    ORBIT("360°"),
}

enum class GraphicsQuality(
    val label: String,
    val shadowSize: Int,
    val terrainSegments: Int,
    val maxParticles: Int,
    val drawTreesDetail: Boolean,
) {
    LOW("LOW", 512, 64, 90, false),
    MEDIUM("MED", 1024, 96, 170, true),
    HIGH("HIGH", 1536, 128, 260, true),
    ULTRA("ULTRA", 2048, 160, 360, true),
}

enum class LightingPreset(
    val label: String,
    val sunDirX: Float,
    val sunDirY: Float,
    val sunDirZ: Float,
    val sunColorR: Float,
    val sunColorG: Float,
    val sunColorB: Float,
    val sunIntensity: Float,
    val fogR: Float,
    val fogG: Float,
    val fogB: Float,
    val exposure: Float,
    val skyTintR: Float,
    val skyTintG: Float,
    val skyTintB: Float,
    val ambientStrength: Float,
) {
    GOLDEN_MORNING(
        label = "Morning",
        sunDirX = 0.62f, sunDirY = 0.44f, sunDirZ = 0.65f,
        sunColorR = 1.0f, sunColorG = 0.87f, sunColorB = 0.66f,
        sunIntensity = 3.2f,
        fogR = 0.84f, fogG = 0.77f, fogB = 0.65f,
        exposure = 1.08f,
        skyTintR = 1.04f, skyTintG = 0.96f, skyTintB = 0.86f,
        ambientStrength = 0.34f,
    ),
    PUNJAB_NOON(
        label = "Noon",
        sunDirX = 0.25f, sunDirY = 0.90f, sunDirZ = 0.35f,
        sunColorR = 1.0f, sunColorG = 0.98f, sunColorB = 0.92f,
        sunIntensity = 3.8f,
        fogR = 0.74f, fogG = 0.82f, fogB = 0.88f,
        exposure = 0.96f,
        skyTintR = 0.92f, skyTintG = 0.99f, skyTintB = 1.12f,
        ambientStrength = 0.40f,
    ),
    GOLDEN_SUNSET(
        label = "Sunset",
        sunDirX = -0.78f, sunDirY = 0.24f, sunDirZ = -0.58f,
        sunColorR = 1.0f, sunColorG = 0.56f, sunColorB = 0.26f,
        sunIntensity = 2.9f,
        fogR = 0.76f, fogG = 0.47f, fogB = 0.30f,
        exposure = 1.16f,
        skyTintR = 1.20f, skyTintG = 0.76f, skyTintB = 0.52f,
        ambientStrength = 0.24f,
    ),
}

enum class SteeringMode(val label: String) {
    WHEEL("Wheel"),
    ARROWS("Buttons"),
}

enum class SignalState {
    OFF,
    LEFT,
    RIGHT,
    HAZARD,
}

data class EquipmentInstance(
    val type: EquipmentType,
    var x: Float,
    var z: Float,
    var yaw: Float,
    var isHitched: Boolean = false,
    var isLowered: Boolean = false,
    var ptoActive: Boolean = false,
    var tipAngle: Float = 0f,
    var tipTarget: Float = 0f,
    var sprayActive: Boolean = false,
    var rotorAngle: Float = 0f,
    var wheelAngle: Float = 0f,
    var liftHeight: Float = 0f,
)

data class ControlInput(
    @Volatile var steering: Float = 0f,
    @Volatile var throttle: Float = 0f,
    @Volatile var brake: Float = 0f,
    @Volatile var clutch: Float = 0f,
    @Volatile var hornPressed: Boolean = false,
)

data class HudSnapshot(
    val speedKmh: Float = 0f,
    val rpm: Float = 750f,
    val gear: Gear = Gear.NEUTRAL,
    val range: RangeMode = RangeMode.HIGH,
    val fuelPercent: Float = 96f,
    val fieldCoveragePercent: Float = 0f,
    val engineLoad: Float = 0f,
    val steeringAngleDeg: Float = 0f,
    val cameraMode: CameraMode = CameraMode.OUTSIDE,
    val headlightsOn: Boolean = false,
    val signalState: SignalState = SignalState.OFF,
    val signalBlinkOn: Boolean = false,
    val musicOn: Boolean = false,
    val hitchedEquipment: EquipmentType? = null,
    val nearbyEquipment: EquipmentType? = null,
    val equipmentLowered: Boolean = false,
    val ptoActive: Boolean = false,
    val tipTargetUp: Boolean = false,
    val sprayActive: Boolean = false,
    val isBraking: Boolean = false,
    val statusMessage: String? = null,
    val statusMessageId: Long = 0L,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val lightingPreset: LightingPreset = LightingPreset.GOLDEN_MORNING,
    val steeringMode: SteeringMode = SteeringMode.WHEEL,
    val audioEnabled: Boolean = true,
)

data class GameSettings(
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val lightingPreset: LightingPreset = LightingPreset.GOLDEN_MORNING,
    val steeringMode: SteeringMode = SteeringMode.WHEEL,
    val audioEnabled: Boolean = true,
)
