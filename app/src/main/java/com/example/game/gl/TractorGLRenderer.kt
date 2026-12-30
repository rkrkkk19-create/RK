package com.example.game.gl

import android.content.Context
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.audio.TractorAudioEngine
import com.example.game.model.CameraMode
import com.example.game.model.ControlInput
import com.example.game.model.EquipmentType
import com.example.game.model.GameSettings
import com.example.game.model.Gear
import com.example.game.model.GraphicsQuality
import com.example.game.model.HudSnapshot
import com.example.game.model.LightingPreset
import com.example.game.model.SignalState
import com.example.game.sim.TractorPhysics
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full OpenGL ES 3.0 PBR Rendering Engine for NEW HOLLAND 007.
 * Executes every frame:
 *   1. Directional Sun Shadow Depth Pass (PCF soft shadow map FBO)
 *   2. Equirectangular HDRI Sky Dome Pass (ACES Filmic tone mapping + glowing sun disc)
 *   3. Displacement-Mapped PBR Agricultural Terrain Pass (real vertex displacement + wet specular)
 *   4. Cook-Torrance GGX PBR Pass (New Holland 007 tractor, 6 implements, tubewell, swaying trees)
 *   5. Soft Billboard Particle Pass (exhaust smoke, dust clouds, soil clods, water spray)
 */
class TractorGLRenderer(
    private val context: Context,
    val physics: TractorPhysics,
    val input: ControlInput,
    val audio: TractorAudioEngine,
    private val onHudUpdate: (HudSnapshot) -> Unit,
) : GLSurfaceView.Renderer {

    @Volatile var settings = GameSettings()
    @Volatile var cameraMode = CameraMode.OUTSIDE
    @Volatile var isPaused = false
    @Volatile var isMenuShowcase = true

    // Finger-controlled camera orbit offsets (radians / meters)
    @Volatile var userOrbitYaw = 0f
    @Volatile var userOrbitPitch = 0f
    @Volatile var userZoom = 0f

    // Pending actions safely queued onto GL thread
    @Volatile private var pendingResetField = false
    @Volatile private var pendingQualityRebuild = false

    private var appliedQuality: GraphicsQuality = GraphicsQuality.MEDIUM
    private var frameCounter = 0
    private var sceneInitialized = false

    // GL shader programs
    private var shadowProgram = 0
    private var skyProgram = 0
    private var terrainProgram = 0
    private var pbrProgram = 0
    private var particleProgram = 0

    // Shadow FBO resources
    private var shadowFbo = 0
    private var shadowTex = 0
    private var currentShadowSize = 1024

    // Textures & meshes
    private lateinit var textures: ProceduralTextures
    private lateinit var drawCtx: DrawContext
    private lateinit var particles: ParticleSystem
    private lateinit var tractorGeo: TractorGeometry
    private lateinit var equipmentGeo: EquipmentGeometry
    private lateinit var worldGeo: FarmWorldGeometry

    private lateinit var skySphere: Mesh
    private lateinit var terrainMesh: Mesh
    private lateinit var boxMesh: Mesh
    private lateinit var cylMesh: Mesh
    private lateinit var sphereMesh: Mesh
    private lateinit var ringMesh: Mesh

    // Matrices & timing
    private val projMat = FloatArray(16)
    private val viewMat = FloatArray(16)
    private val viewProjMat = FloatArray(16)
    private val vpNoTransMat = FloatArray(16)
    private val lightProjMat = FloatArray(16)
    private val lightViewMat = FloatArray(16)
    private val lightSpaceMat = FloatArray(16)
    private val identityMat = FloatArray(16)

    private var screenW = 1280
    private var screenH = 720
    private var lastFrameNs = System.nanoTime()
    private var totalTimeSec = 0f
    private var hudEmitTimer = 0f

    // Smoothly damped camera position
    private var camX = 6f
    private var camY = 3.2f
    private var camZ = 28f
    private var lookX = 0f
    private var lookY = 1.4f
    private var lookZ = 21.5f

    // Uniform caches
    private var uSkyVPNoTrans = 0
    private var uSkyHdri = 0
    private var uSkySunDir = 0
    private var uSkySunColor = 0
    private var uSkyTint = 0
    private var uSkyFog = 0
    private var uSkyExposure = 0

    private var uTerModel = 0
    private var uTerVP = 0
    private var uTerLightSpace = 0
    private var uTerDispMap = 0
    private var uTerStateMap = 0
    private var uTerSoilTex = 0
    private var uTerGrassTex = 0
    private var uTerHdri = 0
    private var uTerShadowMap = 0
    private var uTerWorldSize = 0
    private var uTerFieldHalf = 0
    private var uTerDispScale = 0
    private var uTerCamPos = 0
    private var uTerSunDir = 0
    private var uTerSunColor = 0
    private var uTerSunInt = 0
    private var uTerFog = 0
    private var uTerExposure = 0
    private var uTerAmbient = 0
    private var uTerHeadOn = 0
    private var uTerHeadPos = 0
    private var uTerHeadDir = 0

    private var uPbrVP = 0
    private var uPbrLightSpace = 0
    private var uPbrHdri = 0
    private var uPbrShadow = 0
    private var uPbrCamPos = 0
    private var uPbrSunDir = 0
    private var uPbrSunColor = 0
    private var uPbrSunInt = 0
    private var uPbrFog = 0
    private var uPbrExposure = 0
    private var uPbrAmbient = 0

    private var uPartVP = 0
    private var uPartScale = 0

    fun requestResetField() {
        pendingResetField = true
    }

    fun applySettings(newSettings: GameSettings) {
        val qualityChanged = newSettings.graphicsQuality != settings.graphicsQuality
        settings = newSettings
        audio.enabled = newSettings.audioEnabled
        if (qualityChanged) pendingQualityRebuild = true
    }

    fun resetCameraOrbit() {
        userOrbitYaw = 0f
        userOrbitPitch = 0f
        userZoom = 0f
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(0.043f, 0.071f, 0.110f, 1f)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glDepthFunc(GLES30.GL_LEQUAL)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)
        Matrix.setIdentityM(identityMat, 0)
        frameCounter = 0
        sceneInitialized = false
        lastFrameNs = System.nanoTime()
    }

    private fun initScene() {
        if (sceneInitialized) return
        sceneInitialized = true

        // Compile all GLSL ES 3.0 programs
        shadowProgram = ShaderPrograms.compileProgram(ShaderPrograms.SHADOW_VERTEX, ShaderPrograms.SHADOW_FRAGMENT, "Shadow")
        skyProgram = ShaderPrograms.compileProgram(ShaderPrograms.SKY_VERTEX, ShaderPrograms.SKY_FRAGMENT, "Sky")
        terrainProgram = ShaderPrograms.compileProgram(ShaderPrograms.TERRAIN_VERTEX, ShaderPrograms.TERRAIN_FRAGMENT, "Terrain")
        pbrProgram = ShaderPrograms.compileProgram(ShaderPrograms.PBR_VERTEX, ShaderPrograms.PBR_FRAGMENT, "PBR")
        particleProgram = ShaderPrograms.compileProgram(ShaderPrograms.PARTICLE_VERTEX, ShaderPrograms.PARTICLE_FRAGMENT, "Particles")

        drawCtx = DrawContext()
        cacheUniforms()

        // Textures & dynamic soil displacement map
        textures = ProceduralTextures(context)

        // Shared procedural meshes (balanced triangle density for crisp visuals + fast startup)
        skySphere = MeshBuilder.createSphere(rings = 16, sectors = 24)
        boxMesh = MeshBuilder.createUnitBox()
        cylMesh = MeshBuilder.createCylinder(segments = 16)
        sphereMesh = MeshBuilder.createSphere(rings = 12, sectors = 16)
        ringMesh = MeshBuilder.createTorus(majorRadius = 1.0f, minorRadius = 0.08f, majorSegs = 24, minorSegs = 6)

        val steeringRim = MeshBuilder.createTorus(majorRadius = 0.21f, minorRadius = 0.022f, majorSegs = 20, minorSegs = 8)
        val speakerRing = MeshBuilder.createTorus(majorRadius = 0.165f, minorRadius = 0.014f, majorSegs = 16, minorSegs = 6)
        val hoodMesh = MeshBuilder.createSlopedHood()
        val canopyMesh = MeshBuilder.createPunjabiCanopy(sectors = 24, rings = 8)
        val fenderMesh = MeshBuilder.createFenderArc(segs = 14)
        val rearTyreMesh = MeshBuilder.createLuggedTyre(outerRadius = 0.82f, innerRadius = 0.44f, width = 0.44f, lugPairs = 12)
        val frontTyreMesh = MeshBuilder.createLuggedTyre(outerRadius = 0.48f, innerRadius = 0.26f, width = 0.24f, lugPairs = 8)
        val trailerTyreMesh = MeshBuilder.createLuggedTyre(outerRadius = 0.52f, innerRadius = 0.29f, width = 0.30f, lugPairs = 10)

        tractorGeo = TractorGeometry(
            box = boxMesh, cyl = cylMesh, sphere = sphereMesh,
            steeringRim = steeringRim, speakerRing = speakerRing,
            hoodMesh = hoodMesh, canopyMesh = canopyMesh, fenderMesh = fenderMesh,
            rearTyreMesh = rearTyreMesh, frontTyreMesh = frontTyreMesh,
            textures = textures,
        )
        equipmentGeo = EquipmentGeometry(boxMesh, cylMesh, sphereMesh, trailerTyreMesh, textures)
        worldGeo = FarmWorldGeometry(boxMesh, cylMesh, sphereMesh, ringMesh)

        particles = ParticleSystem(400)
        particles.initGL()

        appliedQuality = settings.graphicsQuality
        terrainMesh = MeshBuilder.createTerrainGrid(worldSize = 150f, segments = appliedQuality.terrainSegments)
        createShadowFbo(appliedQuality.shadowSize)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        screenW = width.coerceAtLeast(1)
        screenH = height.coerceAtLeast(1)
        GLES30.glViewport(0, 0, screenW, screenH)
        val aspect = screenW.toFloat() / screenH.toFloat()
        val fov = if (cameraMode == CameraMode.CABIN) 66f else 54f
        Matrix.perspectiveM(projMat, 0, fov, aspect, 0.15f, 260f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowNs = System.nanoTime()
        val dt = ((nowNs - lastFrameNs) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        lastFrameNs = nowNs

        // Frame 0 swaps an instant clear frame so SurfaceSyncGroup marks SurfaceView ready in <5ms
        if (frameCounter == 0) {
            frameCounter++
            GLES30.glViewport(0, 0, screenW, screenH)
            GLES30.glClearColor(0.043f, 0.071f, 0.110f, 1f)
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
            return
        }
        if (!sceneInitialized) {
            initScene()
            lastFrameNs = System.nanoTime()
            return
        }
        frameCounter++

        if (pendingResetField) {
            pendingResetField = false
            textures.resetField()
            physics.setStatus("Field Reset")
        }

        if (pendingQualityRebuild) {
            pendingQualityRebuild = false
            appliedQuality = settings.graphicsQuality
            terrainMesh.release()
            terrainMesh = MeshBuilder.createTerrainGrid(worldSize = 150f, segments = appliedQuality.terrainSegments)
            createShadowFbo(appliedQuality.shadowSize)
        }

        // Simulation step
        if (!isPaused) {
            totalTimeSec += dt
            if (!isMenuShowcase) {
                physics.update(dt, input, textures, particles)
            } else {
                // Gentle live idling exhaust smoke in menu showcase
                physics.update(dt * 0.4f, ControlInput(), textures, particles)
            }
            particles.update(dt, appliedQuality.maxParticles)
            textures.uploadIfDirty()
        }

        // Sync synthesized PCM audio engine with live tractor state
        audio.rpm = physics.rpm
        audio.load = physics.engineLoad
        audio.hornOn = !isPaused && !isMenuShowcase && input.hornPressed
        audio.musicOn = !isPaused && physics.musicOn
        audio.reversing = !isPaused && !isMenuShowcase && physics.gear == Gear.REVERSE
        audio.indicatorBlink = physics.signalBlinkOn

        // Update camera matrices
        val aspect = screenW.toFloat() / screenH.toFloat()
        val fov = if (cameraMode == CameraMode.CABIN && !isMenuShowcase) 68f else 54f
        Matrix.perspectiveM(projMat, 0, fov, aspect, 0.15f, 260f)
        updateCamera(dt)
        Matrix.multiplyMM(viewProjMat, 0, projMat, 0, viewMat, 0)

        // Build VP without translation for infinite HDRI sky dome
        val viewNoTrans = viewMat.copyOf()
        viewNoTrans[12] = 0f; viewNoTrans[13] = 0f; viewNoTrans[14] = 0f
        Matrix.multiplyMM(vpNoTransMat, 0, projMat, 0, viewNoTrans, 0)

        val lighting = settings.lightingPreset
        val sunLen = kotlin.math.sqrt(lighting.sunDirX * lighting.sunDirX + lighting.sunDirY * lighting.sunDirY + lighting.sunDirZ * lighting.sunDirZ)
        val sunX = lighting.sunDirX / sunLen
        val sunY = lighting.sunDirY / sunLen
        val sunZ = lighting.sunDirZ / sunLen

        // =====================================================================
        // PASS 1: DIRECTIONAL SUN SHADOW MAP FBO
        // =====================================================================
        val shadowCenterX = physics.x
        val shadowCenterZ = physics.z
        val orthoHalf = 26f
        Matrix.orthoM(lightProjMat, 0, -orthoHalf, orthoHalf, -orthoHalf, orthoHalf, 1f, 95f)
        Matrix.setLookAtM(
            lightViewMat, 0,
            shadowCenterX + sunX * 42f, sunY * 42f, shadowCenterZ + sunZ * 42f,
            shadowCenterX, 0f, shadowCenterZ,
            0f, 1f, 0f,
        )
        Matrix.multiplyMM(lightSpaceMat, 0, lightProjMat, 0, lightViewMat, 0)
        drawCtx.lightSpaceMat = lightSpaceMat

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shadowFbo)
        GLES30.glViewport(0, 0, currentShadowSize, currentShadowSize)
        GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT)
        GLES30.glUseProgram(shadowProgram)
        GLES30.glCullFace(GLES30.GL_FRONT) // reduces shadow acne
        drawCtx.shadowPass = true
        renderSceneObjects()
        GLES30.glCullFace(GLES30.GL_BACK)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)

        // =====================================================================
        // PASS 2: MAIN VIEWPORT — DISPLACEMENT TERRAIN, PBR, HDRI SKY, PARTICLES
        // =====================================================================
        GLES30.glViewport(0, 0, screenW, screenH)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        // Bind common HDRI (unit 0) & Shadow Map (unit 1)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.hdriSkyTex)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowTex)

        // 2A. Displacement-mapped PBR agricultural terrain
        drawTerrain(lighting, sunX, sunY, sunZ)

        // 2B. Cook-Torrance PBR tractor, 6 farming implements & Punjab farm surroundings
        GLES30.glUseProgram(pbrProgram)
        GLES30.glUniformMatrix4fv(uPbrVP, 1, false, viewProjMat, 0)
        GLES30.glUniformMatrix4fv(uPbrLightSpace, 1, false, lightSpaceMat, 0)
        GLES30.glUniform1i(uPbrHdri, 0)
        GLES30.glUniform1i(uPbrShadow, 1)
        GLES30.glUniform3f(uPbrCamPos, camX, camY, camZ)
        GLES30.glUniform3f(uPbrSunDir, sunX, sunY, sunZ)
        GLES30.glUniform3f(uPbrSunColor, lighting.sunColorR, lighting.sunColorG, lighting.sunColorB)
        GLES30.glUniform1f(uPbrSunInt, lighting.sunIntensity)
        GLES30.glUniform3f(uPbrFog, lighting.fogR, lighting.fogG, lighting.fogB)
        GLES30.glUniform1f(uPbrExposure, lighting.exposure)
        GLES30.glUniform1f(uPbrAmbient, lighting.ambientStrength)

        drawCtx.shadowPass = false
        renderSceneObjects()

        // 2C. HDRI Equirectangular Sky Dome (rendered last with LEQUAL at depth=1.0 for zero overdraw!)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glDepthFunc(GLES30.GL_LEQUAL)
        GLES30.glUseProgram(skyProgram)
        GLES30.glUniformMatrix4fv(uSkyVPNoTrans, 1, false, vpNoTransMat, 0)
        GLES30.glUniform1i(uSkyHdri, 0)
        GLES30.glUniform3f(uSkySunDir, sunX, sunY, sunZ)
        GLES30.glUniform3f(uSkySunColor, lighting.sunColorR, lighting.sunColorG, lighting.sunColorB)
        GLES30.glUniform3f(uSkyTint, lighting.skyTintR, lighting.skyTintG, lighting.skyTintB)
        GLES30.glUniform3f(uSkyFog, lighting.fogR, lighting.fogG, lighting.fogB)
        GLES30.glUniform1f(uSkyExposure, lighting.exposure)
        skySphere.draw()
        GLES30.glEnable(GLES30.GL_CULL_FACE)

        // 2D. Soft alpha particles (exhaust smoke, dust clouds, water spray)
        particles.draw(particleProgram, uPartVP, uPartScale, viewProjMat, screenH)

        // Emit throttled HUD telemetry (~20 Hz)
        hudEmitTimer += dt
        if (hudEmitTimer >= 0.05f) {
            hudEmitTimer = 0f
            val hitched = physics.hitchedEquipment
            onHudUpdate(
                HudSnapshot(
                    speedKmh = kotlin.math.abs(physics.speedMs) * 3.6f,
                    rpm = physics.rpm,
                    gear = physics.gear,
                    range = physics.range,
                    fuelPercent = physics.fuelPercent,
                    fieldCoveragePercent = textures.getCoveragePercent(),
                    engineLoad = physics.engineLoad,
                    steeringAngleDeg = Math.toDegrees(physics.steerAngleRad.toDouble()).toFloat(),
                    cameraMode = cameraMode,
                    headlightsOn = physics.headlightsOn,
                    signalState = physics.signalState,
                    signalBlinkOn = physics.signalBlinkOn,
                    musicOn = physics.musicOn,
                    hitchedEquipment = hitched?.type,
                    nearbyEquipment = physics.nearbyEquipment?.type,
                    equipmentLowered = hitched?.isLowered == true,
                    ptoActive = hitched?.ptoActive == true,
                    tipTargetUp = (hitched?.tipTarget ?: 0f) > 5f,
                    sprayActive = hitched?.sprayActive == true,
                    isBraking = input.brake > 0.1f,
                    statusMessage = physics.statusMessage,
                    statusMessageId = physics.statusMessageId,
                    graphicsQuality = settings.graphicsQuality,
                    lightingPreset = settings.lightingPreset,
                    steeringMode = settings.steeringMode,
                    audioEnabled = settings.audioEnabled,
                )
            )
        }
    }

    private fun renderSceneObjects() {
        drawCtx.reset()

        // 1. Hero Tractor: NEW HOLLAND 007
        drawCtx.push()
        drawCtx.translate(physics.x, 0f, physics.z)
        drawCtx.rotateY(Math.toDegrees(physics.yaw.toDouble()).toFloat())
        tractorGeo.draw(
            ctx = drawCtx,
            steerAngleDeg = Math.toDegrees(physics.steerAngleRad.toDouble()).toFloat(),
            rearWheelAngleDeg = physics.rearWheelAngleDeg,
            frontWheelAngleDeg = physics.frontWheelAngleDeg,
            throttle = input.throttle,
            brake = input.brake,
            gear = physics.gear,
            range = physics.range,
            headlightsOn = physics.headlightsOn,
            signalState = physics.signalState,
            blinkOn = physics.signalBlinkOn,
            musicOn = physics.musicOn,
            hitchLift = physics.hitchLift,
            ptoAngleDeg = physics.ptoAngleDeg,
            timeSec = totalTimeSec,
            engineRpmNorm = ((physics.rpm - 750f) / 1900f).coerceIn(0f, 1f),
        )
        drawCtx.pop()

        // 2. All 6 farming implements (hitched + parked around farmyard)
        for (eq in physics.equipment) {
            equipmentGeo.draw(drawCtx, eq, physics.signalBlinkOn, physics.headlightsOn)
        }

        // 3. Pulsing golden hitch target marker ring over nearby connectable equipment
        if (!drawCtx.shadowPass) {
            physics.nearbyEquipment?.let { nearby ->
                worldGeo.drawHitchMarker(drawCtx, nearby.x, nearby.z, totalTimeSec)
            }
        }

        // 4. Indian Punjab agricultural surroundings
        worldGeo.draw(drawCtx, totalTimeSec, appliedQuality.drawTreesDetail)
    }

    private fun drawTerrain(lighting: LightingPreset, sunX: Float, sunY: Float, sunZ: Float) {
        GLES30.glUseProgram(terrainProgram)
        GLES30.glUniformMatrix4fv(uTerModel, 1, false, identityMat, 0)
        GLES30.glUniformMatrix4fv(uTerVP, 1, false, viewProjMat, 0)
        GLES30.glUniformMatrix4fv(uTerLightSpace, 1, false, lightSpaceMat, 0)

        // Texture bindings
        GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.displacementTex)
        GLES30.glUniform1i(uTerDispMap, 2)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE3)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.stateTex)
        GLES30.glUniform1i(uTerStateMap, 3)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE4)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.soilAlbedoTex)
        GLES30.glUniform1i(uTerSoilTex, 4)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE5)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.grassAlbedoTex)
        GLES30.glUniform1i(uTerGrassTex, 5)

        GLES30.glUniform1i(uTerHdri, 0)
        GLES30.glUniform1i(uTerShadowMap, 1)

        GLES30.glUniform1f(uTerWorldSize, 150f)
        GLES30.glUniform1f(uTerFieldHalf, TractorPhysics.FIELD_HALF_SIZE)
        GLES30.glUniform1f(uTerDispScale, 0.42f) // Pronounced real displacement furrows!
        GLES30.glUniform3f(uTerCamPos, camX, camY, camZ)
        GLES30.glUniform3f(uTerSunDir, sunX, sunY, sunZ)
        GLES30.glUniform3f(uTerSunColor, lighting.sunColorR, lighting.sunColorG, lighting.sunColorB)
        GLES30.glUniform1f(uTerSunInt, lighting.sunIntensity)
        GLES30.glUniform3f(uTerFog, lighting.fogR, lighting.fogG, lighting.fogB)
        GLES30.glUniform1f(uTerExposure, lighting.exposure)
        GLES30.glUniform1f(uTerAmbient, lighting.ambientStrength)

        val fwdX = sin(physics.yaw); val fwdZ = cos(physics.yaw)
        GLES30.glUniform1i(uTerHeadOn, if (physics.headlightsOn) 1 else 0)
        GLES30.glUniform3f(uTerHeadPos, physics.x + fwdX * 1.75f, 1.32f, physics.z + fwdZ * 1.75f)
        GLES30.glUniform3f(uTerHeadDir, fwdX, -0.22f, fwdZ)

        terrainMesh.draw()
    }

    private fun updateCamera(dt: Float) {
        val fwdX = sin(physics.yaw)
        val fwdZ = cos(physics.yaw)
        val rightX = cos(physics.yaw)
        val rightZ = -sin(physics.yaw)

        val tx: Float
        val ty: Float
        val tz: Float
        val lx: Float
        val ly: Float
        val lz: Float

        if (isMenuShowcase) {
            val orbit = totalTimeSec * 0.16f + 0.65f
            tx = physics.x + sin(orbit) * 7.8f
            ty = 2.6f + sin(totalTimeSec * 0.28f) * 0.25f
            tz = physics.z + cos(orbit) * 7.8f
            lx = physics.x
            ly = 1.45f
            lz = physics.z
        } else {
            val pitchOffset = userOrbitPitch.coerceIn(-0.25f, 0.75f)
            val zoomOffset = userZoom.coerceIn(-3.0f, 8.0f)

            when (cameraMode) {
                CameraMode.OUTSIDE -> {
                    val dist = (7.8f + zoomOffset).coerceIn(4.2f, 16f)
                    val orbitYaw = physics.yaw + userOrbitYaw
                    tx = physics.x - sin(orbitYaw) * dist
                    ty = (3.2f + pitchOffset * 5.2f).coerceIn(1.3f, 9.5f)
                    tz = physics.z - cos(orbitYaw) * dist
                    lx = physics.x + fwdX * 1.4f
                    ly = 1.45f
                    lz = physics.z + fwdZ * 1.4f
                }
                CameraMode.CABIN -> {
                    // Authentic Driver POV seated right behind the New Holland steering wheel under Chhatri!
                    val headX = physics.x - fwdX * 0.80f
                    val headY = 2.02f
                    val headZ = physics.z - fwdZ * 0.80f
                    val lookYaw = physics.yaw + userOrbitYaw.coerceIn(-1.6f, 1.6f)
                    tx = headX
                    ty = headY
                    tz = headZ
                    lx = headX + sin(lookYaw) * 8.0f
                    ly = headY - 1.15f + pitchOffset * 4.5f
                    lz = headZ + cos(lookYaw) * 8.0f
                }
                CameraMode.FRONT -> {
                    val dist = (6.6f + zoomOffset).coerceIn(3.8f, 14f)
                    val frontYaw = physics.yaw + userOrbitYaw
                    tx = physics.x + sin(frontYaw) * dist + rightX * 1.2f
                    ty = (2.1f + pitchOffset * 4.0f).coerceIn(1.0f, 7.5f)
                    tz = physics.z + cos(frontYaw) * dist + rightZ * 1.2f
                    lx = physics.x
                    ly = 1.42f
                    lz = physics.z
                }
                CameraMode.REAR -> {
                    // Great for hitching & watching rotavator / plough / water tanker work!
                    val dist = (5.4f + zoomOffset).coerceIn(3.2f, 13f)
                    val rearYaw = physics.yaw + userOrbitYaw
                    tx = physics.x + sin(rearYaw) * 2.2f + rightX * 0.6f
                    ty = (3.4f + pitchOffset * 4.5f).coerceIn(1.8f, 8.5f)
                    tz = physics.z + cos(rearYaw) * 2.2f + rightZ * 0.6f
                    lx = physics.x - fwdX * dist
                    ly = 0.72f
                    lz = physics.z - fwdZ * dist
                }
                CameraMode.ORBIT -> {
                    val dist = (9.0f + zoomOffset).coerceIn(4.5f, 18f)
                    val angle = physics.yaw + userOrbitYaw + totalTimeSec * 0.28f
                    tx = physics.x + sin(angle) * dist
                    ty = (3.6f + pitchOffset * 5.5f).coerceIn(1.3f, 10.5f)
                    tz = physics.z + cos(angle) * dist
                    lx = physics.x
                    ly = 1.45f
                    lz = physics.z
                }
            }
        }

        if (cameraMode == CameraMode.CABIN && !isMenuShowcase) {
            // Instant crisp seat mount with zero nauseating lag
            camX = tx; camY = ty; camZ = tz
            lookX = lx; lookY = ly; lookZ = lz
        } else {
            val smooth = (dt * 7.5f).coerceAtMost(1f)
            camX += (tx - camX) * smooth
            camY += (ty - camY) * smooth
            camZ += (tz - camZ) * smooth
            lookX += (lx - lookX) * smooth
            lookY += (ly - lookY) * smooth
            lookZ += (lz - lookZ) * smooth
        }
        Matrix.setLookAtM(viewMat, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
    }

    private fun createShadowFbo(size: Int) {
        if (shadowFbo != 0) {
            GLES30.glDeleteFramebuffers(1, intArrayOf(shadowFbo), 0)
            GLES30.glDeleteTextures(1, intArrayOf(shadowTex), 0)
        }
        currentShadowSize = size
        val texArr = IntArray(1)
        GLES30.glGenTextures(1, texArr, 0)
        shadowTex = texArr[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowTex)
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D, 0, GLES30.GL_DEPTH_COMPONENT24,
            size, size, 0, GLES30.GL_DEPTH_COMPONENT, GLES30.GL_UNSIGNED_INT, null,
        )
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)

        val fboArr = IntArray(1)
        GLES30.glGenFramebuffers(1, fboArr, 0)
        shadowFbo = fboArr[0]
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shadowFbo)
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT, GLES30.GL_TEXTURE_2D, shadowTex, 0)
        GLES30.glDrawBuffers(1, intArrayOf(GLES30.GL_NONE), 0)
        GLES30.glReadBuffer(GLES30.GL_NONE)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
    }

    private fun cacheUniforms() {
        drawCtx.uLightMVP = GLES30.glGetUniformLocation(shadowProgram, "uLightMVP")

        uSkyVPNoTrans = GLES30.glGetUniformLocation(skyProgram, "uVPNoTrans")
        uSkyHdri = GLES30.glGetUniformLocation(skyProgram, "uHdriMap")
        uSkySunDir = GLES30.glGetUniformLocation(skyProgram, "uSunDir")
        uSkySunColor = GLES30.glGetUniformLocation(skyProgram, "uSunColor")
        uSkyTint = GLES30.glGetUniformLocation(skyProgram, "uSkyTint")
        uSkyFog = GLES30.glGetUniformLocation(skyProgram, "uFogColor")
        uSkyExposure = GLES30.glGetUniformLocation(skyProgram, "uExposure")

        uTerModel = GLES30.glGetUniformLocation(terrainProgram, "uModel")
        uTerVP = GLES30.glGetUniformLocation(terrainProgram, "uViewProj")
        uTerLightSpace = GLES30.glGetUniformLocation(terrainProgram, "uLightSpace")
        uTerDispMap = GLES30.glGetUniformLocation(terrainProgram, "uDisplacementMap")
        uTerStateMap = GLES30.glGetUniformLocation(terrainProgram, "uStateMap")
        uTerSoilTex = GLES30.glGetUniformLocation(terrainProgram, "uSoilTex")
        uTerGrassTex = GLES30.glGetUniformLocation(terrainProgram, "uGrassTex")
        uTerHdri = GLES30.glGetUniformLocation(terrainProgram, "uHdriMap")
        uTerShadowMap = GLES30.glGetUniformLocation(terrainProgram, "uShadowMap")
        uTerWorldSize = GLES30.glGetUniformLocation(terrainProgram, "uWorldSize")
        uTerFieldHalf = GLES30.glGetUniformLocation(terrainProgram, "uFieldHalfSize")
        uTerDispScale = GLES30.glGetUniformLocation(terrainProgram, "uDispScale")
        uTerCamPos = GLES30.glGetUniformLocation(terrainProgram, "uCameraPos")
        uTerSunDir = GLES30.glGetUniformLocation(terrainProgram, "uSunDir")
        uTerSunColor = GLES30.glGetUniformLocation(terrainProgram, "uSunColor")
        uTerSunInt = GLES30.glGetUniformLocation(terrainProgram, "uSunIntensity")
        uTerFog = GLES30.glGetUniformLocation(terrainProgram, "uFogColor")
        uTerExposure = GLES30.glGetUniformLocation(terrainProgram, "uExposure")
        uTerAmbient = GLES30.glGetUniformLocation(terrainProgram, "uAmbientStrength")
        uTerHeadOn = GLES30.glGetUniformLocation(terrainProgram, "uHeadlightsOn")
        uTerHeadPos = GLES30.glGetUniformLocation(terrainProgram, "uHeadlightPos")
        uTerHeadDir = GLES30.glGetUniformLocation(terrainProgram, "uHeadlightDir")

        drawCtx.uModel = GLES30.glGetUniformLocation(pbrProgram, "uModel")
        drawCtx.uNormalMat = GLES30.glGetUniformLocation(pbrProgram, "uNormalMat")
        drawCtx.uAlbedo = GLES30.glGetUniformLocation(pbrProgram, "uAlbedo")
        drawCtx.uMetallic = GLES30.glGetUniformLocation(pbrProgram, "uMetallic")
        drawCtx.uRoughness = GLES30.glGetUniformLocation(pbrProgram, "uRoughness")
        drawCtx.uEmissive = GLES30.glGetUniformLocation(pbrProgram, "uEmissive")
        drawCtx.uClearcoat = GLES30.glGetUniformLocation(pbrProgram, "uClearcoat")
        drawCtx.uUseTex = GLES30.glGetUniformLocation(pbrProgram, "uUseTex")
        drawCtx.uAlbedoTex = GLES30.glGetUniformLocation(pbrProgram, "uAlbedoTex")
        drawCtx.uAlpha = GLES30.glGetUniformLocation(pbrProgram, "uAlpha")

        uPbrVP = GLES30.glGetUniformLocation(pbrProgram, "uViewProj")
        uPbrLightSpace = GLES30.glGetUniformLocation(pbrProgram, "uLightSpace")
        uPbrHdri = GLES30.glGetUniformLocation(pbrProgram, "uHdriMap")
        uPbrShadow = GLES30.glGetUniformLocation(pbrProgram, "uShadowMap")
        uPbrCamPos = GLES30.glGetUniformLocation(pbrProgram, "uCameraPos")
        uPbrSunDir = GLES30.glGetUniformLocation(pbrProgram, "uSunDir")
        uPbrSunColor = GLES30.glGetUniformLocation(pbrProgram, "uSunColor")
        uPbrSunInt = GLES30.glGetUniformLocation(pbrProgram, "uSunIntensity")
        uPbrFog = GLES30.glGetUniformLocation(pbrProgram, "uFogColor")
        uPbrExposure = GLES30.glGetUniformLocation(pbrProgram, "uExposure")
        uPbrAmbient = GLES30.glGetUniformLocation(pbrProgram, "uAmbientStrength")

        uPartVP = GLES30.glGetUniformLocation(particleProgram, "uViewProj")
        uPartScale = GLES30.glGetUniformLocation(particleProgram, "uPixelScale")
    }
}
