package com.example.engine

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.CarCatalog
import com.example.data.CameraMode
import com.example.data.IranEnvironment
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

enum class RenderSceneMode {
    SHOWROOM,
    RACE,
}

class GameRenderer(
    private val sim: GameSimulation,
    @Volatile var sceneMode: RenderSceneMode = RenderSceneMode.RACE,
    private val context: Context? = null,
) : GLSurfaceView.Renderer {

    private lateinit var litShader: ShaderProgram
    private lateinit var skyShader: ShaderProgram
    private var texShader: ShaderProgram? = null

    // Shader locations
    private var uMvp = 0; private var uModel = 0; private var uNormal = 0
    private var uSunDir = 0; private var uSunColor = 0; private var uSkyColor = 0
    private var uGroundBounce = 0; private var uFogColor = 0; private var uCameraPos = 0
    private var uFogDensity = 0; private var uSunIntensity = 0; private var uAmbientIntensity = 0
    private var uSpecularStrength = 0
    private var aPos = 0; private var aNormal = 0; private var aColor = 0; private var aEmissive = 0

    private var skyPos = 0
    private var skyTop = 0; private var skyHorizon = 0; private var skySun = 0
    private var skySunPos = 0; private var skyHorizonY = 0

    private var tMvp = 0; private var tModel = 0; private var tTex = 0
    private var tFogColor = 0; private var tCamPos = 0; private var tFogDensity = 0
    private var tEmissive = 0; private var tPos = 0; private var tUv = 0

    private lateinit var skyQuad: FloatBuffer
    private var signTextures: PersianSignRenderer.TextureBank? = null
    private var shadowTexId: Int = 0
    private var shadowQuadBuf: FloatBuffer? = null
    private var pedestrianMeshes: List<PedestrianMeshFactory.PedestrianParts>? = null

    // Matrices
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val normalMatrix = FloatArray(9)

    // Cached world meshes per environment (lazily built on demand for instant first frame)
    private var loadedEnv: IranEnvironment? = null
    private var roadMesh: GpuMesh? = null
    private var propMesh: GpuMesh? = null
    private var mountainSnowMesh: GpuMesh? = null
    private var mountainGreenMesh: GpuMesh? = null
    private var mountainDesertMesh: GpuMesh? = null
    private var miladMesh: GpuMesh? = null
    private var gantryMesh: GpuMesh? = null
    private var coinMesh: GpuMesh? = null
    private var nitroCanMesh: GpuMesh? = null
    private var turntableMesh: GpuMesh? = null
    private var flameMesh: GpuMesh? = null

    // Player car cached mesh key
    private var playerGeoKey: String = ""
    private var playerGeo: CarMeshFactory.CarGeometry? = null

    // Traffic car mesh cache keyed by "presetIdx_hex"
    private val trafficCache = HashMap<String, CarMeshFactory.CarGeometry>()

    // Showroom interactive rotation state
    @Volatile var showroomYawDeg: Float = 28f
    @Volatile var showroomAutoRotate: Boolean = true
    @Volatile var cameraMode: CameraMode = CameraMode.CHASE
    @Volatile var showroomCarKey: String = "pride_131|white|stock|0.2"
    @Volatile var showroomEnv: IranEnvironment = IranEnvironment.TEHRAN_HEMMAT

    private var lastFrameNs = System.nanoTime()
    private var screenAspect = 1f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.043f, 0.071f, 0.114f, 1.0f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        litShader = ShaderProgram(ShaderProgram.LIT_VERTEX_SHADER, ShaderProgram.LIT_FRAGMENT_SHADER)
        uMvp = litShader.uniform("uMvpMatrix")
        uModel = litShader.uniform("uModelMatrix")
        uNormal = litShader.uniform("uNormalMatrix")
        uSunDir = litShader.uniform("uSunDir")
        uSunColor = litShader.uniform("uSunColor")
        uSkyColor = litShader.uniform("uSkyColor")
        uGroundBounce = litShader.uniform("uGroundBounce")
        uFogColor = litShader.uniform("uFogColor")
        uCameraPos = litShader.uniform("uCameraPos")
        uFogDensity = litShader.uniform("uFogDensity")
        uSunIntensity = litShader.uniform("uSunIntensity")
        uAmbientIntensity = litShader.uniform("uAmbientIntensity")
        uSpecularStrength = litShader.uniform("uSpecularStrength")
        aPos = litShader.attrib("aPosition")
        aNormal = litShader.attrib("aNormal")
        aColor = litShader.attrib("aColor")
        aEmissive = litShader.attrib("aEmissive")

        skyShader = ShaderProgram(ShaderProgram.SKY_VERTEX_SHADER, ShaderProgram.SKY_FRAGMENT_SHADER)
        skyPos = skyShader.attrib("aPos")
        skyTop = skyShader.uniform("uTopColor")
        skyHorizon = skyShader.uniform("uHorizonColor")
        skySun = skyShader.uniform("uSunColor")
        skySunPos = skyShader.uniform("uSunPos")
        skyHorizonY = skyShader.uniform("uHorizonY")

        // Reset lazily initialized sign shader & textures so showroom startup stays instant
        texShader = null
        signTextures?.release()
        signTextures = null
        if (shadowTexId != 0) {
            GLES20.glDeleteTextures(1, intArrayOf(shadowTexId), 0)
            shadowTexId = 0
        }
        pedestrianMeshes = null

        val quadVerts = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
        skyQuad = ByteBuffer.allocateDirect(quadVerts.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(quadVerts)
                position(0)
            }

        loadedEnv = null
        roadMesh = null
        propMesh = null
        mountainSnowMesh = null
        mountainGreenMesh = null
        mountainDesertMesh = null
        miladMesh = null
        gantryMesh = null
        coinMesh = null
        nitroCanMesh = null
        turntableMesh = null
        flameMesh = null
        playerGeoKey = ""
        trafficCache.clear()
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        screenAspect = if (height > 0) width.toFloat() / height.toFloat() else 1f
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now

        if (sceneMode == RenderSceneMode.RACE) {
            sim.step(dt)
            renderRaceScene()
        } else {
            if (showroomAutoRotate) {
                showroomYawDeg = (showroomYawDeg + dt * 22f) % 360f
            }
            renderShowroomScene()
        }
    }

    private fun ensureEnvLoaded(env: IranEnvironment) {
        if (loadedEnv == env && roadMesh != null && propMesh != null) return
        loadedEnv = env
        roadMesh = WorldMeshFactory.buildRoadSegment(env)
        propMesh = WorldMeshFactory.buildSidePropBlock(env)
    }

    private fun getMilad(): GpuMesh = miladMesh ?: WorldMeshFactory.buildMiladTower().also { miladMesh = it }
    private fun getMountainSnow(): GpuMesh = mountainSnowMesh ?: WorldMeshFactory.buildMountainPeak(snowy = true, desertDune = false).also { mountainSnowMesh = it }
    private fun getMountainGreen(): GpuMesh = mountainGreenMesh ?: WorldMeshFactory.buildMountainPeak(snowy = false, desertDune = false).also { mountainGreenMesh = it }
    private fun getMountainDesert(): GpuMesh = mountainDesertMesh ?: WorldMeshFactory.buildMountainPeak(snowy = false, desertDune = true).also { mountainDesertMesh = it }
    private fun getGantry(): GpuMesh = gantryMesh ?: WorldMeshFactory.buildHighwayGantry().also { gantryMesh = it }
    private fun getCoin(): GpuMesh = coinMesh ?: WorldMeshFactory.buildCoin().also { coinMesh = it }
    private fun getNitroCan(): GpuMesh = nitroCanMesh ?: WorldMeshFactory.buildNitroCan().also { nitroCanMesh = it }
    private fun getTurntable(): GpuMesh = turntableMesh ?: WorldMeshFactory.buildTurntable().also { turntableMesh = it }
    private fun getFlame(): GpuMesh = flameMesh ?: WorldMeshFactory.buildNitroFlame().also { flameMesh = it }
    private fun getPedestrians(): List<PedestrianMeshFactory.PedestrianParts> =
        pedestrianMeshes ?: PedestrianMeshFactory.outfits.map { PedestrianMeshFactory.buildPedestrian(it) }
            .also { pedestrianMeshes = it }

    private fun getOrBuildPlayerGeo(): CarMeshFactory.CarGeometry {
        val key = if (sceneMode == RenderSceneMode.SHOWROOM) {
            showroomCarKey
        } else {
            val st = sim.playerCarState
            "${sim.playerSpec.id}|${st.paintId}|${st.rimId}|${st.rideHeightLower}"
        }
        val cached = playerGeo
        if (cached != null && key == playerGeoKey) return cached
        val parts = key.split("|")
        val spec = CarCatalog.carById(parts.getOrNull(0) ?: "pride_131")
        val paint = CarCatalog.paintById(parts.getOrNull(1) ?: spec.defaultPaintId)
        val rim = CarCatalog.rimById(parts.getOrNull(2) ?: "stock")
        val lower = parts.getOrNull(3)?.toFloatOrNull() ?: 0.2f
        val built = CarMeshFactory.buildCar(spec, paint, rim, lower, isPlayer = true)
        playerGeo = built
        playerGeoKey = key
        return built
    }

    private fun getOrBuildTrafficGeo(presetIdx: Int, paintHex: Long): CarMeshFactory.CarGeometry {
        val key = "${presetIdx}_$paintHex"
        trafficCache[key]?.let { return it }
        val preset = GameSimulation.TRAFFIC_PRESETS[presetIdx]
        val spec = CarCatalog.cars.first().copy(
            bodyType = preset.bodyType,
            width = preset.width,
            length = preset.length,
            height = preset.height,
        )
        val paint = com.example.data.CarPaint("t", "", paintHex, 0, 0.3f)
        val rim = CarCatalog.rims.first()
        val geo = CarMeshFactory.buildCar(spec, paint, rim, 0f, isPlayer = false)
        trafficCache[key] = geo
        return geo
    }

    private fun drawSky(env: IranEnvironment, horizonY: Float, sunX: Float, sunY: Float) {
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        skyShader.use()
        val (tr, tg, tb) = hexToRgb(env.skyTopHex)
        val (hr, hg, hb) = hexToRgb(env.skyHorizonHex)
        GLES20.glUniform3f(skyTop, tr, tg, tb)
        GLES20.glUniform3f(skyHorizon, hr, hg, hb)
        val sunR = if (env == IranEnvironment.CHALUS_ROAD) 1.0f else 1.0f
        val sunG = if (env == IranEnvironment.CHALUS_ROAD) 0.96f else 0.78f
        val sunB = if (env == IranEnvironment.CHALUS_ROAD) 0.85f else 0.45f
        GLES20.glUniform3f(skySun, sunR, sunG, sunB)
        GLES20.glUniform2f(skySunPos, sunX, sunY)
        GLES20.glUniform1f(skyHorizonY, horizonY)
        skyQuad.position(0)
        GLES20.glVertexAttribPointer(skyPos, 2, GLES20.GL_FLOAT, false, 0, skyQuad)
        GLES20.glEnableVertexAttribArray(skyPos)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    }

    private fun applyLitUniforms(
        env: IranEnvironment,
        camX: Float, camY: Float, camZ: Float,
        fogDensity: Float,
        specular: Float,
    ) {
        litShader.use()
        val (fr, fg, fb) = hexToRgb(env.fogHex)
        val (sr, sg, sb) = hexToRgb(env.skyHorizonHex)
        val (gr, gg, gb) = hexToRgb(env.groundHex)
        GLES20.glUniform3f(uSunDir, env.sunDirX, env.sunDirY, env.sunDirZ)
        if (env == IranEnvironment.CHALUS_ROAD) {
            GLES20.glUniform3f(uSunColor, 1.0f, 0.97f, 0.90f)
        } else {
            GLES20.glUniform3f(uSunColor, 1.0f, 0.82f, 0.56f)
        }
        GLES20.glUniform3f(uSkyColor, sr * 0.72f + 0.25f, sg * 0.72f + 0.25f, sb * 0.72f + 0.30f)
        GLES20.glUniform3f(uGroundBounce, gr * 0.55f + 0.08f, gg * 0.55f + 0.08f, gb * 0.55f + 0.08f)
        GLES20.glUniform3f(uFogColor, fr, fg, fb)
        GLES20.glUniform3f(uCameraPos, camX, camY, camZ)
        GLES20.glUniform1f(uFogDensity, fogDensity)
        GLES20.glUniform1f(uSunIntensity, env.sunIntensity)
        GLES20.glUniform1f(uAmbientIntensity, env.ambientIntensity)
        GLES20.glUniform1f(uSpecularStrength, specular)
    }

    private fun renderRaceScene() {
        val env = sim.env
        ensureEnvLoaded(env)

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        drawSky(
            env = env,
            horizonY = 0.54f,
            sunX = if (env == IranEnvironment.TEHRAN_HEMMAT) 0.72f else if (env == IranEnvironment.MARANJAB_DESERT) 0.50f else 0.28f,
            sunY = if (env == IranEnvironment.CHALUS_ROAD) 0.80f else 0.62f,
        )

        val shake = sim.cameraShake
        val sx = if (shake > 0.001f) sin(sim.worldTime * 48f) * shake else 0f
        val sy = if (shake > 0.001f) cos(sim.worldTime * 61f) * shake * 0.6f else 0f

        val baseFov = if (screenAspect < 0.75f) 66f else 56f
        val fov = baseFov + (if (sim.nitroActive) 11f else 0f) + (sim.playerSpeedMs / 75f) * 6f
        Matrix.perspectiveM(projMatrix, 0, fov, screenAspect, 0.4f, 360f)

        val camX: Float; val camY: Float; val camZ: Float
        val lookX: Float; val lookY: Float; val lookZ: Float
        when (cameraMode) {
            CameraMode.CHASE -> {
                camX = sim.playerX * 0.82f + sx
                camY = 3.25f + sy
                camZ = 7.4f
                lookX = sim.playerX * 0.88f
                lookY = 1.05f
                lookZ = -18f
            }
            CameraMode.SPORT -> {
                camX = sim.playerX * 0.90f + sx
                camY = 2.15f + sy
                camZ = 5.4f
                lookX = sim.playerX * 0.94f
                lookY = 0.95f
                lookZ = -22f
            }
            CameraMode.HOOD -> {
                camX = sim.playerX + sx * 0.5f
                camY = 1.24f + sy * 0.5f
                camZ = -0.35f
                lookX = sim.playerX - sim.playerYaw * 12f
                lookY = 0.95f
                lookZ = -32f
            }
        }

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        applyLitUniforms(env, camX, camY, camZ, fogDensity = 0.0056f, specular = 0.25f)

        // Distant Iranian Horizon Landmarks
        when (env) {
            IranEnvironment.TEHRAN_HEMMAT -> {
                drawMesh(getMilad(), 56f, -4f, -210f, 0f, 0f, 0f, 0.92f)
                drawMesh(getMountainSnow(), -70f, -6f, -245f, 0f, 18f, 0f, 1.35f)
                drawMesh(getMountainSnow(), 20f, -8f, -255f, 0f, 45f, 0f, 1.1f)
                drawMesh(getMountainSnow(), 115f, -6f, -238f, 0f, -22f, 0f, 1.25f)
            }
            IranEnvironment.CHALUS_ROAD -> {
                drawMesh(getMountainGreen(), -78f, -6f, -220f, 0f, 25f, 0f, 1.55f)
                drawMesh(getMountainGreen(), 72f, -6f, -235f, 0f, -15f, 0f, 1.45f)
                drawMesh(getMountainSnow(), -5f, -10f, -270f, 0f, 12f, 0f, 1.35f)
            }
            IranEnvironment.MARANJAB_DESERT -> {
                drawMesh(getMountainDesert(), -68f, -4f, -210f, 0f, 10f, 0f, 1.5f)
                drawMesh(getMountainDesert(), 68f, -4f, -225f, 0f, -20f, 0f, 1.6f)
            }
        }

        // Repeating road & side prop segments (real-time distanceFloatNow eliminates any wrap pop!)
        val segLen = WorldMeshFactory.SEGMENT_LEN
        val scroll = sim.roadScrollZ
        val baseSegIdx = floor((sim.distanceFloatNow / segLen).toDouble()).toInt()
        val rMesh = roadMesh
        val pMesh = propMesh
        val peds = WorldMeshFactory.pedestrianPlacements(env)
        for (i in -1..5) {
            val z = -i * segLen + scroll
            val worldSegId = baseSegIdx + i
            if (rMesh != null) drawMesh(rMesh, 0f, 0f, z, 0f, 0f, 0f, 1f)
            if (pMesh != null) drawMesh(pMesh, 0f, 0f, z, 0f, 0f, 0f, 1f)
            if (env != IranEnvironment.MARANJAB_DESERT && (((worldSegId % 3) + 3) % 3 == 0)) {
                drawMesh(getGantry(), 0f, 0f, z, 0f, 0f, 0f, 1f)
            }
            // Animated pedestrians walking along both sidewalks
            if (peds.isNotEmpty() && i <= 3) {
                val pedList = getPedestrians()
                for (ped in peds) {
                    val walkCycle = sim.worldTime * ped.speed * 5.2f + ped.phase
                    val walkDrift = ((sim.worldTime * ped.speed * 0.85f + ped.phase * 2.1f) % 10f) - 5f
                    val pz = z + ped.z + walkDrift * ped.dirSign
                    if (pz < -135f || pz > 16f) continue
                    val swingDeg = sin(walkCycle) * 28f
                    val bobY = kotlin.math.abs(sin(walkCycle)) * 0.045f
                    val yaw = if (ped.dirSign > 0f) 0f else 180f
                    drawPedestrian(pedList[ped.outfitIndex % pedList.size], ped.x, 0.21f + bobY, pz, yaw, swingDeg)
                }
            }
        }

        // Collectible coins & nitro cans
        val spinAngle = (sim.worldTime * 165f) % 360f
        synchronized(sim.pickups) {
            for (p in sim.pickups) {
                if (p.collected || p.z < -190f || p.z > 14f) continue
                val bob = sin(sim.worldTime * 4f + p.id) * 0.16f
                if (p.isNitro) {
                    drawMesh(getNitroCan(), p.x, 1.05f + bob, p.z, 0f, spinAngle, 12f, 1.05f)
                } else {
                    drawMesh(getCoin(), p.x, 0.92f + bob, p.z, 0f, spinAngle, 0f, 1f)
                }
            }
        }

        // Traffic cars (glossy clearcoat specular!)
        GLES20.glUniform1f(uSpecularStrength, 1.05f)
        synchronized(sim.traffic) {
            for (car in sim.traffic) {
                if (car.z < -200f || car.z > 22f) continue
                val geo = getOrBuildTrafficGeo(car.specIndex, car.paintHex)
                val yaw = if (car.speed < 0f) 180f else 0f
                drawCar(geo, car.x, 0f, car.z, yaw, 0f, car.wheelAngle, braking = false, nitroFlame = false)
            }
        }

        // Player car (high-gloss clearcoat reflections!)
        if (cameraMode != CameraMode.HOOD) {
            GLES20.glUniform1f(uSpecularStrength, 1.35f)
            val pGeo = getOrBuildPlayerGeo()
            val yawDeg = Math.toDegrees(sim.playerYaw.toDouble()).toFloat()
            val rollDeg = Math.toDegrees(sim.playerRoll.toDouble()).toFloat()
            drawCar(
                geo = pGeo,
                x = sim.playerX,
                y = 0f,
                z = 0f,
                yawDeg = yawDeg,
                rollDeg = rollDeg,
                wheelSpinRad = sim.wheelSpin,
                braking = sim.brakePressed,
                nitroFlame = sim.nitroActive,
            )
        }

        // Draw soft dark radial oval contact shadows (immune to bright desert sunlight & specular!)
        val shadowShader = ensureTexShaderOnly()
        if (shadowShader != null) {
            drawRaceShadowsPass(env, camX, camY, camZ, shadowShader)
        }

        // Textured crisp Persian road signs, shopfronts, bus stops, and creator billboards
        val (shader, bank) = ensureSignRenderer()
        if (shader != null && bank != null) {
            drawPersianSignsPass(env, camX, camY, camZ, segLen, scroll, baseSegIdx, shader, bank)
        }
    }

    private fun ensureTexShaderOnly(): ShaderProgram? {
        return texShader ?: ShaderProgram(ShaderProgram.TEX_VERTEX_SHADER, ShaderProgram.TEX_FRAGMENT_SHADER).also {
            tMvp = it.uniform("uMvpMatrix")
            tModel = it.uniform("uModelMatrix")
            tTex = it.uniform("uTexture")
            tFogColor = it.uniform("uFogColor")
            tCamPos = it.uniform("uCameraPos")
            tFogDensity = it.uniform("uFogDensity")
            tEmissive = it.uniform("uEmissiveBoost")
            tPos = it.attrib("aPosition")
            tUv = it.attrib("aTexCoord")
            texShader = it
        }
    }

    private fun ensureShadowTexture(): Int {
        if (shadowTexId != 0) return shadowTexId
        val w = 128; val h = 128
        val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.shader = android.graphics.RadialGradient(
            w * 0.5f, h * 0.5f, w * 0.49f,
            intArrayOf(0xD804060A.toInt(), 0xB006080E.toInt(), 0x45080B12.toInt(), 0x00000000),
            floatArrayOf(0.0f, 0.52f, 0.80f, 1.0f),
            android.graphics.Shader.TileMode.CLAMP,
        )
        canvas.drawOval(android.graphics.RectF(4f, 4f, w - 4f, h - 4f), paint)
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        shadowTexId = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, shadowTexId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        android.opengl.GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        bmp.recycle()

        // Horizontal XZ plane quad facing +Y (outward CCW normal (0, 1, 0))
        val verts = floatArrayOf(
            -0.5f, 0f,  0.5f, 0f, 1f,
             0.5f, 0f,  0.5f, 1f, 1f,
             0.5f, 0f, -0.5f, 1f, 0f,
            -0.5f, 0f,  0.5f, 0f, 1f,
             0.5f, 0f, -0.5f, 1f, 0f,
            -0.5f, 0f, -0.5f, 0f, 0f,
        )
        shadowQuadBuf = ByteBuffer.allocateDirect(verts.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(verts)
                position(0)
            }
        return shadowTexId
    }

    private fun ensureSignRenderer(): Pair<ShaderProgram?, PersianSignRenderer.TextureBank?> {
        val ctx = context ?: return null to null
        val sh = ensureTexShaderOnly()
        val bank = signTextures ?: PersianSignRenderer.TextureBank(ctx.applicationContext).also {
            signTextures = it
        }
        return sh to bank
    }

    private fun renderShowroomScene() {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        drawSky(
            env = IranEnvironment.TEHRAN_HEMMAT,
            horizonY = 0.48f,
            sunX = 0.78f,
            sunY = 0.68f,
        )

        val fov = if (screenAspect < 0.75f) 46f else 38f
        Matrix.perspectiveM(projMatrix, 0, fov, screenAspect, 0.5f, 120f)
        val camDist = if (screenAspect < 0.75f) 8.4f else 6.6f
        val camX = 0f
        val camY = 1.88f
        val camZ = camDist
        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, 0f, 0.76f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        applyLitUniforms(
            env = IranEnvironment.TEHRAN_HEMMAT,
            camX = camX,
            camY = camY,
            camZ = camZ,
            fogDensity = 0.0045f,
            specular = 0.90f,
        )
        // Front-3/4 studio key light so paint, headlights, and alloy wheels pop cleanly
        GLES20.glUniform3f(uSunDir, 0.48f, 0.60f, 0.64f)
        GLES20.glUniform3f(uSunColor, 1.0f, 0.95f, 0.86f)
        GLES20.glUniform1f(uSunIntensity, 1.15f)
        GLES20.glUniform1f(uAmbientIntensity, 0.72f)

        // Subtle Milad Tower in showroom sunset backdrop
        drawMesh(getMilad(), -28f, -12f, -92f, 0f, 0f, 0f, 0.45f)

        // Circular turntable platform
        drawMesh(getTurntable(), 0f, 0f, 0f, 0f, showroomYawDeg, 0f, 1f)

        // Player car spinning on turntable with showroom clearcoat reflection
        GLES20.glUniform1f(uSpecularStrength, 1.45f)
        val geo = getOrBuildPlayerGeo()
        drawCar(
            geo = geo,
            x = 0f,
            y = 0f,
            z = 0f,
            yawDeg = showroomYawDeg,
            rollDeg = 0f,
            wheelSpinRad = 0f,
            braking = false,
            nitroFlame = false,
        )
        // Soft grounded contact shadow underneath showroom car
        val sh = ensureTexShaderOnly()
        if (sh != null) {
            val tid = ensureShadowTexture()
            val qBuf = shadowQuadBuf
            if (qBuf != null) {
                GLES20.glEnable(GLES20.GL_BLEND)
                GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
                GLES20.glDepthMask(false)
                sh.use()
                GLES20.glUniform3f(tFogColor, 0f, 0f, 0f)
                GLES20.glUniform3f(tCamPos, camX, camY, camZ)
                GLES20.glUniform1f(tFogDensity, 0f)
                GLES20.glUniform1f(tEmissive, 1f)
                GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tid)
                GLES20.glUniform1i(tTex, 0)
                qBuf.position(0)
                GLES20.glVertexAttribPointer(tPos, 3, GLES20.GL_FLOAT, false, 20, qBuf)
                GLES20.glEnableVertexAttribArray(tPos)
                qBuf.position(3)
                GLES20.glVertexAttribPointer(tUv, 2, GLES20.GL_FLOAT, false, 20, qBuf)
                GLES20.glEnableVertexAttribArray(tUv)
                drawShadowOval(0f, 0.015f, 0f, showroomYawDeg, 2.55f, 5.15f)
                GLES20.glDepthMask(true)
                GLES20.glDisable(GLES20.GL_BLEND)
            }
        }
    }

    private fun drawCar(
        geo: CarMeshFactory.CarGeometry,
        x: Float, y: Float, z: Float,
        yawDeg: Float,
        rollDeg: Float,
        wheelSpinRad: Float,
        braking: Boolean,
        nitroFlame: Boolean,
    ) {
        // Wheels (fixed vertically on ground, spin around X)
        val spinDeg = Math.toDegrees(wheelSpinRad.toDouble()).toFloat()
        val yawRad = Math.toRadians(yawDeg.toDouble()).toFloat()
        val cosY = cos(yawRad)
        val sinY = sin(yawRad)
        for (wa in geo.wheelAnchors) {
            val wx = x + wa.x * cosY + wa.z * sinY
            val wz = z - wa.x * sinY + wa.z * cosY
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, wx, y + wa.y, wz)
            Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, -spinDeg, 1f, 0f, 0f)
            submitMesh(geo.wheelMesh)
        }

        // Body (lowered by rideHeightLower کف‌خواب!)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y + geo.bodyDropOffsetY, z)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, rollDeg, 0f, 0f, 1f)
        submitMesh(geo.bodyMesh)

        if (braking) {
            submitMesh(geo.brakeLightMesh)
        }

        if (nitroFlame) {
            val flicker = 0.85f + sin(sim.worldTime * 55f) * 0.25f
            drawFlame(x, y + geo.bodyDropOffsetY + 0.30f, z, yawDeg, -0.45f, 2.25f, flicker)
            drawFlame(x, y + geo.bodyDropOffsetY + 0.30f, z, yawDeg, 0.45f, 2.25f, flicker)
        }
    }

    private fun drawFlame(
        cx: Float, cy: Float, cz: Float,
        yawDeg: Float,
        offsetX: Float, offsetZ: Float,
        scale: Float,
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, cx, cy, cz)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.translateM(modelMatrix, 0, offsetX, 0f, offsetZ)
        Matrix.rotateM(modelMatrix, 0, 90f, 1f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, 1f, scale, 1f)
        submitMesh(getFlame())
    }

    private fun drawMesh(
        mesh: GpuMesh,
        x: Float, y: Float, z: Float,
        rx: Float, ry: Float, rz: Float,
        scale: Float,
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (ry != 0f) Matrix.rotateM(modelMatrix, 0, ry, 0f, 1f, 0f)
        if (rx != 0f) Matrix.rotateM(modelMatrix, 0, rx, 1f, 0f, 0f)
        if (rz != 0f) Matrix.rotateM(modelMatrix, 0, rz, 0f, 0f, 1f)
        if (scale != 1f) Matrix.scaleM(modelMatrix, 0, scale, scale, scale)
        submitMesh(mesh)
    }

    private fun drawPedestrian(
        parts: PedestrianMeshFactory.PedestrianParts,
        x: Float, y: Float, z: Float,
        yawDeg: Float,
        swingDeg: Float,
    ) {
        // Torso + head
        drawMesh(parts.bodyMesh, x, y, z, 0f, yawDeg, 0f, 1f)
        val yawRad = Math.toRadians(yawDeg.toDouble()).toFloat()
        val cosY = cos(yawRad)
        val sinY = sin(yawRad)
        // Left & right legs swinging oppositely around hip pivot (y + 0.86)
        drawLimb(parts.legMesh, x, y + 0.86f, z, yawDeg, -0.11f, cosY, sinY, swingDeg)
        drawLimb(parts.legMesh, x, y + 0.86f, z, yawDeg, 0.11f, cosY, sinY, -swingDeg)
        // Left & right arms swinging oppositely to legs around shoulder pivot (y + 1.36)
        drawLimb(parts.armMesh, x, y + 1.36f, z, yawDeg, -0.26f, cosY, sinY, -swingDeg * 0.78f)
        drawLimb(parts.armMesh, x, y + 1.36f, z, yawDeg, 0.26f, cosY, sinY, swingDeg * 0.78f)
    }

    private fun drawLimb(
        mesh: GpuMesh,
        baseX: Float, pivotY: Float, baseZ: Float,
        yawDeg: Float, sideOffsetX: Float,
        cosY: Float, sinY: Float,
        swingXDeg: Float,
    ) {
        val lx = baseX + sideOffsetX * cosY
        val lz = baseZ - sideOffsetX * sinY
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, lx, pivotY, lz)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, swingXDeg, 1f, 0f, 0f)
        submitMesh(mesh)
    }

    private fun drawRaceShadowsPass(
        env: IranEnvironment,
        camX: Float, camY: Float, camZ: Float,
        shader: ShaderProgram,
    ) {
        val tid = ensureShadowTexture()
        val qBuf = shadowQuadBuf ?: return
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)
        shader.use()
        val (fr, fg, fb) = hexToRgb(env.fogHex)
        GLES20.glUniform3f(tFogColor, fr * 0.25f, fg * 0.25f, fb * 0.25f)
        GLES20.glUniform3f(tCamPos, camX, camY, camZ)
        GLES20.glUniform1f(tFogDensity, 0.0020f)
        GLES20.glUniform1f(tEmissive, 1.0f)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tid)
        GLES20.glUniform1i(tTex, 0)
        qBuf.position(0)
        GLES20.glVertexAttribPointer(tPos, 3, GLES20.GL_FLOAT, false, 20, qBuf)
        GLES20.glEnableVertexAttribArray(tPos)
        qBuf.position(3)
        GLES20.glVertexAttribPointer(tUv, 2, GLES20.GL_FLOAT, false, 20, qBuf)
        GLES20.glEnableVertexAttribArray(tUv)

        synchronized(sim.traffic) {
            for (car in sim.traffic) {
                if (car.z < -200f || car.z > 22f) continue
                val preset = GameSimulation.TRAFFIC_PRESETS[car.specIndex]
                val yaw = if (car.speed < 0f) 180f else 0f
                drawShadowOval(car.x, 0.022f, car.z, yaw, preset.width * 1.38f, preset.length * 1.24f)
            }
        }
        if (cameraMode != CameraMode.HOOD) {
            val yawDeg = Math.toDegrees(sim.playerYaw.toDouble()).toFloat()
            drawShadowOval(sim.playerX, 0.024f, 0f, yawDeg, sim.playerSpec.width * 1.42f, sim.playerSpec.length * 1.26f)
        }

        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawShadowOval(x: Float, y: Float, z: Float, yawDeg: Float, width: Float, length: Float) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, width, 1f, length)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(tMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(tModel, 1, false, modelMatrix, 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
    }

    private fun drawPersianSignsPass(
        env: IranEnvironment,
        camX: Float, camY: Float, camZ: Float,
        segLen: Float, scroll: Float, baseSegIdx: Int,
        shader: ShaderProgram,
        bank: PersianSignRenderer.TextureBank,
    ) {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        shader.use()
        val (fr, fg, fb) = hexToRgb(env.fogHex)
        GLES20.glUniform3f(tFogColor, fr, fg, fb)
        GLES20.glUniform3f(tCamPos, camX, camY, camZ)
        GLES20.glUniform1f(tFogDensity, 0.0056f)
        GLES20.glUniform1f(tEmissive, if (env == IranEnvironment.CHALUS_ROAD) 1.05f else 1.15f)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform1i(tTex, 0)
        bank.bindQuad(tPos, tUv)

        for (i in -1..5) {
            val z = -i * segLen + scroll
            val segId = baseSegIdx + i

            // Overhead highway gantry signs anchored to true world segment index (never chase player!)
            if (env != IranEnvironment.MARANJAB_DESERT && (((segId % 3) + 3) % 3 == 0)) {
                val leftSign = if (env == IranEnvironment.CHALUS_ROAD) {
                    PersianSignRenderer.SignId.GANTRY_CHALUS_LEFT
                } else {
                    PersianSignRenderer.SignId.GANTRY_TEHRAN_LEFT
                }
                val rightSign = if (env == IranEnvironment.CHALUS_ROAD) {
                    PersianSignRenderer.SignId.GANTRY_CHALUS_RIGHT
                } else {
                    PersianSignRenderer.SignId.GANTRY_TEHRAN_RIGHT
                }
                drawSignQuad(bank, leftSign, -3.6f, 7.15f, z + 0.39f, 5.15f, 1.92f)
                drawSignQuad(bank, rightSign, 3.6f, 7.15f, z + 0.39f, 5.15f, 1.92f)
            }

            // Sidewalk shops, bus stop, speed limit, and creator billboards
            for (sp in WorldMeshFactory.signPlacements(env, segId)) {
                val sz = z + sp.z
                if (sz < -165f || sz > 12f) continue
                drawSignQuad(bank, sp.signId, sp.x, sp.y, sz, sp.width, sp.height)
            }
        }
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawSignQuad(
        bank: PersianSignRenderer.TextureBank,
        id: PersianSignRenderer.SignId,
        x: Float, y: Float, z: Float,
        w: Float, h: Float,
    ) {
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, bank.getTextureId(id))
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, w, h, 1f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(tMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(tModel, 1, false, modelMatrix, 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
    }

    private fun submitMesh(mesh: GpuMesh) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
        // Upper 3x3 normal matrix (model uses uniform scale/rotations)
        normalMatrix[0] = modelMatrix[0]; normalMatrix[1] = modelMatrix[1]; normalMatrix[2] = modelMatrix[2]
        normalMatrix[3] = modelMatrix[4]; normalMatrix[4] = modelMatrix[5]; normalMatrix[5] = modelMatrix[6]
        normalMatrix[6] = modelMatrix[8]; normalMatrix[7] = modelMatrix[9]; normalMatrix[8] = modelMatrix[10]
        GLES20.glUniformMatrix3fv(uNormal, 1, false, normalMatrix, 0)
        mesh.bindAndDraw(aPos, aNormal, aColor, aEmissive)
    }
}
