package com.example.data

import androidx.compose.ui.graphics.Color

enum class GameMode(val label: String, val desc: String) {
    STACK("STACK", "3 lives · Classic"),
    GOOF("GOOF", "60s · Extra goofs"),
    ZEN("ZEN", "Endless · Cozy"),
    BENGAL("Hamilton n Sylvie", "3 lives · Hamilton & Sylvie duo!")
}

enum class ScreenState {
    TITLE,
    PLAYING,
    PAUSED,
    GAME_OVER
}

enum class PieceCategory {
    CAT,
    GOOF,
    RARE,
    SPECIAL
}

enum class Expression {
    NORMAL,
    PANIC,
    HAPPY
}

/**
 * 10 charming cats & goofy physics props with distinct sizes, mass, bounce, and friction.
 * Width/height are in logical world units (table top width = 10.0 units).
 */
enum class PieceKind(
    val id: String,
    val displayName: String,
    val bio: String,
    val category: PieceCategory,
    val width: Float,
    val height: Float,
    val density: Float,
    val restitution: Float,
    val friction: Float,
    val points: Int,
    val massRating: Int,    // 1..5 for dex bar
    val bounceRating: Int,  // 1..5 for dex bar
    val gripRating: Int,    // 1..5 for dex bar
    val spawnWeight: Float,
    val accentColor: Color,
    val stickyOnContact: Boolean = false,
    val isRound: Boolean = false,
    val isSpecialNyan: Boolean = false
) {
    MOCHI_TABBY(
        id = "mochi_tabby",
        displayName = "CHONK TABBY",
        bio = "Plump smiling ginger loaf. Purrs at 120 decibels.",
        category = PieceCategory.CAT,
        width = 1.68f,
        height = 1.79f,
        density = 1.1f,
        restitution = 0.08f,
        friction = 0.76f,
        points = 100,
        massRating = 3,
        bounceRating = 1,
        gripRating = 4,
        spawnWeight = 1.4f,
        accentColor = Color(0xFFFF9F43)
    ),
    NOODLE_TUX(
        id = "noodle_tux",
        displayName = "LONG BOI TUX",
        bio = "Longcat is loooong. Iconic bridge or chaotic seesaw!",
        category = PieceCategory.CAT,
        width = 3.12f,
        height = 1.09f,
        density = 0.95f,
        restitution = 0.08f,
        friction = 0.70f,
        points = 130,
        massRating = 3,
        bounceRating = 1,
        gripRating = 3,
        spawnWeight = 1.08f,
        accentColor = Color(0xFF625A78)
    ),
    CHONK_LOAF(
        id = "chonk_loaf",
        displayName = "OH LAWD LOAF",
        bio = "Absolute unit. Heavy chonk anchors towers (or crushes them).",
        category = PieceCategory.CAT,
        width = 2.02f,
        height = 2.04f,
        density = 1.85f,
        restitution = 0.04f,
        friction = 0.88f,
        points = 150,
        massRating = 5,
        bounceRating = 1,
        gripRating = 5,
        spawnWeight = 0.88f,
        accentColor = Color(0xFFC47A53)
    ),
    TINY_BEAN(
        id = "tiny_bean",
        displayName = "POLITE KITTEN",
        bio = "No thoughts, just polite smile. Cute little wildcard!",
        category = PieceCategory.CAT,
        width = 1.06f,
        height = 1.58f,
        density = 0.78f,
        restitution = 0.14f,
        friction = 0.68f,
        points = 120,
        massRating = 1,
        bounceRating = 2,
        gripRating = 3,
        spawnWeight = 1.15f,
        accentColor = Color(0xFFFFD8A8)
    ),
    BOX_CAT(
        id = "box_cat",
        displayName = "FITS & SITS",
        bio = "Cardboard box king. High-friction stacking champion!",
        category = PieceCategory.CAT,
        width = 2.08f,
        height = 1.46f,
        density = 1.0f,
        restitution = 0.05f,
        friction = 0.92f,
        points = 110,
        massRating = 2,
        bounceRating = 1,
        gripRating = 5,
        spawnWeight = 1.2f,
        accentColor = Color(0xFFD99E66)
    ),
    BUTTER_TOAST(
        id = "butter_toast",
        displayName = "INBREAD CAT",
        bio = "Buttered toast meme! Slides like an ice skate unless wedged.",
        category = PieceCategory.GOOF,
        width = 1.56f,
        height = 1.55f,
        density = 0.88f,
        restitution = 0.12f,
        friction = 0.18f,
        points = 200,
        massRating = 2,
        bounceRating = 2,
        gripRating = 1,
        spawnWeight = 0.88f,
        accentColor = Color(0xFFFFD93D)
    ),
    RUBBER_DUCK(
        id = "rubber_duck",
        displayName = "DRIP DUCK",
        bio = "Cool sunglasses, zero traction, maximum squeaky boing!",
        category = PieceCategory.GOOF,
        width = 1.40f,
        height = 1.66f,
        density = 0.72f,
        restitution = 0.56f,
        friction = 0.52f,
        points = 220,
        massRating = 1,
        bounceRating = 5,
        gripRating = 2,
        spawnWeight = 0.76f,
        accentColor = Color(0xFFFFEA52)
    ),
    TUNA_CAN(
        id = "tuna_can",
        displayName = "SMUDGE TUNA",
        bio = "Unimpressed dinner-table meme cat guarding the heavy tin.",
        category = PieceCategory.GOOF,
        width = 1.32f,
        height = 1.92f,
        density = 1.9f,
        restitution = 0.06f,
        friction = 0.62f,
        points = 170,
        massRating = 5,
        bounceRating = 1,
        gripRating = 3,
        spawnWeight = 0.86f,
        accentColor = Color(0xFF48DBFB)
    ),
    YARN_BALL(
        id = "yarn_ball",
        displayName = "YARN CHAOS",
        bio = "True rolling ball! Rolls off slopes unless you cradle it!",
        category = PieceCategory.GOOF,
        width = 1.60f,
        height = 1.38f,
        density = 0.88f,
        restitution = 0.56f,
        friction = 0.44f,
        points = 280,
        massRating = 2,
        bounceRating = 5,
        gripRating = 1,
        spawnWeight = 1.05f,
        accentColor = Color(0xFFFF6B9D),
        isRound = true
    ),
    COSMIC_CAT(
        id = "cosmic_cat",
        displayName = "SLAY QUEEN",
        bio = "Crowned fluffy meme royalty! Sticky golden paws grip tight!",
        category = PieceCategory.RARE,
        width = 1.84f,
        height = 1.89f,
        density = 1.25f,
        restitution = 0.02f,
        friction = 0.98f,
        points = 350,
        massRating = 4,
        bounceRating = 1,
        gripRating = 5,
        spawnWeight = 0.34f,
        accentColor = Color(0xFFB388FF),
        stickyOnContact = true
    ),
    GRUMPY_CAT(
        id = "grumpy_cat",
        displayName = "GRUMPUS",
        bio = "Hates gravity. Hates stacking. Refuses to bounce.",
        category = PieceCategory.CAT,
        width = 1.48f,
        height = 1.93f,
        density = 1.45f,
        restitution = 0.03f,
        friction = 0.86f,
        points = 160,
        massRating = 4,
        bounceRating = 1,
        gripRating = 5,
        spawnWeight = 0.95f,
        accentColor = Color(0xFFA58D78)
    ),
    BONGO_CAT(
        id = "bongo_cat",
        displayName = "BONGO BOI",
        bio = "Paws up, ready to drum on whoever lands below!",
        category = PieceCategory.CAT,
        width = 1.44f,
        height = 1.81f,
        density = 0.85f,
        restitution = 0.24f,
        friction = 0.62f,
        points = 150,
        massRating = 2,
        bounceRating = 3,
        gripRating = 3,
        spawnWeight = 0.98f,
        accentColor = Color(0xFFFFD8A8)
    ),
    KEYBOARD_CAT(
        id = "keyboard_cat",
        displayName = "MAESTRO CAT",
        bio = "Plays you off the tower with smooth synth chords.",
        category = PieceCategory.CAT,
        width = 1.96f,
        height = 1.95f,
        density = 1.25f,
        restitution = 0.06f,
        friction = 0.80f,
        points = 210,
        massRating = 3,
        bounceRating = 1,
        gripRating = 4,
        spawnWeight = 0.86f,
        accentColor = Color(0xFF48DBFB)
    ),
    MAXWELL_CAT(
        id = "maxwell_cat",
        displayName = "MAXWELL",
        bio = "Suspiciously round tuxedo loaf that loves to spin!",
        category = PieceCategory.CAT,
        width = 1.62f,
        height = 1.76f,
        density = 0.95f,
        restitution = 0.14f,
        friction = 0.36f,
        points = 180,
        massRating = 2,
        bounceRating = 2,
        gripRating = 2,
        spawnWeight = 0.92f,
        accentColor = Color(0xFF7B6D8D)
    ),
    NYAN_CAT(
        id = "nyan_cat",
        displayName = "NYAN CAT",
        bio = "SPECIAL! Rainbow frosting floats gently, sticks tight & gives +500!",
        category = PieceCategory.SPECIAL,
        width = 1.56f,
        height = 1.88f,
        density = 1.15f,
        restitution = 0.02f,
        friction = 0.98f,
        points = 500,
        massRating = 3,
        bounceRating = 1,
        gripRating = 5,
        spawnWeight = 0.42f,
        accentColor = Color(0xFFFF6B9D),
        stickyOnContact = true,
        isSpecialNyan = true
    ),
    SILVER_BENGAL(
        id = "silver_bengal",
        displayName = "Sylvie",
        bio = "Sylvie the sleek spotted silver Bengal! Cozy, poised, and super grippy.",
        category = PieceCategory.RARE,
        width = 1.98f,
        height = 1.61f,
        density = 1.25f,
        restitution = 0.05f,
        friction = 0.84f,
        points = 220,
        massRating = 3,
        bounceRating = 1,
        gripRating = 5,
        spawnWeight = 0.52f,
        accentColor = Color(0xFFB8C2CC)
    ),
    BROWN_BENGAL(
        id = "brown_bengal",
        displayName = "Hamilton",
        bio = "Hamilton the golden-brown Bengal lounge champ with ringed tail balance!",
        category = PieceCategory.RARE,
        width = 2.38f,
        height = 1.60f,
        density = 1.35f,
        restitution = 0.07f,
        friction = 0.82f,
        points = 240,
        massRating = 4,
        bounceRating = 1,
        gripRating = 4,
        spawnWeight = 0.52f,
        accentColor = Color(0xFFC4864D)
    );

    companion object {
        fun fromId(id: String): PieceKind? = entries.firstOrNull { it.id == id }
    }
}

data class SavedStats(
    val bestStack: Int = 0,
    val bestGoof: Int = 0,
    val bestZen: Int = 0,
    val bestBengal: Int = 0,
    val maxHeightMeters: Int = 0,
    val totalStacked: Int = 0,
    val discoveredIds: Set<String> = emptySet(),
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true
) {
    fun bestFor(mode: GameMode): Int = when (mode) {
        GameMode.STACK -> bestStack
        GameMode.GOOF -> bestGoof
        GameMode.ZEN -> bestZen
        GameMode.BENGAL -> bestBengal
    }
}

enum class Biome(val label: String) {
    ROOFTOP("ROOFTOP"),
    SUNSET("SUNSET"),
    CLOUDS("CLOUDS"),
    COSMOS("COSMOS");

    companion object {
        fun fromHeightMeters(meters: Int): Biome = when {
            meters < 25 -> ROOFTOP
            meters < 55 -> SUNSET
            meters < 90 -> CLOUDS
            else -> COSMOS
        }
    }
}

data class HudSnapshot(
    val screen: ScreenState = ScreenState.TITLE,
    val mode: GameMode = GameMode.STACK,
    val score: Int = 0,
    val heightMeters: Int = 0,
    val stackedCount: Int = 0,
    val lives: Int = 3,
    val maxLives: Int = 3,
    val timeRemainingSec: Int = 60,
    val combo: Int = 0,
    val catnipCharge: Float = 0f,     // 0f..1f
    val catnipArmed: Boolean = false,
    val isNewBest: Boolean = false,
    val currentKind: PieceKind = PieceKind.MOCHI_TABBY,
    val nextKind: PieceKind = PieceKind.BOX_CAT,
    val currentRotationQuarter: Int = 0,
    val biome: Biome = Biome.ROOFTOP,
    val windStrength: Float = 0f,     // -1f..1f
    val laserActive: Boolean = false,
    val showGuide: Boolean = false,
    val showControlsHint: Boolean = true,
    val runDiscoveredCount: Int = 0,
    val isTimeUp: Boolean = false,
    val savedStats: SavedStats = SavedStats()
)

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    var maxLife: Float,
    var size: Float,
    var color: Color,
    var gravity: Float = 6.5f,
    var kind: Int = 0 // 0=square pixel, 1=heart, 2=star
)

data class FloatingPopup(
    var x: Float,
    var y: Float,
    var vy: Float,
    var life: Float,
    var maxLife: Float,
    var text: String,
    var color: Color
)
