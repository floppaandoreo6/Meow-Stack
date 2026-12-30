package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Expression
import com.example.data.ScreenState
import com.example.game.CatArtLoader
import com.example.game.GameEngine
import com.example.ui.theme.ButterGold
import com.example.ui.theme.CloudSkyBot
import com.example.ui.theme.CloudSkyMid
import com.example.ui.theme.CloudSkyTop
import com.example.ui.theme.CreamMilk
import com.example.ui.theme.GrassDark
import com.example.ui.theme.GrassTop
import com.example.ui.theme.PlumOutline
import com.example.ui.theme.PressStartFont
import com.example.ui.theme.RoofSkyBot
import com.example.ui.theme.RoofSkyMid
import com.example.ui.theme.RoofSkyTop
import com.example.ui.theme.SpaceSkyBot
import com.example.ui.theme.SpaceSkyMid
import com.example.ui.theme.SpaceSkyTop
import com.example.ui.theme.SunsetSkyBot
import com.example.ui.theme.SunsetSkyMid
import com.example.ui.theme.SunsetSkyTop
import com.example.ui.theme.TomatoRed
import com.example.ui.theme.WoodDark
import com.example.ui.theme.WoodMid
import com.example.ui.theme.WoodTop
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-bleed colorful retro pixel-art game Canvas.
 * Renders biome parallax skies, wooden rooftop table, cat-paw crane, dotted aim guide,
 * all rigid-body cats & goofs with nearest-neighbor pixel filtering, wind streaks,
 * goofy laser dot, pixel particle bursts, and floating score popups.
 */
@Composable
fun GameCanvas(
    engine: GameEngine,
    screenState: ScreenState,
    frameTick: Long,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val textMeasurer = rememberTextMeasurer()
    var lastSizeWidth by remember { mutableLongStateOf(1L) }

    val skyPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_sky_backdrop_1798563598009)
    } else {
        null
    }

    // Track pointer drag-to-aim and quick tap-to-drop seamlessly
    val pointerMod = if (screenState == ScreenState.PLAYING) {
        Modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val worldWidth = 10.6f
                val pxPerUnit = (size.width / worldWidth).coerceAtLeast(1f)
                var totalDrag = 0f
                val startX = (down.position.x - size.width * 0.5f) / pxPerUnit
                engine.setCraneTargetX(startX)

                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        if (totalDrag < 26f) {
                            engine.dropCurrentPiece()
                        }
                        break
                    }
                    val delta = change.positionChange()
                    totalDrag += abs(delta.x) + abs(delta.y)
                    val wx = (change.position.x - size.width * 0.5f) / pxPerUnit
                    engine.setCraneTargetX(wx)
                    change.consume()
                }
            }
        }
    } else Modifier

    Box(modifier = modifier.fillMaxSize().then(pointerMod)) {
        // Generated colorful pixel sky backdrop art visible at ground / rooftop / title screen
        val altitudeAlpha = (1f - (engine.cameraY - 3.2f) / 8f).coerceIn(0f, 1f)
        if (altitudeAlpha > 0.02f) {
            AsyncImage(
                model = R.drawable.img_sky_backdrop_1798563598009,
                contentDescription = "Colorful retro pixel sky backdrop",
                placeholder = skyPreview,
                error = skyPreview,
                contentScale = ContentScale.Crop,
                alpha = if (screenState == ScreenState.TITLE) 1f else altitudeAlpha * 0.85f,
                modifier = Modifier.fillMaxSize()
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read frameTick so Compose invalidates every single frame
            val tick = frameTick
            if (tick < 0L) return@Canvas

            val w = size.width
            val h = size.height
            lastSizeWidth = w.toLong()
            val worldWidth = 10.6f
            val pxPerUnit = (w / worldWidth).coerceAtLeast(1f)

            // Apply juicy camera shake offset
            val shakeX = if (engine.screenShake > 0f) {
                sin(engine.frameClock * 58f) * engine.screenShake * 18f
            } else 0f
            val shakeY = if (engine.screenShake > 0f) {
                cos(engine.frameClock * 64f) * engine.screenShake * 14f
            } else 0f

            val camY = engine.cameraY
            val centerX = w * 0.5f + shakeX
            val centerY = h * 0.54f + shakeY

            fun toScreenX(wx: Float): Float = centerX + wx * pxPerUnit
            fun toScreenY(wy: Float): Float = centerY - (wy - camY) * pxPerUnit

            // 1. Dynamic Biome Sky Gradient (fades in smoothly as tower climbs!)
            val skyOverlayAlpha = ((camY - 3.2f) / 6f).coerceIn(
                if (screenState == ScreenState.TITLE) 0.14f else 0.18f,
                1f
            )
            drawBiomeSky(w, h, camY, engine.frameClock, skyOverlayAlpha)

            // 2. Retro drifting pixel clouds & twinkling stars
            drawParallaxCloudsAndStars(w, h, camY, engine.frameClock)

            // 3. Wind streaks / pixel leaves when wind is blowing
            if (abs(engine.windStrength) > 0.08f) {
                drawWindStreaks(w, h, engine.windStrength, engine.frameClock)
            }

            // 4. Height meter ruler ticks on far left edge for mastery feel
            drawAltitudeMarkers(camY, pxPerUnit, h, textMeasurer, ::toScreenY)

            // 5. Cozy Wooden Rooftop Windowsill Table
            drawTable(
                tableW = engine.physics.tableWidth,
                tableH = engine.physics.tableHeight,
                pxPerUnit = pxPerUnit,
                toScreenX = ::toScreenX,
                toScreenY = ::toScreenY,
                clock = engine.frameClock
            )

            // 6. Dotted aiming guide line & Cat-Paw Crane Dropper (during play)
            if (screenState == ScreenState.PLAYING || screenState == ScreenState.PAUSED) {
                val dropY = engine.getDropperY()
                val dropSx = toScreenX(engine.craneVisualX)
                val dropSy = toScreenY(dropY)

                if (engine.hasActiveDropper) {
                    // Dotted laser plumb line to landing target
                    val supportBody = engine.physics.getTopSupportBodyAtX(engine.craneVisualX)
                    val landY = if (supportBody.isStatic) 0f else supportBody.topY()
                    val landSy = toScreenY(landY).coerceAtMost(h)
                    var gy = dropSy + engine.currentKind.height * pxPerUnit * 0.45f
                    while (gy < landSy - 6f) {
                        drawRect(
                            color = if (engine.catnipArmed) ButterGold else CreamMilk.copy(alpha = 0.72f),
                            topLeft = Offset(dropSx - 2.5f, gy),
                            size = Size(5f, 8f)
                        )
                        gy += 18f
                    }
                    // Tiny target reticle diamond on landing surface
                    drawRect(
                        color = if (engine.catnipArmed) ButterGold else Color(0xFFFF6B9D),
                        topLeft = Offset(dropSx - 6f, landSy - 6f),
                        size = Size(12f, 12f)
                    )
                }

                // Pixel Crane Chain & Cat Paw
                drawCranePaw(
                    x = dropSx,
                    y = dropSy - engine.currentKind.height * pxPerUnit * 0.62f,
                    swingDeg = -(engine.craneSwingAngle * 180f / PI).toFloat(),
                    holding = engine.hasActiveDropper
                )

                // Dangling piece preview
                if (engine.hasActiveDropper) {
                    val bmp = CatArtLoader.get(context, engine.currentKind)
                    val rotDeg = -(engine.currentRotationQuarter * 90f +
                        (engine.craneSwingAngle * 180f / PI).toFloat())
                    val pw = engine.currentKind.width * pxPerUnit
                    val ph = engine.currentKind.height * pxPerUnit

                    if (engine.currentKind.isSpecialNyan) {
                        drawRainbowRibbon(dropSx, dropSy, pw, ph, engine.frameClock)
                    } else if (engine.catnipArmed || engine.currentKind.stickyOnContact) {
                        val pulse = 1.15f + sin(engine.frameClock * 10f) * 0.1f
                        drawCircle(
                            color = ButterGold.copy(alpha = 0.34f),
                            radius = maxOf(pw, ph) * 0.56f * pulse,
                            center = Offset(dropSx, dropSy)
                        )
                    }

                    rotate(degrees = rotDeg, pivot = Offset(dropSx, dropSy)) {
                        drawImage(
                            image = bmp,
                            dstOffset = IntOffset((dropSx - pw * 0.5f).toInt(), (dropSy - ph * 0.5f).toInt()),
                            dstSize = IntSize(pw.toInt().coerceAtLeast(1), ph.toInt().coerceAtLeast(1)),
                            filterQuality = FilterQuality.High
                        )
                    }
                }
            }

            // 7. Stacked Realistic Meme Cats & Goofs!
            for (body in engine.physics.bodies) {
                if (body.fellOut) continue
                val sx = toScreenX(body.x)
                val sy = toScreenY(body.y)
                val bw = body.customW * pxPerUnit
                val bh = body.customH * pxPerUnit
                val deg = -(body.angle * 180f / PI).toFloat()
                val bmp = CatArtLoader.get(context, body.kind)

                // Soft shadow underneath when close to table surface
                if (body.y < 1.3f && body.y > -0.2f) {
                    val shadowScale = (1f - body.y * 0.35f).coerceIn(0.3f, 1f)
                    drawOval(
                        color = PlumOutline.copy(alpha = 0.28f * shadowScale),
                        topLeft = Offset(sx - bw * 0.44f * shadowScale, toScreenY(0.03f) - 4f),
                        size = Size(bw * 0.88f * shadowScale, 10f)
                    )
                }

                // Rainbow ribbon behind special Nyan Cat or golden aura for sticky royal cat!
                if (body.kind.isSpecialNyan) {
                    drawRainbowRibbon(sx, sy, bw, bh, engine.frameClock)
                } else if (body.glued || body.hasCatnipGlue) {
                    val sparkleAlpha = 0.24f + sin(engine.frameClock * 7f + body.id) * 0.08f
                    drawCircle(
                        color = ButterGold.copy(alpha = sparkleAlpha),
                        radius = maxOf(bw, bh) * 0.56f,
                        center = Offset(sx, sy)
                    )
                }

                // Squash & Stretch transform (wider when squished, shorter vertically!)
                val sxScale = 1f + body.squash * 0.62f
                val syScale = 1f - body.squash * 0.48f

                rotate(degrees = deg, pivot = Offset(sx, sy)) {
                    scale(scaleX = sxScale, scaleY = syScale, pivot = Offset(sx, sy)) {
                        drawImage(
                            image = bmp,
                            dstOffset = IntOffset((sx - bw * 0.5f).toInt(), (sy - bh * 0.5f).toInt()),
                            dstSize = IntSize(bw.toInt().coerceAtLeast(1), bh.toInt().coerceAtLeast(1)),
                            filterQuality = FilterQuality.High
                        )
                    }
                }

                // Comic sweat-drop panic reaction when wobbling or falling!
                if (body.expression == Expression.PANIC) {
                    val dropX = sx + bw * 0.34f
                    val dropY = sy - bh * 0.36f + sin(engine.frameClock * 18f + body.id) * 4f
                    drawCircle(color = PlumOutline, radius = 9f, center = Offset(dropX, dropY + 2f))
                    drawCircle(color = Color(0xFF48DBFB), radius = 6.5f, center = Offset(dropX, dropY + 2f))
                    drawCircle(color = Color.White, radius = 2.2f, center = Offset(dropX - 2f, dropY))
                } else if (body.happyTimer > 0.2f) {
                    // Subtle joyful golden sparkle beside happy freshly-landed cat
                    val spX = sx + bw * 0.36f
                    val spY = sy - bh * 0.34f
                    drawRect(ButterGold, Offset(spX - 7f, spY - 2f), Size(14f, 4f))
                    drawRect(ButterGold, Offset(spX - 2f, spY - 7f), Size(4f, 14f))
                }

                // Tiny goofy `!` indicator when distracted by the Laser Pointer!
                if (engine.laserDot != null && body.kind.category.name == "CAT" && body.hasLanded) {
                    drawText(
                        textMeasurer = textMeasurer,
                        text = "!",
                        topLeft = Offset(sx - 5f, sy - bh * 0.85f),
                        style = TextStyle(
                            fontFamily = PressStartFont,
                            fontSize = 11.sp,
                            color = TomatoRed
                        )
                    )
                }
            }

            // 8. Goofy glowing red Laser Pointer Dot!
            engine.laserDot?.let { dot ->
                val lx = toScreenX(dot.x)
                val ly = toScreenY(dot.y)
                drawCircle(color = TomatoRed.copy(alpha = 0.35f), radius = 18f, center = Offset(lx, ly))
                drawCircle(color = TomatoRed, radius = 8f, center = Offset(lx, ly))
                drawCircle(color = Color.White, radius = 3.5f, center = Offset(lx, ly))
            }

            // 9. Retro Pixel Particle Bursts
            for (p in engine.particles) {
                val px = toScreenX(p.x)
                val py = toScreenY(p.y)
                val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                val ps = (p.size * pxPerUnit).coerceAtLeast(5f)
                when (p.kind) {
                    1 -> { // Mini pixel heart
                        val c = p.color.copy(alpha = alpha)
                        drawRect(c, Offset(px - ps * 0.5f, py - ps * 0.3f), Size(ps * 0.45f, ps * 0.45f))
                        drawRect(c, Offset(px + ps * 0.05f, py - ps * 0.3f), Size(ps * 0.45f, ps * 0.45f))
                        drawRect(c, Offset(px - ps * 0.25f, py + ps * 0.1f), Size(ps * 0.5f, ps * 0.45f))
                    }
                    2 -> { // Star cross sparkle
                        val c = p.color.copy(alpha = alpha)
                        drawRect(c, Offset(px - ps * 0.6f, py - ps * 0.2f), Size(ps * 1.2f, ps * 0.4f))
                        drawRect(c, Offset(px - ps * 0.2f, py - ps * 0.6f), Size(ps * 0.4f, ps * 1.2f))
                    }
                    else -> { // Crisp square pixel confetti
                        drawRect(
                            color = p.color.copy(alpha = alpha),
                            topLeft = Offset(px - ps * 0.5f, py - ps * 0.5f),
                            size = Size(ps, ps)
                        )
                    }
                }
            }

            // 10. Floating arcade score popups with plum drop shadow
            for (pop in engine.popups) {
                val px = toScreenX(pop.x)
                val py = toScreenY(pop.y)
                val alpha = (pop.life / pop.maxLife).coerceIn(0f, 1f)
                val measured = textMeasurer.measure(
                    text = pop.text,
                    style = TextStyle(
                        fontFamily = PressStartFont,
                        fontSize = 11.sp,
                        color = pop.color.copy(alpha = alpha)
                    )
                )
                val tx = (px - measured.size.width * 0.5f).coerceIn(12f, w - measured.size.width - 12f)
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(tx + 2.5f, py + 2.5f),
                    color = PlumOutline.copy(alpha = alpha)
                )
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(tx, py),
                    color = pop.color.copy(alpha = alpha)
                )
            }
        }
    }
}

private fun DrawScope.drawBiomeSky(
    w: Float,
    h: Float,
    camY: Float,
    clock: Float,
    alpha: Float
) {
    val meters = ((camY - 3.2f) * 3.8f).coerceAtLeast(0f)
    val (top, mid, bot) = when {
        meters < 25f -> {
            val t = (meters / 25f).coerceIn(0f, 1f)
            Triple(lerp(RoofSkyTop, SunsetSkyTop, t), lerp(RoofSkyMid, SunsetSkyMid, t), lerp(RoofSkyBot, SunsetSkyBot, t))
        }
        meters < 55f -> {
            val t = ((meters - 25f) / 30f).coerceIn(0f, 1f)
            Triple(lerp(SunsetSkyTop, CloudSkyTop, t), lerp(SunsetSkyMid, CloudSkyMid, t), lerp(SunsetSkyBot, CloudSkyBot, t))
        }
        meters < 90f -> {
            val t = ((meters - 55f) / 35f).coerceIn(0f, 1f)
            Triple(lerp(CloudSkyTop, SpaceSkyTop, t), lerp(CloudSkyMid, SpaceSkyMid, t), lerp(CloudSkyBot, SpaceSkyBot, t))
        }
        else -> Triple(SpaceSkyTop, SpaceSkyMid, SpaceSkyBot)
    }
    drawRect(
        brush = Brush.verticalGradient(listOf(top, mid, bot)),
        size = Size(w, h),
        alpha = alpha
    )
    // Subtle retro crescent moon visible high up!
    if (meters > 40f) {
        val mAlpha = ((meters - 40f) / 25f).coerceIn(0f, 1f)
        val mx = w * 0.8f
        val my = h * 0.22f + sin(clock * 0.5f) * 5f
        drawCircle(color = CreamMilk.copy(alpha = mAlpha), radius = 34f, center = Offset(mx, my))
        drawCircle(color = top.copy(alpha = mAlpha), radius = 29f, center = Offset(mx - 12f, my - 6f))
    }
}

private fun DrawScope.drawParallaxCloudsAndStars(
    w: Float,
    h: Float,
    camY: Float,
    clock: Float
) {
    val meters = ((camY - 3.2f) * 3.8f).coerceAtLeast(0f)

    // Fluffy retro pixel clouds
    val cloudAlpha = (1f - (meters - 55f) / 30f).coerceIn(0.15f, 0.82f)
    for (i in 0 until 5) {
        val speed = 10f + (i % 3) * 6f
        val cx = ((i * w * 0.29f + clock * speed) % (w + 180f)) - 90f
        val cy = ((i * 190f + camY * 22f) % (h + 100f)) - 50f
        val cw = 68f + (i % 2) * 26f
        drawRect(CreamMilk.copy(alpha = cloudAlpha), Offset(cx, cy), Size(cw, 20f))
        drawRect(CreamMilk.copy(alpha = cloudAlpha), Offset(cx + 14f, cy - 14f), Size(cw - 28f, 16f))
        drawRect(CreamMilk.copy(alpha = cloudAlpha * 0.5f), Offset(cx + 6f, cy + 16f), Size(cw - 12f, 5f))
    }

    // Twinkling pixel stars in higher altitude / space!
    val starAlphaBase = ((meters - 35f) / 28f).coerceIn(0f, 1f)
    if (starAlphaBase > 0.05f) {
        for (i in 0 until 26) {
            val sx = ((i * 137.5f) % w)
            val sy = ((i * 91.3f + camY * 10f) % h)
            val twinkle = (0.45f + 0.55f * sin(clock * 3.5f + i * 1.9f)) * starAlphaBase
            val sz = if (i % 4 == 0) 6f else 4f
            drawRect(
                color = if (i % 5 == 0) ButterGold.copy(alpha = twinkle) else CreamMilk.copy(alpha = twinkle),
                topLeft = Offset(sx, sy),
                size = Size(sz, sz)
            )
        }
    }
}

private fun DrawScope.drawWindStreaks(w: Float, h: Float, wind: Float, clock: Float) {
    val dir = if (wind > 0f) 1f else -1f
    val alpha = (abs(wind) * 0.72f).coerceIn(0.15f, 0.7f)
    for (i in 0 until 9) {
        val raw = ((clock * 280f * abs(wind) + i * 165f) % (w + 140f)) - 70f
        val x = if (dir > 0f) raw else w - raw
        val y = (i * h * 0.11f + 90f) % (h - 140f)
        drawRect(
            color = CreamMilk.copy(alpha = alpha),
            topLeft = Offset(x, y),
            size = Size(34f + (i % 3) * 14f, 4f)
        )
        if (i % 2 == 0) {
            // Cute fluttering mint pixel leaf
            drawRect(
                color = GrassTop.copy(alpha = alpha),
                topLeft = Offset(x + 12f, y + sin(clock * 6f + i) * 8f),
                size = Size(7f, 5f)
            )
        }
    }
}

private fun DrawScope.drawAltitudeMarkers(
    camY: Float,
    pxPerUnit: Float,
    h: Float,
    textMeasurer: TextMeasurer,
    toScreenY: (Float) -> Float
) {
    val baseM = ((camY - 6f) * 3.8f).toInt().coerceAtLeast(10)
    val startM = (baseM / 10) * 10
    for (m in startM..startM + 40 step 10) {
        if (m <= 0) continue
        val wy = m / 3.8f
        val sy = toScreenY(wy)
        if (sy in 80f..(h - 100f)) {
            drawRect(CreamMilk.copy(alpha = 0.42f), Offset(0f, sy), Size(20f, 3f))
            drawText(
                textMeasurer = textMeasurer,
                text = "${m}m",
                topLeft = Offset(24f, sy - 9f),
                style = TextStyle(
                    fontFamily = PressStartFont,
                    fontSize = 8.sp,
                    color = CreamMilk.copy(alpha = 0.58f)
                )
            )
        }
    }
    if (pxPerUnit < 0f) return
}

private fun DrawScope.drawTable(
    tableW: Float,
    tableH: Float,
    pxPerUnit: Float,
    toScreenX: (Float) -> Float,
    toScreenY: (Float) -> Float,
    clock: Float
) {
    val left = toScreenX(-tableW * 0.5f)
    val top = toScreenY(0f)
    val tw = tableW * pxPerUnit
    val th = tableH * pxPerUnit

    // Cozy support pillars stretching down beneath rooftop table
    val legW = 26f
    drawRect(WoodDark, Offset(left + 22f, top + th - 4f), Size(legW, size.height))
    drawRect(WoodDark, Offset(left + tw - 22f - legW, top + th - 4f), Size(legW, size.height))

    // Main wooden beam outline
    drawRect(PlumOutline, Offset(left - 5f, top - 5f), Size(tw + 10f, th + 10f))
    // Plank fill
    drawRect(WoodMid, Offset(left, top), Size(tw, th))
    // Top warm highlight plank
    drawRect(WoodTop, Offset(left, top), Size(tw, th * 0.30f))
    // Lower shaded edge
    drawRect(WoodDark, Offset(left, top + th * 0.72f), Size(tw, th * 0.28f))

    // Pixel wood nails & plank seams
    val seamX1 = left + tw * 0.33f
    val seamX2 = left + tw * 0.66f
    drawRect(WoodDark, Offset(seamX1, top + 6f), Size(4f, th - 12f))
    drawRect(WoodDark, Offset(seamX2, top + 6f), Size(4f, th - 12f))
    drawRect(PlumOutline, Offset(left + 12f, top + 12f), Size(6f, 6f))
    drawRect(PlumOutline, Offset(left + tw - 18f, top + 12f), Size(6f, 6f))

    // Lush rooftop pixel grass trim & little bouncing daisies
    var gx = left + 4f
    var idx = 0
    while (gx < left + tw - 14f) {
        drawRect(GrassDark, Offset(gx, top - 5f), Size(14f, 8f))
        drawRect(GrassTop, Offset(gx + 2f, top - 8f), Size(8f, 6f))
        if (idx % 6 == 2) {
            val sway = sin(clock * 2.4f + idx) * 2f
            drawRect(CreamMilk, Offset(gx + 2f + sway, top - 14f), Size(6f, 6f))
            drawRect(ButterGold, Offset(gx + 4f + sway, top - 12f), Size(2.5f, 2.5f))
        }
        gx += 22f
        idx++
    }
}

private fun DrawScope.drawCranePaw(
    x: Float,
    y: Float,
    swingDeg: Float,
    holding: Boolean
) {
    // Vertical pixel chain cable from top of viewport
    var cy = 0f
    while (cy < y - 6f) {
        drawRect(PlumOutline, Offset(x - 5f, cy), Size(10f, 10f))
        drawRect(CreamMilk, Offset(x - 3f, cy + 2f), Size(6f, 6f))
        cy += 14f
    }

    rotate(degrees = swingDeg, pivot = Offset(x, y)) {
        // Cute chunky white cat-paw crane grabbing piece!
        drawRect(PlumOutline, Offset(x - 22f, y - 14f), Size(44f, 24f))
        drawRect(CreamMilk, Offset(x - 18f, y - 10f), Size(36f, 16f))
        // Pink toe beans!
        drawRect(Color(0xFFFF6B9D), Offset(x - 12f, y - 2f), Size(6f, 6f))
        drawRect(Color(0xFFFF6B9D), Offset(x - 3f, y - 5f), Size(6f, 6f))
        drawRect(Color(0xFFFF6B9D), Offset(x + 6f, y - 2f), Size(6f, 6f))
        // Tiny pincer ears / claws
        val spread = if (holding) 16f else 24f
        drawRect(PlumOutline, Offset(x - spread - 4f, y + 8f), Size(10f, 12f))
        drawRect(PlumOutline, Offset(x + spread - 6f, y + 8f), Size(10f, 12f))
    }
}

private fun DrawScope.drawRainbowRibbon(
    cx: Float,
    cy: Float,
    bw: Float,
    bh: Float,
    clock: Float
) {
    val bands = listOf(
        Color(0xFFFF5252),
        Color(0xFFFF9F43),
        Color(0xFFFFD93D),
        Color(0xFF2ED573),
        Color(0xFF48DBFB),
        Color(0xFF9B5DE5)
    )
    val bandH = (bh * 0.62f) / bands.size
    val startY = cy - bh * 0.31f
    val segW = bw * 0.22f
    for (seg in 0 until 5) {
        val waveY = sin(clock * 10f - seg * 1.15f) * 6f
        val x = cx - bw * 0.48f - (seg + 1) * segW * 0.92f
        val alpha = (0.92f - seg * 0.16f).coerceAtLeast(0.18f)
        bands.forEachIndexed { idx, col ->
            drawRect(
                color = col.copy(alpha = alpha),
                topLeft = Offset(x, startY + idx * bandH + waveY),
                size = Size(segW, bandH + 1f)
            )
        }
    }
}
