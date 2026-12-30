package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.data.Biome
import com.example.data.FloatingPopup
import com.example.data.GameMode
import com.example.data.HudSnapshot
import com.example.data.Particle
import com.example.data.PieceCategory
import com.example.data.PieceKind
import com.example.data.SavedStats
import com.example.data.ScreenState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure simulation & arcade rules controller for Meow Stack.
 * Owns the physics world, crane aiming/sway, combos, wind gusts, laser goof events,
 * particles, floating score popups, camera tracking, and screen shake.
 */
class GameEngine(
    private val audio: RetroAudio,
    private val onPieceDiscovered: (PieceKind) -> Unit,
    private val onRunFinished: (GameMode, Int, Int, Int) -> Unit,
    private val onHaptic: (HapticType) -> Unit
) {
    enum class HapticType { TICK, LAND, COMBO, TUMBLE }

    val physics = PhysicsWorld()
    val particles = mutableListOf<Particle>()
    val popups = mutableListOf<FloatingPopup>()

    private val _hud = MutableStateFlow(HudSnapshot())
    val hud: StateFlow<HudSnapshot> = _hud.asStateFlow()

    // Live render state (read directly by Canvas each frame with zero allocation)
    var frameClock: Float = 0f
        private set
    var cameraY: Float = 3.2f
        private set
    var targetCameraY: Float = 3.2f
        private set
    var screenShake: Float = 0f
        private set

    // Crane / dropper state
    var craneBaseX: Float = 0f
        private set
    var craneVisualX: Float = 0f
        private set
    var craneSwingAngle: Float = 0f
        private set
    var hasActiveDropper: Boolean = true
        private set
    private var dropCooldown: Float = 0f
    private var userAimedManually: Boolean = false
    private var autoSwayPhase: Float = 0f

    // Current piece metadata
    var currentKind: PieceKind = PieceKind.MOCHI_TABBY
        private set
    var nextKind: PieceKind = PieceKind.BOX_CAT
        private set
    var currentRotationQuarter: Int = 0
        private set
    var catnipArmed: Boolean = false
        private set
    private var catnipCharge: Float = 0f

    // Mode / progression state
    private var screen: ScreenState = ScreenState.TITLE
    private var mode: GameMode = GameMode.STACK
    private var score: Int = 0
    private var heightMeters: Int = 0
    private var maxHeightMetersRun: Int = 0
    private var lives: Int = 3
    private var timeRemainingSec: Float = 60f
    private var combo: Int = 0
    private var isNewBest: Boolean = false
    private var isTimeUp: Boolean = false
    private var lastBiome: Biome = Biome.ROOFTOP
    private var nextMilestoneM: Int = 15
    private var showControlsHint: Boolean = true
    private var runDiscovered = mutableSetOf<String>()
    private var savedStats: SavedStats = SavedStats()

    // Goofy dynamic events
    var windStrength: Float = 0f
        private set
    private var windPhase: Float = 0f
    var laserDot: Vec2? = null
        private set
    private var laserTimer: Float = 16f
    private var laserActiveRemaining: Float = 0f
    private var pendingFirstCheckBody: RigidBody? = null
    private var titleDemoTimer: Float = 0f

    init {
        seedTitleDemo()
    }

    fun updateSavedStats(stats: SavedStats) {
        savedStats = stats
        audio.enabled = stats.soundEnabled
        pushHud()
    }

    fun selectMode(newMode: GameMode) {
        mode = newMode
        audio.playClick()
        if (screen == ScreenState.TITLE) {
            seedTitleDemo()
        }
        pushHud()
    }

    fun setGuideOpen(open: Boolean) {
        audio.playClick()
        _hud.value = _hud.value.copy(showGuide = open)
    }

    fun startGame(selectedMode: GameMode = mode) {
        audio.playClick()
        mode = selectedMode
        screen = ScreenState.PLAYING
        physics.reset()
        particles.clear()
        popups.clear()

        score = 0
        heightMeters = 0
        maxHeightMetersRun = 0
        lives = if (mode == GameMode.STACK || mode == GameMode.BENGAL) 3 else 0
        timeRemainingSec = 60f
        combo = 0
        catnipCharge = 0f
        catnipArmed = false
        isNewBest = false
        isTimeUp = false
        lastBiome = Biome.ROOFTOP
        nextMilestoneM = 15
        showControlsHint = true
        runDiscovered.clear()

        cameraY = 3.2f
        targetCameraY = 3.2f
        screenShake = 0f
        craneBaseX = 0f
        craneVisualX = 0f
        craneSwingAngle = 0f
        userAimedManually = false
        autoSwayPhase = 0f
        dropCooldown = 0f
        hasActiveDropper = true
        windStrength = 0f
        laserDot = null
        laserTimer = if (mode == GameMode.GOOF) 9f else 18f
        laserActiveRemaining = 0f
        pendingFirstCheckBody = null

        currentKind = if (mode == GameMode.BENGAL) PieceKind.SILVER_BENGAL else PieceKind.MOCHI_TABBY
        nextKind = if (mode == GameMode.BENGAL) PieceKind.BROWN_BENGAL else pickNextKind()
        currentRotationQuarter = 0
        discover(currentKind)
        pushHud()
    }

    fun pauseGame() {
        if (screen == ScreenState.PLAYING) {
            screen = ScreenState.PAUSED
            audio.playClick()
            pushHud()
        }
    }

    fun resumeGame() {
        if (screen == ScreenState.PAUSED) {
            screen = ScreenState.PLAYING
            audio.playClick()
            pushHud()
        }
    }

    fun returnToTitle() {
        audio.playClick()
        screen = ScreenState.TITLE
        seedTitleDemo()
        pushHud()
    }

    fun setCraneTargetX(worldX: Float) {
        if (screen != ScreenState.PLAYING) return
        val maxSpan = 3.7f
        val clamped = worldX.coerceIn(-maxSpan, maxSpan)
        val delta = clamped - craneBaseX
        craneSwingAngle = (craneSwingAngle + delta * 0.085f).coerceIn(-0.42f, 0.42f)
        craneBaseX = clamped
        userAimedManually = true
    }

    fun flipCurrentPiece() {
        if (screen != ScreenState.PLAYING || !hasActiveDropper) return
        currentRotationQuarter = (currentRotationQuarter + 1) % 4
        craneSwingAngle += 0.14f
        audio.playFlip()
        onHaptic(HapticType.TICK)
        pushHud()
    }

    fun activateCatnip() {
        if (screen != ScreenState.PLAYING || !hasActiveDropper) return
        if (catnipCharge >= 1f && !catnipArmed) {
            catnipArmed = true
            catnipCharge = 0f
            audio.playNip()
            onHaptic(HapticType.COMBO)
            val spawnY = getDropperY()
            spawnBurst(craneVisualX, spawnY, Color(0xFFFFD93D), 16, kind = 2)
            popups.add(
                FloatingPopup(
                    x = craneVisualX,
                    y = spawnY + 0.9f,
                    vy = 1.6f,
                    life = 1.15f,
                    maxLife = 1.15f,
                    text = "STICKY!",
                    color = Color(0xFFFFD93D)
                )
            )
            pushHud()
        }
    }

    fun dropCurrentPiece() {
        if (screen != ScreenState.PLAYING || !hasActiveDropper || dropCooldown > 0f) return
        showControlsHint = false
        val spawnY = getDropperY()
        val angle = (currentRotationQuarter * (PI / 2.0)).toFloat() + craneSwingAngle * 0.45f
        val isBall = currentKind.isRound
        val vx = craneSwingAngle * 1.1f + if (isBall) {
            val rollDir = if (craneSwingAngle >= 0f) 1f else -1f
            rollDir * (0.45f + Random.nextFloat() * 0.45f)
        } else 0f
        val omega = if (isBall) {
            val rollDir = if (craneSwingAngle >= 0f) -1f else 1f
            rollDir * (2.6f + Random.nextFloat() * 2.2f)
        } else {
            craneSwingAngle * 0.65f
        }
        val sticky = catnipArmed || currentKind.stickyOnContact
        val spawned = physics.spawnBody(
            kind = currentKind,
            x = craneVisualX,
            y = spawnY,
            angle = angle,
            vx = vx,
            vy = if (currentKind.isSpecialNyan) -0.8f else -1.6f,
            omega = omega,
            hasCatnipGlue = sticky
        )
        pendingFirstCheckBody = spawned
        discover(currentKind)
        catnipArmed = false
        hasActiveDropper = false
        dropCooldown = if (mode == GameMode.GOOF) 0.42f else 0.62f
        audio.playDrop()
        onHaptic(HapticType.TICK)

        currentKind = nextKind
        nextKind = pickNextKind()
        currentRotationQuarter = 0
        pushHud()
    }

    fun getDropperY(): Float {
        val towerTop = physics.getMaxTowerHeight()
        return max(5.6f, towerTop + 3.6f)
    }

    fun tick(rawDt: Float) {
        val dt = rawDt.coerceIn(0f, 0.045f)
        frameClock += dt

        // Update screen shake decay
        if (screenShake > 0f) {
            screenShake = max(0f, screenShake - dt * 2.8f)
        }

        // Update particles & floating popups regardless of pause finish
        updateParticlesAndPopups(dt)

        if (screen == ScreenState.TITLE) {
            tickTitleDemo(dt)
            return
        }

        if (screen != ScreenState.PLAYING) return

        // Timer for Chaos Rush (GOOF) mode
        if (mode == GameMode.GOOF) {
            timeRemainingSec -= dt
            if (timeRemainingSec <= 0f) {
                timeRemainingSec = 0f
                finishGame(timeUp = true)
                return
            }
        }

        // Crane gentle pendulum sway when not dragged recently
        autoSwayPhase += dt * (if (mode == GameMode.GOOF) 1.55f else 1.12f)
        if (!userAimedManually) {
            val amplitude = minOf(2.85f, 1.35f + heightMeters * 0.02f)
            craneBaseX = sin(autoSwayPhase) * amplitude
        }
        val springBack = (craneBaseX - craneVisualX) * 14f
        craneVisualX += springBack * dt
        craneSwingAngle *= (1f - dt * 3.8f).coerceIn(0f, 1f)
        craneSwingAngle += sin(frameClock * 3.2f) * 0.008f

        // Cooldown before next cat appears on paw crane
        if (!hasActiveDropper) {
            dropCooldown -= dt
            if (dropCooldown <= 0f) {
                hasActiveDropper = true
                pushHud()
            }
        }

        // Dynamic Wind Gusts (hard to master!)
        val windStart = if (mode == GameMode.GOOF) 6 else 14
        if (heightMeters >= windStart) {
            windPhase += dt * 0.42f
            val baseAmp = ((heightMeters - windStart) * 0.032f).coerceIn(0.28f, 1.0f)
            windStrength = sin(windPhase) * baseAmp
        } else {
            windStrength *= 0.92f
        }

        // Goofy Laser Pointer event!
        laserTimer -= dt
        if (laserTimer <= 0f && laserActiveRemaining <= 0f && physics.bodies.size >= 3) {
            laserActiveRemaining = 3.6f
            laserTimer = if (mode == GameMode.GOOF) Random.nextFloat() * 8f + 9f else Random.nextFloat() * 12f + 16f
            audio.playLaser()
            popups.add(
                FloatingPopup(
                    x = 0f,
                    y = getDropperY() - 1.1f,
                    vy = 0.8f,
                    life = 1.2f,
                    maxLife = 1.2f,
                    text = "LASER!",
                    color = Color(0xFFFF5252)
                )
            )
        }
        if (laserActiveRemaining > 0f) {
            laserActiveRemaining -= dt
            val t = frameClock * 2.8f
            laserDot = Vec2(
                x = sin(t * 1.7f) * 3.4f,
                y = physics.getMaxTowerHeight().coerceAtLeast(1.5f) - 0.6f + cos(t * 2.9f) * 1.2f
            )
        } else {
            laserDot = null
        }

        // Emit sparkling rainbow stardust trail behind airborne/active Nyan Cat!
        if (hasActiveDropper && currentKind.isSpecialNyan && Random.nextFloat() < 0.35f) {
            spawnRainbowSpark(craneVisualX - 0.65f, getDropperY() + (Random.nextFloat() - 0.5f) * 0.8f)
        }
        for (b in physics.bodies) {
            if (b.kind.isSpecialNyan && (!b.hasLanded || Random.nextFloat() < 0.08f)) {
                spawnRainbowSpark(b.x - 0.55f, b.y + (Random.nextFloat() - 0.5f) * 0.8f)
            }
        }

        // Physics simulation step
        val fellOut = physics.step(dt, windStrength, laserDot) { ev ->
            handleCollisionEvent(ev)
        }

        // Handle tumbled pieces
        for (body in fellOut) {
            handlePieceTumbled(body)
        }

        // Tower height & milestones
        val rawH = physics.getMaxTowerHeight()
        val currentMeters = (rawH * 3.8f).toInt().coerceAtLeast(0)
        if (currentMeters > maxHeightMetersRun) {
            maxHeightMetersRun = currentMeters
        }
        heightMeters = currentMeters

        val newBiome = Biome.fromHeightMeters(heightMeters)
        if (newBiome != lastBiome) {
            lastBiome = newBiome
            audio.playMilestone()
            spawnBurst(0f, rawH + 1.5f, Color(0xFFFFD93D), 24, kind = 2)
            popups.add(
                FloatingPopup(
                    x = 0f,
                    y = rawH + 2.0f,
                    vy = 1.4f,
                    life = 1.6f,
                    maxLife = 1.6f,
                    text = "${newBiome.label}!",
                    color = Color(0xFF48DBFB)
                )
            )
            if (mode == GameMode.GOOF) {
                timeRemainingSec += 10f
            }
        } else if (heightMeters >= nextMilestoneM) {
            nextMilestoneM += 15
            score += 250
            audio.playMilestone()
            if (mode == GameMode.GOOF) timeRemainingSec += 6f
            popups.add(
                FloatingPopup(
                    x = 0f,
                    y = rawH + 1.6f,
                    vy = 1.3f,
                    life = 1.3f,
                    maxLife = 1.3f,
                    text = "${heightMeters}m +250",
                    color = Color(0xFF2ED573)
                )
            )
        }

        // Smooth camera tracking
        targetCameraY = max(3.2f, rawH * 0.85f + 1.8f)
        cameraY += (targetCameraY - cameraY) * (dt * 3.8f).coerceIn(0f, 1f)

        pushHud()
    }

    private fun handleCollisionEvent(ev: CollisionEvent) {
        val landed = ev.firstLandingBody
        if (landed != null) {
            val other = if (landed === ev.bodyA) ev.bodyB else ev.bodyA
            if (landed === pendingFirstCheckBody) {
                pendingFirstCheckBody = null
            }

            // Determine PURR-FECT center alignment!
            val centerDiff = abs(landed.x - other.x)
            val isPerfect = if (other.isStatic) {
                centerDiff < 0.75f
            } else {
                centerDiff < 0.42f && abs(PhysicsWorld.normalizeAngle(landed.angle - other.angle)) < 0.22f
            }

            if (landed.kind.isSpecialNyan) {
                catnipCharge = (catnipCharge + 0.60f).coerceAtMost(1f)
                score += 500
                audio.playNyan()
                onHaptic(HapticType.COMBO)
                if (mode == GameMode.GOOF) timeRemainingSec += 5f
                spawnRainbowBurst(landed.x, landed.y, 26)
                popups.add(
                    FloatingPopup(
                        x = landed.x,
                        y = landed.y + 1.35f,
                        vy = 1.9f,
                        life = 1.45f,
                        maxLife = 1.45f,
                        text = "NYAN! +500",
                        color = Color(0xFFFF6B9D)
                    )
                )
            } else if (isPerfect) {
                combo = (combo + 1).coerceAtMost(8)
                catnipCharge = (catnipCharge + 0.34f).coerceAtMost(1f)
                audio.playPurrfect()
                onHaptic(HapticType.COMBO)
                val bonus = landed.kind.points * combo
                score += bonus
                spawnBurst(landed.x, landed.y + 0.4f, Color(0xFFFFD93D), 14, kind = 2)
                spawnBurst(landed.x, landed.y + 0.6f, Color(0xFFFF6B9D), 6, kind = 1)
                popups.add(
                    FloatingPopup(
                        x = landed.x,
                        y = landed.y + 1.1f,
                        vy = 1.8f,
                        life = 1.1f,
                        maxLife = 1.1f,
                        text = if (combo > 1) "PURR-FECT x$combo!" else "PURR-FECT!",
                        color = Color(0xFFFFD93D)
                    )
                )
            } else {
                if (landed.kind.category == PieceCategory.GOOF) {
                    catnipCharge = (catnipCharge + 0.22f).coerceAtMost(1f)
                } else {
                    catnipCharge = (catnipCharge + 0.14f).coerceAtMost(1f)
                }
                combo = max(0, combo - 1)
                val earned = landed.kind.points
                score += earned
                audio.playLand(combo)
                onHaptic(HapticType.LAND)
                spawnBurst(ev.point.x, ev.point.y, landed.kind.accentColor, 8, kind = 0)
                popups.add(
                    FloatingPopup(
                        x = landed.x,
                        y = landed.y + 0.9f,
                        vy = 1.35f,
                        life = 0.85f,
                        maxLife = 0.85f,
                        text = "+$earned",
                        color = Color(0xFFFFF6E5)
                    )
                )
            }

            if (landed.glued) {
                spawnBurst(ev.point.x, ev.point.y, Color(0xFFFFD93D), 12, kind = 2)
            }

            // Screen shake on heavy slams (chonk loaf / tuna can / fast drop)
            if (ev.impactSpeed > 4.5f) {
                screenShake = max(screenShake, (ev.impactSpeed * 0.045f * landed.mass).coerceAtMost(0.42f))
            }
        } else if (ev.impactSpeed > 2.8f) {
            val isBouncy = ev.bodyA.kind.restitution > 0.35f || ev.bodyB.kind.restitution > 0.35f
            if (isBouncy) {
                audio.playBoing()
                spawnBurst(ev.point.x, ev.point.y, Color(0xFFFFEA52), 6, kind = 0)
            }
        }
    }

    private fun handlePieceTumbled(body: RigidBody) {
        combo = 0
        screenShake = max(screenShake, 0.36f)
        audio.playTumble()
        onHaptic(HapticType.TUMBLE)
        popups.add(
            FloatingPopup(
                x = body.x.coerceIn(-3.2f, 3.2f),
                y = (cameraY - 2.1f).coerceAtLeast(0.4f),
                vy = 1.0f,
                life = 1.0f,
                maxLife = 1.0f,
                text = "MEOW!!",
                color = Color(0xFFFF5252)
            )
        )

        if (mode == GameMode.STACK || mode == GameMode.BENGAL) {
            lives = (lives - 1).coerceAtLeast(0)
            if (lives <= 0) {
                finishGame(timeUp = false)
            }
        } else if (mode == GameMode.GOOF) {
            score = (score - 50).coerceAtLeast(0)
        }
    }

    private fun finishGame(timeUp: Boolean) {
        screen = ScreenState.GAME_OVER
        isTimeUp = timeUp
        isNewBest = score > savedStats.bestFor(mode)
        onRunFinished(mode, score, maxHeightMetersRun, physics.getStackedCount())
        pushHud()
    }

    private fun pickNextKind(): PieceKind {
        if (mode == GameMode.BENGAL) {
            return if (nextKind == PieceKind.SILVER_BENGAL) {
                if (Random.nextFloat() < 0.72f) PieceKind.BROWN_BENGAL else PieceKind.SILVER_BENGAL
            } else {
                if (Random.nextFloat() < 0.72f) PieceKind.SILVER_BENGAL else PieceKind.BROWN_BENGAL
            }
        }
        val pool = PieceKind.entries
        val total = pool.sumOf {
            val w = when {
                mode == GameMode.GOOF && it.category == PieceCategory.GOOF -> it.spawnWeight * 1.9f
                mode == GameMode.GOOF && it.category == PieceCategory.RARE -> it.spawnWeight * 1.5f
                heightMeters < 8 && it.category == PieceCategory.GOOF -> it.spawnWeight * 0.55f
                else -> it.spawnWeight
            }
            w.toDouble()
        }.toFloat()

        var roll = Random.nextFloat() * total
        for (kind in pool) {
            val w = when {
                mode == GameMode.GOOF && kind.category == PieceCategory.GOOF -> kind.spawnWeight * 1.9f
                mode == GameMode.GOOF && kind.category == PieceCategory.RARE -> kind.spawnWeight * 1.5f
                heightMeters < 8 && kind.category == PieceCategory.GOOF -> kind.spawnWeight * 0.55f
                else -> kind.spawnWeight
            }
            roll -= w
            if (roll <= 0f) return kind
        }
        return PieceKind.MOCHI_TABBY
    }

    private fun discover(kind: PieceKind) {
        if (kind.id !in runDiscovered && kind.id !in savedStats.discoveredIds) {
            runDiscovered.add(kind.id)
        }
        onPieceDiscovered(kind)
    }

    private fun seedTitleDemo() {
        physics.reset()
        particles.clear()
        popups.clear()
        cameraY = 2.8f
        targetCameraY = 2.8f
        windStrength = 0f
        laserDot = null
        titleDemoTimer = 0f

        if (mode == GameMode.BENGAL) {
            // Dedicated Silver & Brown Bengal duo showcase tower!
            val b1 = physics.spawnBody(PieceKind.BROWN_BENGAL, -1.2f, 0.85f)
            b1.hasLanded = true; b1.settled = true
            val b2 = physics.spawnBody(PieceKind.SILVER_BENGAL, 1.25f, 0.85f)
            b2.hasLanded = true; b2.settled = true
            val b3 = physics.spawnBody(PieceKind.SILVER_BENGAL, -0.9f, 2.48f, angle = -0.02f)
            b3.hasLanded = true
            val b4 = physics.spawnBody(PieceKind.BROWN_BENGAL, 0.9f, 2.48f, angle = 0.02f)
            b4.hasLanded = true
            val b5 = physics.spawnBody(PieceKind.SILVER_BENGAL, 0.0f, 4.15f)
            b5.hasLanded = true
            return
        }

        // Hilarious pre-stacked meme cat tower featuring Nyan Cat, Grumpus & both Bengals!
        val b1 = physics.spawnBody(PieceKind.BROWN_BENGAL, -1.25f, 0.84f)
        b1.hasLanded = true; b1.settled = true
        val b2 = physics.spawnBody(PieceKind.SILVER_BENGAL, 1.32f, 0.84f)
        b2.hasLanded = true; b2.settled = true
        val b3 = physics.spawnBody(PieceKind.NOODLE_TUX, 0.0f, 2.55f)
        b3.hasLanded = true; b3.settled = true
        val b4 = physics.spawnBody(PieceKind.BUTTER_TOAST, -0.78f, 3.98f, angle = -0.03f)
        b4.hasLanded = true
        val b5 = physics.spawnBody(PieceKind.BONGO_CAT, 1.02f, 4.05f, angle = 0.04f)
        b5.hasLanded = true
        val b6 = physics.spawnBody(PieceKind.NYAN_CAT, -0.02f, 5.88f)
        b6.hasLanded = true
    }

    private val rainbowColors = listOf(
        Color(0xFFFF5252),
        Color(0xFFFF9F43),
        Color(0xFFFFD93D),
        Color(0xFF2ED573),
        Color(0xFF48DBFB),
        Color(0xFF9B5DE5)
    )

    private fun spawnRainbowSpark(x: Float, y: Float) {
        val c = rainbowColors[Random.nextInt(rainbowColors.size)]
        particles.add(
            Particle(
                x = x,
                y = y,
                vx = -1.6f - Random.nextFloat() * 1.4f,
                vy = (Random.nextFloat() - 0.5f) * 0.9f,
                life = 0.48f,
                maxLife = 0.48f,
                size = 0.16f,
                color = c,
                gravity = 0.2f,
                kind = if (Random.nextBoolean()) 2 else 0
            )
        )
    }

    private fun spawnRainbowBurst(x: Float, y: Float, count: Int) {
        repeat(count) { i ->
            val ang = Random.nextFloat() * 2f * PI.toFloat()
            val spd = Random.nextFloat() * 5.0f + 1.5f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(ang) * spd,
                    vy = sin(ang) * spd + 2.1f,
                    life = Random.nextFloat() * 0.5f + 0.45f,
                    maxLife = 0.95f,
                    size = Random.nextFloat() * 0.16f + 0.11f,
                    color = rainbowColors[i % rainbowColors.size],
                    gravity = 4.6f,
                    kind = if (i % 3 == 0) 2 else 0
                )
            )
        }
    }

    private fun tickTitleDemo(dt: Float) {
        titleDemoTimer += dt
        physics.step(dt, windForce = 0f, laserTarget = null) { ev ->
            if (ev.impactSpeed > 1.8f && Random.nextFloat() < 0.2f) {
                spawnBurst(ev.point.x, ev.point.y, Color(0xFFFFD93D), 3, kind = 2)
            }
        }
        // Keep demo cheerful and lively forever
        if (titleDemoTimer > 12f || physics.bodies.size < 4) {
            seedTitleDemo()
        }
    }

    private fun spawnBurst(x: Float, y: Float, color: Color, count: Int, kind: Int) {
        repeat(count) {
            val ang = Random.nextFloat() * 2f * PI.toFloat()
            val spd = Random.nextFloat() * 4.2f + 1.1f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(ang) * spd,
                    vy = sin(ang) * spd + 1.8f,
                    life = Random.nextFloat() * 0.45f + 0.35f,
                    maxLife = 0.8f,
                    size = Random.nextFloat() * 0.14f + 0.10f,
                    color = color,
                    gravity = if (kind == 1) -2.2f else 6.8f,
                    kind = kind
                )
            )
        }
    }

    private fun updateParticlesAndPopups(dt: Float) {
        val pIt = particles.iterator()
        while (pIt.hasNext()) {
            val p = pIt.next()
            p.life -= dt
            if (p.life <= 0f) {
                pIt.remove()
            } else {
                p.vy -= p.gravity * dt
                p.x += p.vx * dt
                p.y += p.vy * dt
            }
        }

        val popIt = popups.iterator()
        while (popIt.hasNext()) {
            val pop = popIt.next()
            pop.life -= dt
            if (pop.life <= 0f) {
                popIt.remove()
            } else {
                pop.y += pop.vy * dt
                pop.vy *= (1f - dt * 1.4f).coerceIn(0f, 1f)
            }
        }
    }

    private fun pushHud() {
        _hud.value = _hud.value.copy(
            screen = screen,
            mode = mode,
            score = score,
            heightMeters = heightMeters,
            stackedCount = physics.getStackedCount(),
            lives = lives,
            maxLives = 3,
            timeRemainingSec = timeRemainingSec.toInt().coerceAtLeast(0),
            combo = combo,
            catnipCharge = catnipCharge,
            catnipArmed = catnipArmed,
            isNewBest = isNewBest,
            currentKind = currentKind,
            nextKind = nextKind,
            currentRotationQuarter = currentRotationQuarter,
            biome = Biome.fromHeightMeters(heightMeters),
            windStrength = windStrength,
            laserActive = laserActiveRemaining > 0f,
            showControlsHint = showControlsHint,
            runDiscoveredCount = runDiscovered.size,
            isTimeUp = isTimeUp,
            savedStats = savedStats
        )
    }
}
