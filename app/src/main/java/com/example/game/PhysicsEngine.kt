package com.example.game

import com.example.data.Expression
import com.example.data.PieceKind
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec2(val x: Float = 0f, val y: Float = 0f) {
    operator fun plus(o: Vec2) = Vec2(x + o.x, y + o.y)
    operator fun minus(o: Vec2) = Vec2(x - o.x, y - o.y)
    operator fun times(s: Float) = Vec2(x * s, y * s)
    infix fun dot(o: Vec2): Float = x * o.x + y * o.y
    infix fun cross(o: Vec2): Float = x * o.y - y * o.x
    fun lenSq(): Float = x * x + y * y
    fun len(): Float = sqrt(lenSq())
    fun normalized(): Vec2 {
        val l = len()
        return if (l > 1e-6f) Vec2(x / l, y / l) else Vec2(0f, 1f)
    }
}

private fun rotateVec(v: Vec2, angle: Float): Vec2 {
    val c = cos(angle)
    val s = sin(angle)
    return Vec2(v.x * c - v.y * s, v.x * s + v.y * c)
}

private fun crossSV(s: Float, v: Vec2): Vec2 = Vec2(-s * v.y, s * v.x)

class RigidBody(
    val id: Int,
    val kind: PieceKind,
    var x: Float,
    var y: Float,
    var angle: Float = 0f,
    val isStatic: Boolean = false,
    val customW: Float = kind.width,
    val customH: Float = kind.height,
    var hasCatnipGlue: Boolean = kind.stickyOnContact
) {
    val halfW: Float = customW * 0.5f
    val halfH: Float = customH * 0.5f
    val isRound: Boolean = !isStatic && kind.isRound
    val radius: Float = min(halfW, halfH) * 0.98f

    var vx: Float = 0f
    var vy: Float = 0f
    var omega: Float = 0f

    val mass: Float = if (isStatic) 0f else if (isRound) {
        (Math.PI.toFloat() * radius * radius * kind.density)
    } else {
        customW * customH * kind.density
    }
    val invMass: Float = if (isStatic) 0f else 1f / mass
    val inertia: Float = if (isStatic) 0f else if (isRound) {
        0.5f * mass * radius * radius
    } else {
        mass * (customW * customW + customH * customH) / 12f
    }
    val invInertia: Float = if (isStatic) 0f else 1f / inertia

    var restitution: Float = if (isStatic) 0.05f else kind.restitution
    var friction: Float = if (isStatic) 0.88f else kind.friction

    // Gameplay & animation state
    var hasLanded: Boolean = isStatic
    var landedTimer: Float = 0f
    var happyTimer: Float = 0f
    var panicTimer: Float = 0f
    var squash: Float = 0f
    var squashVel: Float = 0f
    var expression: Expression = Expression.NORMAL
    var fellOut: Boolean = false
    var age: Float = 0f
    var glued: Boolean = false
    var settled: Boolean = isStatic
    var settleCounter: Float = 0f

    // Reusable corner array (0=BL, 1=BR, 2=TR, 3=TL in local frame rotated by angle)
    fun getCorners(): Array<Vec2> {
        val c = cos(angle)
        val s = sin(angle)
        val ax = Vec2(c * halfW, s * halfW)
        val ay = Vec2(-s * halfH, c * halfH)
        return arrayOf(
            Vec2(x - ax.x - ay.x, y - ax.y - ay.y),
            Vec2(x + ax.x - ay.x, y + ax.y - ay.y),
            Vec2(x + ax.x + ay.x, y + ax.y + ay.y),
            Vec2(x - ax.x + ay.x, y - ax.y + ay.y)
        )
    }

    fun getAxisX(): Vec2 = Vec2(cos(angle), sin(angle))
    fun getAxisY(): Vec2 = Vec2(-sin(angle), cos(angle))

    fun localToWorld(local: Vec2): Vec2 {
        val r = rotateVec(local, angle)
        return Vec2(x + r.x, y + r.y)
    }

    fun worldToLocal(world: Vec2): Vec2 = rotateVec(Vec2(world.x - x, world.y - y), -angle)

    fun topY(): Float {
        if (isRound) return y + radius
        val c = abs(cos(angle))
        val s = abs(sin(angle))
        return y + halfW * s + halfH * c
    }

    fun bottomY(): Float {
        if (isRound) return y - radius
        val c = abs(cos(angle))
        val s = abs(sin(angle))
        return y - (halfW * s + halfH * c)
    }
}

data class WeldJoint(
    val bodyA: RigidBody,
    val bodyB: RigidBody,
    val localOffsetB: Vec2,    // position of B's center expressed in A's local space
    val relativeAngle: Float   // angleB - angleA
)

private data class ContactPoint(
    val point: Vec2,
    val penetration: Float
)

private data class Manifold(
    val a: RigidBody,
    val b: RigidBody,
    val normal: Vec2, // points from A to B
    val contacts: List<ContactPoint>
)

data class CollisionEvent(
    val bodyA: RigidBody,
    val bodyB: RigidBody,
    val point: Vec2,
    val impactSpeed: Float,
    val firstLandingBody: RigidBody?
)

/**
 * Deterministic 2D OBB Rigid-Body Physics Engine (Box2D-Lite style).
 * Uses SAT + Sutherland-Hodgman edge clipping for stable 2-point contact manifolds
 * and a sequential impulse solver with Baumgarte stabilization.
 */
class PhysicsWorld {

    val tableWidth = 8.2f
    val tableHeight = 1.4f
    val gravity = -13.8f
    val fallKillY = -5.5f

    val tableBody = RigidBody(
        id = 0,
        kind = PieceKind.MOCHI_TABBY,
        x = 0f,
        y = -tableHeight * 0.5f,
        angle = 0f,
        isStatic = true,
        customW = tableWidth,
        customH = tableHeight,
        hasCatnipGlue = false
    )

    val bodies = mutableListOf<RigidBody>()
    private val weldJoints = mutableListOf<WeldJoint>()
    private var nextId = 1

    fun reset() {
        bodies.clear()
        weldJoints.clear()
        nextId = 1
    }

    fun spawnBody(
        kind: PieceKind,
        x: Float,
        y: Float,
        angle: Float = 0f,
        vx: Float = 0f,
        vy: Float = 0f,
        omega: Float = 0f,
        hasCatnipGlue: Boolean = kind.stickyOnContact
    ): RigidBody {
        val b = RigidBody(
            id = nextId++,
            kind = kind,
            x = x,
            y = y,
            angle = angle,
            isStatic = false,
            hasCatnipGlue = hasCatnipGlue
        )
        b.vx = vx
        b.vy = vy
        b.omega = omega
        bodies.add(b)
        return b
    }

    fun step(
        dt: Float,
        windForce: Float,
        laserTarget: Vec2?,
        onCollision: (CollisionEvent) -> Unit
    ): List<RigidBody> {
        val clampedDt = dt.coerceIn(0f, 0.04f)
        if (clampedDt <= 0f) return emptyList()

        val subSteps = 4
        val subDt = clampedDt / subSteps
        val fellOutList = mutableListOf<RigidBody>()
        val eventMap = HashMap<Long, CollisionEvent>()

        repeat(subSteps) {
            // 1. Apply forces & integrate velocities
            for (b in bodies) {
                if (b.isStatic || b.fellOut) continue
                b.age += subDt
                // Nyan Cat special gentle float-glide while falling!
                val gScale = if (!b.hasLanded && b.kind.isSpecialNyan) 0.68f else 1.0f
                b.vy += gravity * gScale * subDt

                // Gentle wind push on airborne or higher pieces
                if (abs(windForce) > 0.02f) {
                    val altFactor = if (!b.hasLanded) 1.0f else ((b.y / 14f).coerceIn(0f, 0.85f))
                    val massScale = (1.1f / (b.mass + 0.5f)).coerceIn(0.35f, 1.3f)
                    val rollWindBoost = if (b.isRound) 1.55f else 1.0f
                    b.vx += windForce * altFactor * massScale * rollWindBoost * 1.45f * subDt
                }

                // Goofy laser pointer wiggle distraction!
                if (laserTarget != null && b.hasLanded && (b.kind.category.name == "CAT" || b.kind.isSpecialNyan) && b.y > -0.5f) {
                    val dx = laserTarget.x - b.x
                    val dy = laserTarget.y - b.y
                    val distSq = dx * dx + dy * dy
                    if (distSq < 36f && distSq > 0.25f) {
                        val wiggle = sin(b.age * 16f + b.id) * 0.65f
                        b.omega += (dx.coerceIn(-1f, 1f) * 0.55f + wiggle) * subDt
                    }
                }

                // Soft air damping (round balls barely damp so they keep rolling!)
                val linDamp = when {
                    b.isRound -> 0.999f
                    b.settled -> 0.90f
                    else -> 0.996f
                }
                val angDamp = when {
                    b.isRound -> 0.9985f
                    b.settled -> 0.85f
                    else -> 0.992f
                }
                b.vx *= linDamp
                b.vy *= linDamp
                b.omega *= angDamp

                // Clamp extreme chaos speeds
                b.vx = b.vx.coerceIn(-18f, 18f)
                b.vy = b.vy.coerceIn(-22f, 14f)
                b.omega = b.omega.coerceIn(if (b.isRound) -16f else -9f, if (b.isRound) 16f else 9f)
            }

            // 2. Detect collisions
            val manifolds = mutableListOf<Manifold>()
            for (i in bodies.indices) {
                val b = bodies[i]
                if (b.fellOut) continue
                detectCollision(tableBody, b)?.let { manifolds.add(it) }
                for (j in i + 1 until bodies.size) {
                    val b2 = bodies[j]
                    if (b2.fellOut) continue
                    // Quick broadphase AABB reject
                    val maxR = max(b.halfW, b.halfH) + max(b2.halfW, b2.halfH) + 0.8f
                    if (abs(b.x - b2.x) > maxR || abs(b.y - b2.y) > maxR) continue
                    detectCollision(b, b2)?.let { manifolds.add(it) }
                }
            }

            // 3. Solve velocity impulses (10 iterations for rock-solid stacking)
            val iterations = 10
            for (iter in 0 until iterations) {
                for (m in manifolds) {
                    solveManifold(m, iter == 0, eventMap)
                }
                for (j in weldJoints) {
                    solveWeldJoint(j, subDt)
                }
            }

            // 4. Integrate positions
            for (b in bodies) {
                if (b.isStatic || b.fellOut) continue
                b.x += b.vx * subDt
                b.y += b.vy * subDt
                b.angle += b.omega * subDt
            }

            // 5. Baumgarte position correction (prevents sinking)
            for (m in manifolds) {
                correctPositions(m)
            }
        }

        // 6. Emit strongest collision events & form sticky catnip welds
        for (ev in eventMap.values) {
            if (ev.firstLandingBody != null) {
                val landed = ev.firstLandingBody
                val other = if (landed === ev.bodyA) ev.bodyB else ev.bodyA
                if (landed.hasCatnipGlue && !landed.glued && !other.fellOut) {
                    attachGlue(other, landed)
                }
            }
            onCollision(ev)
        }

        // 7. Update squash/stretch spring, expressions, settle timers, & fall-out check
        val iterator = bodies.iterator()
        while (iterator.hasNext()) {
            val b = iterator.next()
            // Spring squash back toward 0
            val k = 190f
            val damp = 14f
            val acc = -k * b.squash - damp * b.squashVel
            b.squashVel += acc * clampedDt
            b.squash += b.squashVel * clampedDt
            b.squash = b.squash.coerceIn(-0.18f, 0.34f)

            if (b.hasLanded) b.landedTimer += clampedDt
            if (b.happyTimer > 0f) b.happyTimer -= clampedDt
            if (b.panicTimer > 0f) b.panicTimer -= clampedDt

            val speed = sqrt(b.vx * b.vx + b.vy * b.vy)
            val canSleep = !b.isRound || (speed < 0.04f && abs(b.omega) < 0.08f)
            if (b.hasLanded && canSleep && speed < 0.22f && abs(b.omega) < 0.25f) {
                b.settleCounter += clampedDt
                if (b.settleCounter > 0.35f) {
                    b.settled = true
                }
            } else if (!canSleep || speed > 0.48f || abs(b.omega) > 0.5f) {
                b.settled = false
                b.settleCounter = 0f
            }

            // Expressive retro faces!
            val tilted = abs(normalizeAngle(b.angle))
            b.expression = when {
                b.y < -0.25f || b.vy < -5.2f || b.panicTimer > 0f || (tilted > 0.65f && abs(b.omega) > 1.2f) ->
                    Expression.PANIC
                b.happyTimer > 0f || (b.settled && b.hasLanded) ->
                    Expression.HAPPY
                else -> Expression.NORMAL
            }

            if (b.y < fallKillY) {
                b.fellOut = true
                fellOutList.add(b)
                weldJoints.removeAll { it.bodyA === b || it.bodyB === b }
                iterator.remove()
            }
        }

        return fellOutList
    }

    private fun attachGlue(anchor: RigidBody, sticker: RigidBody) {
        sticker.glued = true
        val localOff = anchor.worldToLocal(Vec2(sticker.x, sticker.y))
        weldJoints.add(
            WeldJoint(
                bodyA = anchor,
                bodyB = sticker,
                localOffsetB = localOff,
                relativeAngle = sticker.angle - anchor.angle
            )
        )
    }

    private fun solveWeldJoint(j: WeldJoint, dt: Float) {
        val a = j.bodyA
        val b = j.bodyB
        if (b.fellOut || a.fellOut) return

        val desiredPos = a.localToWorld(j.localOffsetB)
        val errX = desiredPos.x - b.x
        val errY = desiredPos.y - b.y
        val errAngle = normalizeAngle((a.angle + j.relativeAngle) - b.angle)

        val totalInvMass = a.invMass + b.invMass
        if (totalInvMass > 0f) {
            val kPos = 0.52f
            val ix = errX * kPos / totalInvMass
            val iy = errY * kPos / totalInvMass
            if (!a.isStatic) {
                a.x -= ix * a.invMass * 0.45f
                a.y -= iy * a.invMass * 0.45f
                a.vx += (b.vx - a.vx) * 0.25f * a.invMass / totalInvMass
                a.vy += (b.vy - a.vy) * 0.25f * a.invMass / totalInvMass
            }
            if (!b.isStatic) {
                b.x += ix * b.invMass * 0.9f
                b.y += iy * b.invMass * 0.9f
                b.vx += (a.vx - b.vx) * 0.55f
                b.vy += (a.vy - b.vy) * 0.55f
            }
        }

        val totalInvI = a.invInertia + b.invInertia
        if (totalInvI > 0f) {
            val angPull = errAngle * 0.48f
            if (!a.isStatic) {
                a.angle -= angPull * (a.invInertia / totalInvI) * 0.35f
                a.omega += (b.omega - a.omega) * 0.15f
            }
            if (!b.isStatic) {
                b.angle += angPull * (b.invInertia / totalInvI) * 0.85f
                b.omega += (a.omega - b.omega) * 0.5f
            }
        }

        // Prevent NaN / drift if joint gets extreme (rare edge case)
        if (dt > 0f && (errX * errX + errY * errY) > 6f) {
            b.glued = false
        }
    }

    private fun solveManifold(
        m: Manifold,
        recordEvents: Boolean,
        eventMap: MutableMap<Long, CollisionEvent>
    ) {
        val a = m.a
        val b = m.b
        val n = m.normal
        val contactCount = m.contacts.size.toFloat()
        if (contactCount <= 0f) return

        val mu = sqrt(a.friction * b.friction)
        val rest = max(a.restitution, b.restitution)

        for (c in m.contacts) {
            val ra = c.point - Vec2(a.x, a.y)
            val rb = c.point - Vec2(b.x, b.y)

            val va = Vec2(a.vx, a.vy) + crossSV(a.omega, ra)
            val vb = Vec2(b.vx, b.vy) + crossSV(b.omega, rb)
            val rv = vb - va

            val velAlongNormal = rv dot n
            if (velAlongNormal > 0f) continue

            // Record landing even on gentle low-speed placement
            if (recordEvents) {
                val impact = -velAlongNormal
                if (!b.hasLanded && a.hasLanded && impact >= 0f) {
                    b.hasLanded = true
                    b.happyTimer = 1.0f
                    val key = (min(a.id, b.id).toLong() shl 32) or (max(a.id, b.id).toLong() and 0xffffffffL)
                    eventMap[key] = CollisionEvent(a, b, c.point, impact, b)
                } else if (!a.hasLanded && b.hasLanded && impact >= 0f) {
                    a.hasLanded = true
                    a.happyTimer = 1.0f
                    val key = (min(a.id, b.id).toLong() shl 32) or (max(a.id, b.id).toLong() and 0xffffffffL)
                    eventMap[key] = CollisionEvent(a, b, c.point, impact, a)
                }
                if (impact > 0.7f) {
                    val key = (min(a.id, b.id).toLong() shl 32) or (max(a.id, b.id).toLong() and 0xffffffffL)
                    val prev = eventMap[key]
                    if (prev == null || impact > prev.impactSpeed) {
                        if (impact > 1.2f) {
                            val sq = (impact * 0.042f).coerceAtMost(0.30f)
                            if (!a.isStatic) a.squash = max(a.squash, sq * 0.5f)
                            if (!b.isStatic) b.squash = max(b.squash, sq)
                            if (impact > 4.2f) {
                                if (!a.isStatic) a.settled = false
                                if (!b.isStatic) b.settled = false
                            }
                        }
                        eventMap[key] = CollisionEvent(a, b, c.point, impact, prev?.firstLandingBody)
                    }
                }
            }

            // Suppress micro-bounce at low velocity so stacks rest cleanly
            val e = if (-velAlongNormal < 1.35f) 0f else rest

            val raCrossN = ra cross n
            val rbCrossN = rb cross n
            val invMassSum = a.invMass + b.invMass +
                raCrossN * raCrossN * a.invInertia +
                rbCrossN * rbCrossN * b.invInertia
            if (invMassSum <= 1e-6f) continue

            val j = (-(1f + e) * velAlongNormal) / (invMassSum * contactCount)
            val impulse = n * j

            if (!a.isStatic) {
                a.vx -= impulse.x * a.invMass
                a.vy -= impulse.y * a.invMass
                a.omega -= (ra cross impulse) * a.invInertia
            }
            if (!b.isStatic) {
                b.vx += impulse.x * b.invMass
                b.vy += impulse.y * b.invMass
                b.omega += (rb cross impulse) * b.invInertia
            }

            // Tangent Coulomb friction impulse
            val va2 = Vec2(a.vx, a.vy) + crossSV(a.omega, ra)
            val vb2 = Vec2(b.vx, b.vy) + crossSV(b.omega, rb)
            val rv2 = vb2 - va2
            val tRaw = rv2 - n * (rv2 dot n)
            if (tRaw.lenSq() > 1e-8f) {
                val t = tRaw.normalized()
                val raCrossT = ra cross t
                val rbCrossT = rb cross t
                val invMassT = a.invMass + b.invMass +
                    raCrossT * raCrossT * a.invInertia +
                    rbCrossT * rbCrossT * b.invInertia
                val jtRaw = -(rv2 dot t) / (invMassT * contactCount)
                val maxFriction = j * mu
                val jt = jtRaw.coerceIn(-maxFriction, maxFriction)
                val frictionImpulse = t * jt
                if (!a.isStatic) {
                    a.vx -= frictionImpulse.x * a.invMass
                    a.vy -= frictionImpulse.y * a.invMass
                    a.omega -= (ra cross frictionImpulse) * a.invInertia
                }
                if (!b.isStatic) {
                    b.vx += frictionImpulse.x * b.invMass
                    b.vy += frictionImpulse.y * b.invMass
                    b.omega += (rb cross frictionImpulse) * b.invInertia
                }
            }
        }
    }

    private fun correctPositions(m: Manifold) {
        val maxPen = m.contacts.maxOfOrNull { it.penetration } ?: 0f
        val slop = 0.014f
        val percent = 0.44f
        val invMassSum = m.a.invMass + m.b.invMass
        if (invMassSum <= 0f || maxPen <= slop) return
        val corrMag = ((maxPen - slop) / invMassSum) * percent
        val cx = m.normal.x * corrMag
        val cy = m.normal.y * corrMag
        if (!m.a.isStatic) {
            m.a.x -= cx * m.a.invMass
            m.a.y -= cy * m.a.invMass
        }
        if (!m.b.isStatic) {
            m.b.x += cx * m.b.invMass
            m.b.y += cy * m.b.invMass
        }
    }

    private fun detectCollision(a: RigidBody, b: RigidBody): Manifold? = when {
        a.isRound && b.isRound -> detectCircleCircle(a, b)
        a.isRound && !b.isRound -> detectCircleOBB(a, b, flipNormal = true)
        !a.isRound && b.isRound -> detectCircleOBB(b, a, flipNormal = false)
        else -> detectOBB(a, b)
    }

    private fun detectCircleCircle(a: RigidBody, b: RigidBody): Manifold? {
        val diff = Vec2(b.x - a.x, b.y - a.y)
        val rSum = a.radius + b.radius
        val distSq = diff.lenSq()
        if (distSq >= rSum * rSum) return null
        val dist = sqrt(distSq)
        val normal = if (dist > 1e-5f) diff * (1f / dist) else Vec2(0f, 1f)
        val point = Vec2(a.x + normal.x * a.radius, a.y + normal.y * a.radius)
        return Manifold(a, b, normal, listOf(ContactPoint(point, rSum - dist)))
    }

    /**
     * Exact Circle-vs-OBB contact detection. Normal in returned Manifold points from A to B.
     */
    private fun detectCircleOBB(circle: RigidBody, box: RigidBody, flipNormal: Boolean): Manifold? {
        val local = box.worldToLocal(Vec2(circle.x, circle.y))
        val clampedX = local.x.coerceIn(-box.halfW, box.halfW)
        val clampedY = local.y.coerceIn(-box.halfH, box.halfH)
        var closest = Vec2(clampedX, clampedY)
        var localNormal: Vec2
        val penetration: Float

        val dx = local.x - clampedX
        val dy = local.y - clampedY
        val distSq = dx * dx + dy * dy
        if (distSq > 1e-8f) {
            if (distSq >= circle.radius * circle.radius) return null
            val dist = sqrt(distSq)
            localNormal = Vec2(dx / dist, dy / dist)
            penetration = circle.radius - dist
        } else {
            // Circle center is inside the box: push out along nearest face
            val distRight = box.halfW - local.x
            val distLeft = box.halfW + local.x
            val distTop = box.halfH - local.y
            val distBot = box.halfH + local.y
            val minDist = min(min(distRight, distLeft), min(distTop, distBot))
            when (minDist) {
                distTop -> {
                    closest = Vec2(local.x, box.halfH)
                    localNormal = Vec2(0f, 1f)
                }
                distBot -> {
                    closest = Vec2(local.x, -box.halfH)
                    localNormal = Vec2(0f, -1f)
                }
                distRight -> {
                    closest = Vec2(box.halfW, local.y)
                    localNormal = Vec2(1f, 0f)
                }
                else -> {
                    closest = Vec2(-box.halfW, local.y)
                    localNormal = Vec2(-1f, 0f)
                }
            }
            penetration = circle.radius + minDist
        }

        val worldPoint = box.localToWorld(closest)
        val normalBoxToCircle = rotateVec(localNormal, box.angle)
        return if (flipNormal) {
            Manifold(circle, box, normalBoxToCircle * -1f, listOf(ContactPoint(worldPoint, penetration)))
        } else {
            Manifold(box, circle, normalBoxToCircle, listOf(ContactPoint(worldPoint, penetration)))
        }
    }

    /**
     * Exact OBB-vs-OBB SAT detection + Sutherland-Hodgman edge clipping for 1 or 2 contact points.
     */
    private fun detectOBB(a: RigidBody, b: RigidBody): Manifold? {
        val cornersA = a.getCorners()
        val cornersB = b.getCorners()
        val axes = arrayOf(a.getAxisX(), a.getAxisY(), b.getAxisX(), b.getAxisY())

        var minOverlap = Float.MAX_VALUE
        var bestAxis = axes[0]
        var bestAxisIdx = 0

        for (i in axes.indices) {
            val axis = axes[i]
            val (minA, maxA) = project(cornersA, axis)
            val (minB, maxB) = project(cornersB, axis)
            val overlap = min(maxA, maxB) - max(minA, minB)
            if (overlap <= 0f) return null
            // Slight bias toward body A's axis for temporal coherence
            val adjusted = if (i < 2) overlap * 0.995f else overlap
            if (adjusted < minOverlap) {
                minOverlap = overlap
                bestAxis = axis
                bestAxisIdx = i
            }
        }

        // Ensure normal points from A to B
        val d = Vec2(b.x - a.x, b.y - a.y)
        var normal = bestAxis
        if ((d dot normal) < 0f) normal = normal * -1f

        val refIsA = bestAxisIdx < 2
        val refBody = if (refIsA) a else b
        val incBody = if (refIsA) b else a
        val refCorners = if (refIsA) cornersA else cornersB
        val incCorners = if (refIsA) cornersB else cornersA
        val refNormal = if (refIsA) normal else normal * -1f

        // Find reference edge whose outward normal matches refNormal best
        val (refV1, refV2) = findBestEdge(refCorners, refNormal)
        // Find incident edge most anti-parallel to refNormal
        val (incV1, incV2) = findBestEdge(incCorners, refNormal * -1f)

        val refDir = (refV2 - refV1).normalized()
        val sideOffset1 = refDir dot refV1
        val clipped1 = clipSegment(listOf(incV1, incV2), refDir, sideOffset1)
        if (clipped1.size < 2) {
            val fallback = (incV1 + incV2) * 0.5f
            return Manifold(a, b, normal, listOf(ContactPoint(fallback, minOverlap)))
        }

        val sideOffset2 = (refDir * -1f) dot refV2
        val clipped2 = clipSegment(clipped1, refDir * -1f, sideOffset2)

        val refPlaneOffset = refNormal dot refV1
        val contacts = mutableListOf<ContactPoint>()
        for (p in clipped2) {
            val pen = refPlaneOffset - (refNormal dot p)
            if (pen >= -0.01f) {
                contacts.add(ContactPoint(p, max(pen, 0f)))
            }
        }
        if (contacts.isEmpty()) {
            val mid = (incV1 + incV2) * 0.5f
            return Manifold(a, b, normal, listOf(ContactPoint(mid, minOverlap)))
        }

        // Prevent refBody-only bias: normal always points A -> B
        return Manifold(a, b, normal, contacts)
    }

    private fun project(corners: Array<Vec2>, axis: Vec2): Pair<Float, Float> {
        var mn = Float.MAX_VALUE
        var mx = -Float.MAX_VALUE
        for (c in corners) {
            val p = c dot axis
            if (p < mn) mn = p
            if (p > mx) mx = p
        }
        return mn to mx
    }

    private fun findBestEdge(corners: Array<Vec2>, normal: Vec2): Pair<Vec2, Vec2> {
        var bestDot = -Float.MAX_VALUE
        var bestIdx = 0
        for (i in 0 until 4) {
            val v1 = corners[i]
            val v2 = corners[(i + 1) % 4]
            val edge = v2 - v1
            // Outward normal for CCW polygon edge (edge.y, -edge.x)
            val edgeNormal = Vec2(edge.y, -edge.x).normalized()
            val d = edgeNormal dot normal
            if (d > bestDot) {
                bestDot = d
                bestIdx = i
            }
        }
        return corners[bestIdx] to corners[(bestIdx + 1) % 4]
    }

    private fun clipSegment(pts: List<Vec2>, normal: Vec2, offset: Float): List<Vec2> {
        val out = mutableListOf<Vec2>()
        if (pts.size < 2) return out
        val p1 = pts[0]
        val p2 = pts[1]
        val d1 = (normal dot p1) - offset
        val d2 = (normal dot p2) - offset
        if (d1 >= 0f) out.add(p1)
        if (d2 >= 0f) out.add(p2)
        if (d1 * d2 < 0f) {
            val t = d1 / (d1 - d2)
            out.add(Vec2(p1.x + (p2.x - p1.x) * t, p1.y + (p2.y - p1.y) * t))
        }
        return out
    }

    fun getMaxTowerHeight(): Float {
        var maxY = 0f
        for (b in bodies) {
            if (!b.fellOut && b.hasLanded && b.y > -0.2f) {
                maxY = max(maxY, b.topY())
            }
        }
        return maxY
    }

    fun getTopSupportBodyAtX(worldX: Float): RigidBody {
        var best: RigidBody = tableBody
        var bestY = 0f
        for (b in bodies) {
            if (b.fellOut || !b.hasLanded) continue
            val reach = max(b.halfW, b.halfH) + 0.5f
            if (abs(b.x - worldX) <= reach) {
                val top = b.topY()
                if (top > bestY) {
                    bestY = top
                    best = b
                }
            }
        }
        return best
    }

    fun getStackedCount(): Int = bodies.count { !it.fellOut && it.hasLanded }

    companion object {
        fun normalizeAngle(a: Float): Float {
            var r = a
            val pi = Math.PI.toFloat()
            val twoPi = pi * 2f
            while (r > pi) r -= twoPi
            while (r < -pi) r += twoPi
            return r
        }
    }
}
