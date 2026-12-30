package com.example

import com.example.data.PieceKind
import com.example.game.PhysicsWorld
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhysicsWorldTest {

    @Test
    fun `cat lands and settles stably on table`() {
        val world = PhysicsWorld()
        val cat = world.spawnBody(PieceKind.MOCHI_TABBY, x = 0f, y = 4.0f)

        repeat(240) {
            world.step(1f / 60f, windForce = 0f, laserTarget = null) {}
        }

        assertTrue("Cat should have landed on table", cat.hasLanded)
        assertTrue("Cat should rest near half height", cat.y > 0.78f && cat.y < 1.05f)
        assertTrue("Cat should stay inside table bounds", !cat.fellOut)
        assertEquals(1, world.getStackedCount())
    }

    @Test
    fun `two stacked cats stay upright and build height`() {
        val world = PhysicsWorld()
        val bottom = world.spawnBody(PieceKind.CHONK_LOAF, x = 0f, y = 1.0f)
        repeat(120) {
            world.step(1f / 60f, windForce = 0f, laserTarget = null) {}
        }
        val top = world.spawnBody(PieceKind.MOCHI_TABBY, x = 0f, y = 3.8f)
        repeat(180) {
            world.step(1f / 60f, windForce = 0f, laserTarget = null) {}
        }

        assertTrue("Bottom cat should stay upright", bottom.hasLanded && !bottom.fellOut)
        assertTrue("Top cat should land on bottom cat", top.hasLanded && !top.fellOut)
        assertTrue("Top cat should rest above bottom cat", top.y > bottom.y + 1.0f)
        assertTrue("Tower height should grow", world.getMaxTowerHeight() > 2.5f)
    }

    @Test
    fun `off table cat tumbles into void`() {
        val world = PhysicsWorld()
        world.spawnBody(PieceKind.MOCHI_TABBY, x = 8.0f, y = 2.0f)
        var fellCount = 0
        repeat(180) {
            val fell = world.step(1f / 60f, windForce = 0f, laserTarget = null) {}
            fellCount += fell.size
        }
        assertEquals(1, fellCount)
        assertEquals(0, world.getStackedCount())
    }

    @Test
    fun `yarn ball rolls across table with true circle physics`() {
        val world = PhysicsWorld()
        val ball = world.spawnBody(PieceKind.YARN_BALL, x = -2.0f, y = 1.2f, vx = 2.4f, omega = -3.0f)
        repeat(90) {
            world.step(1f / 60f, windForce = 0f, laserTarget = null) {}
        }
        assertTrue("Yarn ball should be round", ball.isRound)
        assertTrue("Yarn ball should roll significantly rightward", ball.x > -0.2f)
        assertTrue("Yarn ball angle should spin as it rolls", kotlin.math.abs(ball.angle) > 0.6f)
    }

    @Test
    fun `nyan cat floats down slower than regular cat`() {
        val worldA = PhysicsWorld()
        val normal = worldA.spawnBody(PieceKind.MOCHI_TABBY, x = 0f, y = 8.0f)
        val worldB = PhysicsWorld()
        val nyan = worldB.spawnBody(PieceKind.NYAN_CAT, x = 0f, y = 8.0f)

        repeat(35) {
            worldA.step(1f / 60f, windForce = 0f, laserTarget = null) {}
            worldB.step(1f / 60f, windForce = 0f, laserTarget = null) {}
        }

        assertTrue("Nyan cat should glide slower and stay higher", nyan.y > normal.y + 0.35f)
    }

    @Test
    fun `silver and brown bengals stack stably`() {
        val world = PhysicsWorld()
        val silver = world.spawnBody(PieceKind.SILVER_BENGAL, x = 0f, y = 1.2f)
        repeat(120) {
            world.step(1f / 60f, windForce = 0f, laserTarget = null) {}
        }
        val brown = world.spawnBody(PieceKind.BROWN_BENGAL, x = 0f, y = 4.0f)
        repeat(180) {
            world.step(1f / 60f, windForce = 0f, laserTarget = null) {}
        }

        assertTrue("Silver Bengal should rest stably on table", silver.hasLanded && !silver.fellOut)
        assertTrue("Brown Bengal should land on Silver Bengal", brown.hasLanded && !brown.fellOut)
        assertTrue("Brown Bengal should sit above Silver Bengal", brown.y > silver.y + 1.0f)
        assertEquals(2, world.getStackedCount())
        assertEquals(17, PieceKind.entries.size)
    }
}
