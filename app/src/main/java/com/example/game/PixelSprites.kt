package com.example.game

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.data.Expression
import com.example.data.PieceKind

/**
 * Procedural 16-bit retro pixel-art sprite library.
 * Every sprite is drawn onto a crisp integer pixel grid with warm plum outlines (#221A2C),
 * multi-tone shading, specular highlights, and 3 goofy facial expressions.
 * Rendered with FilterQuality.None for authentic nearest-neighbor pixels.
 */
object PixelSprites {

    private val cache = mutableMapOf<Pair<PieceKind, Expression>, ImageBitmap>()

    private const val OL = 0xFF221A2C.toInt()       // warm plum outline
    private const val WHITE = 0xFFFFFBF2.toInt()    // bright cream white
    private const val CREAM = 0xFFFFECCE.toInt()    // soft fur cream
    private const val CHEEK = 0xFFFF6B9D.toInt()    // rosy pink blush
    private const val NOSE = 0xFFFF5C8A.toInt()     // pink nose
    private const val EYE = 0xFF221A2C.toInt()      // eye color
    private const val GOLD = 0xFFFFD93D.toInt()
    private const val GOLD_D = 0xFFD99A14.toInt()
    private const val GOLD_L = 0xFFFFF3A1.toInt()
    private const val TRANSP = 0x00000000

    fun get(kind: PieceKind, expression: Expression = Expression.NORMAL): ImageBitmap {
        return cache.getOrPut(kind to expression) {
            when (kind) {
                PieceKind.MOCHI_TABBY -> buildMochiTabby(expression)
                PieceKind.NOODLE_TUX -> buildNoodleTux(expression)
                PieceKind.CHONK_LOAF -> buildChonkLoaf(expression)
                PieceKind.TINY_BEAN -> buildTinyBean(expression)
                PieceKind.BOX_CAT -> buildBoxCat(expression)
                PieceKind.BUTTER_TOAST -> buildButterToast(expression)
                PieceKind.RUBBER_DUCK -> buildRubberDuck(expression)
                PieceKind.TUNA_CAN -> buildTunaCan(expression)
                PieceKind.YARN_BALL -> buildYarnBall(expression)
                PieceKind.COSMIC_CAT -> buildCosmicCat(expression)
                PieceKind.GRUMPY_CAT -> buildMochiTabby(expression)
                PieceKind.BONGO_CAT -> buildTinyBean(expression)
                PieceKind.KEYBOARD_CAT -> buildBoxCat(expression)
                PieceKind.MAXWELL_CAT -> buildChonkLoaf(expression)
                PieceKind.NYAN_CAT -> buildCosmicCat(expression)
                PieceKind.SILVER_BENGAL -> buildMochiTabby(expression)
                PieceKind.BROWN_BENGAL -> buildNoodleTux(expression)
            }.asImageBitmap()
        }
    }

    private class PixelCanvas(val w: Int, val h: Int) {
        val px = IntArray(w * h) { TRANSP }

        fun set(x: Int, y: Int, c: Int) {
            if (x in 0 until w && y in 0 until h) px[y * w + x] = c
        }

        fun get(x: Int, y: Int): Int =
            if (x in 0 until w && y in 0 until h) px[y * w + x] else TRANSP

        fun fillRect(x0: Int, y0: Int, rw: Int, rh: Int, c: Int) {
            for (y in y0 until y0 + rh) {
                for (x in x0 until x0 + rw) set(x, y, c)
            }
        }

        fun fillRoundRect(x0: Int, y0: Int, rw: Int, rh: Int, c: Int, cutCorner: Int = 1) {
            for (y in y0 until y0 + rh) {
                for (x in x0 until x0 + rw) {
                    val dx = minOf(x - x0, x0 + rw - 1 - x)
                    val dy = minOf(y - y0, y0 + rh - 1 - y)
                    if (dx + dy >= cutCorner) set(x, y, c)
                }
            }
        }

        fun fillEllipse(cx: Float, cy: Float, rx: Float, ry: Float, c: Int) {
            for (y in 0 until h) {
                for (x in 0 until w) {
                    val nx = (x + 0.5f - cx) / rx
                    val ny = (y + 0.5f - cy) / ry
                    if (nx * nx + ny * ny <= 1f) set(x, y, c)
                }
            }
        }

        fun autoOutline(outlineColor: Int = OL) {
            val copy = px.copyOf()
            for (y in 0 until h) {
                for (x in 0 until w) {
                    if (copy[y * w + x] != TRANSP) continue
                    val n = (y > 0 && copy[(y - 1) * w + x] != TRANSP)
                    val s = (y < h - 1 && copy[(y + 1) * w + x] != TRANSP)
                    val wN = (x > 0 && copy[y * w + (x - 1)] != TRANSP)
                    val e = (x < w - 1 && copy[y * w + (x + 1)] != TRANSP)
                    if (n || s || wN || e) px[y * w + x] = outlineColor
                }
            }
        }

        fun drawFace(
            cx: Int,
            cy: Int,
            spread: Int,
            expr: Expression,
            withWhiskers: Boolean = true,
            noseColor: Int = NOSE
        ) {
            // Cheeks
            set(cx - spread - 1, cy + 1, CHEEK)
            set(cx - spread - 2, cy + 1, CHEEK)
            set(cx + spread + 1, cy + 1, CHEEK)
            set(cx + spread + 2, cy + 1, CHEEK)

            when (expr) {
                Expression.NORMAL -> {
                    // Big sparkling pixel eyes
                    fillRect(cx - spread - 1, cy - 1, 2, 2, EYE)
                    set(cx - spread - 1, cy - 1, WHITE)
                    fillRect(cx + spread, cy - 1, 2, 2, EYE)
                    set(cx + spread, cy - 1, WHITE)
                    // Nose & cute w mouth
                    set(cx, cy + 1, noseColor)
                    set(cx - 1, cy + 2, OL)
                    set(cx, cy + 2, OL)
                    set(cx + 1, cy + 2, OL)
                    set(cx - 2, cy + 1, OL)
                    set(cx + 2, cy + 1, OL)
                }
                Expression.PANIC -> {
                    // Goofy O_O wide eyes
                    fillRect(cx - spread - 1, cy - 2, 3, 3, WHITE)
                    set(cx - spread, cy - 1, EYE)
                    set(cx - spread - 1, cy - 2, OL)
                    fillRect(cx + spread - 1, cy - 2, 3, 3, WHITE)
                    set(cx + spread, cy - 1, EYE)
                    set(cx + spread + 1, cy - 2, OL)
                    // Wavy panicked mouth 'o'
                    fillRect(cx - 1, cy + 1, 2, 2, OL)
                    set(cx, cy + 2, CHEEK)
                }
                Expression.HAPPY -> {
                    // Joyful ^ ^ eyes
                    set(cx - spread - 1, cy, OL)
                    set(cx - spread, cy - 1, OL)
                    set(cx - spread + 1, cy, OL)
                    set(cx + spread - 1, cy, OL)
                    set(cx + spread, cy - 1, OL)
                    set(cx + spread + 1, cy, OL)
                    // Big happy grin
                    set(cx, cy + 1, noseColor)
                    set(cx - 2, cy + 1, OL)
                    set(cx - 1, cy + 2, OL)
                    set(cx, cy + 2, OL)
                    set(cx + 1, cy + 2, OL)
                    set(cx + 2, cy + 1, OL)
                }
            }

            if (withWhiskers) {
                set(cx - spread - 3, cy, OL)
                set(cx - spread - 3, cy + 2, OL)
                set(cx + spread + 3, cy, OL)
                set(cx + spread + 3, cy + 2, OL)
            }
        }

        fun toBitmap(): Bitmap = Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
    }

    // 1. MOCHI TABBY (26x19)
    private fun buildMochiTabby(expr: Expression): Bitmap {
        val c = PixelCanvas(26, 19)
        val fur = 0xFFFF9F43.toInt()
        val furD = 0xFFE07326.toInt()
        val furL = 0xFFFFC178.toInt()
        // Ears
        c.fillRect(4, 1, 4, 4, fur)
        c.fillRect(5, 2, 2, 2, CHEEK)
        c.fillRect(18, 1, 4, 4, fur)
        c.fillRect(19, 2, 2, 2, CHEEK)
        // Plump body
        c.fillRoundRect(2, 4, 22, 13, fur, 2)
        // Shading bottom & highlight top
        c.fillRect(3, 15, 20, 2, furD)
        c.fillRect(6, 4, 14, 2, furL)
        // Forehead & cheek tabby stripes
        c.fillRect(10, 4, 2, 3, furD)
        c.fillRect(14, 4, 2, 3, furD)
        c.fillRect(2, 8, 3, 1, furD)
        c.fillRect(2, 10, 2, 1, furD)
        c.fillRect(21, 8, 3, 1, furD)
        c.fillRect(22, 10, 2, 1, furD)
        // Belly patch
        c.fillRoundRect(8, 11, 10, 6, CREAM, 1)
        // Cute tiny paws
        c.fillRect(5, 16, 4, 2, WHITE)
        c.fillRect(17, 16, 4, 2, WHITE)
        // Curled side tail nub
        c.fillRect(23, 12, 2, 3, furD)
        c.autoOutline()
        c.drawFace(12, 10, 4, expr)
        return c.toBitmap()
    }

    // 2. NOODLE TUX (38x14) — Looong tuxedo cat!
    private fun buildNoodleTux(expr: Expression): Bitmap {
        val c = PixelCanvas(38, 14)
        val blk = 0xFF423A57.toInt()
        val blkD = 0xFF2E2740.toInt()
        val blkL = 0xFF60557D.toInt()
        // Ears on left-head side
        c.fillRect(3, 1, 3, 3, blk)
        c.set(4, 2, CHEEK)
        c.fillRect(12, 1, 3, 3, blk)
        c.set(13, 2, CHEEK)
        // Long noodle body
        c.fillRoundRect(2, 3, 33, 9, blk, 2)
        c.fillRect(4, 3, 29, 2, blkL)
        c.fillRect(3, 10, 31, 2, blkD)
        // White tuxedo chest & belly
        c.fillRoundRect(5, 7, 14, 5, WHITE, 1)
        // Little bow tie!
        c.fillRect(8, 10, 3, 2, CHEEK)
        c.set(9, 10, GOLD)
        // White socks (4 dangling paws)
        c.fillRect(5, 11, 3, 2, WHITE)
        c.fillRect(13, 11, 3, 2, WHITE)
        c.fillRect(24, 11, 3, 2, WHITE)
        c.fillRect(30, 11, 3, 2, WHITE)
        // Fluffy tipped tail
        c.fillRect(34, 5, 3, 3, blk)
        c.set(36, 5, WHITE)
        c.autoOutline()
        c.drawFace(9, 7, 3, expr, withWhiskers = true)
        return c.toBitmap()
    }

    // 3. CHONK LOAF (30x21) — Big hefty calico loaf!
    private fun buildChonkLoaf(expr: Expression): Bitmap {
        val c = PixelCanvas(30, 21)
        val brn = 0xFFC47A53.toInt()
        val brnD = 0xFF8C4E30.toInt()
        val brnL = 0xFFE3A176.toInt()
        val spot = 0xFF4A3533.toInt()
        // Tiny ears
        c.fillRect(6, 1, 4, 4, brn)
        c.fillRect(7, 2, 2, 2, CHEEK)
        c.fillRect(20, 1, 4, 4, spot)
        c.fillRect(21, 2, 2, 2, CHEEK)
        // Giant round loaf
        c.fillRoundRect(2, 4, 26, 15, CREAM, 3)
        // Calico patches
        c.fillRoundRect(2, 4, 12, 9, brn, 2)
        c.fillRect(4, 4, 8, 2, brnL)
        c.fillRoundRect(18, 4, 10, 8, spot, 2)
        c.fillRoundRect(20, 12, 8, 6, brn, 2)
        // Bottom belly squish
        c.fillRect(4, 17, 22, 2, brnD)
        c.fillRect(8, 17, 14, 2, PaperTanInt)
        // Tucked little loaf paws
        c.fillRect(7, 18, 4, 2, WHITE)
        c.fillRect(19, 18, 4, 2, WHITE)
        c.autoOutline()
        c.drawFace(14, 11, 5, expr)
        return c.toBitmap()
    }

    private const val PaperTanInt = 0xFFF3D5A5.toInt()

    // 4. TINY BEAN (18x16)
    private fun buildTinyBean(expr: Expression): Bitmap {
        val c = PixelCanvas(18, 16)
        val fur = 0xFFFFD8A8.toInt()
        val furD = 0xFFE0AC70.toInt()
        val cal = 0xFFFF7F50.toInt()
        c.fillRect(3, 1, 3, 4, fur)
        c.set(4, 2, CHEEK)
        c.fillRect(12, 1, 3, 4, cal)
        c.set(13, 2, CHEEK)
        c.fillRoundRect(2, 4, 14, 10, fur, 2)
        c.fillRect(10, 4, 6, 4, cal)
        c.fillRect(4, 12, 10, 2, furD)
        c.fillRect(4, 13, 3, 2, WHITE)
        c.fillRect(11, 13, 3, 2, WHITE)
        c.autoOutline()
        c.drawFace(8, 9, 3, expr, withWhiskers = false)
        return c.toBitmap()
    }

    // 5. BOX CAT (22x21) — Cat peeking out of cardboard box!
    private fun buildBoxCat(expr: Expression): Bitmap {
        val c = PixelCanvas(22, 21)
        val box = 0xFFD99E66.toInt()
        val boxD = 0xFFA66E3E.toInt()
        val boxL = 0xFFF0BE86.toInt()
        val catFur = 0xFFFFFBF2.toInt()
        val catSpot = 0xFF7B6D8D.toInt()
        // Cat head peeking up from inside box
        c.fillRect(5, 1, 3, 4, catFur)
        c.set(6, 2, CHEEK)
        c.fillRect(14, 1, 3, 4, catSpot)
        c.set(15, 2, CHEEK)
        c.fillRoundRect(4, 3, 14, 8, catFur, 1)
        c.fillRect(12, 3, 6, 4, catSpot)
        // Open cardboard flaps
        c.fillRect(1, 9, 3, 3, boxL)
        c.fillRect(18, 9, 3, 3, boxL)
        // Sturdy box body
        c.fillRect(2, 10, 18, 10, box)
        c.fillRect(2, 10, 18, 2, boxL)
        c.fillRect(2, 18, 18, 2, boxD)
        // Shipping tape stripe & silly smile arrow
        c.fillRect(9, 10, 4, 4, CREAM)
        c.fillRect(6, 15, 10, 1, boxD)
        c.set(15, 14, boxD)
        c.set(14, 16, boxD)
        // Little paws draped over front edge
        c.fillRect(5, 9, 3, 2, WHITE)
        c.fillRect(14, 9, 3, 2, WHITE)
        c.autoOutline()
        c.drawFace(10, 6, 3, expr, withWhiskers = false)
        return c.toBitmap()
    }

    // 6. BUTTER TOAST (24x12) — Goof! Slick buttered toast!
    private fun buildButterToast(expr: Expression): Bitmap {
        val c = PixelCanvas(24, 12)
        val crust = 0xFFC27D38.toInt()
        val crumb = 0xFFFFE5A3.toInt()
        val crumbL = 0xFFFFF4CC.toInt()
        c.fillRoundRect(1, 1, 22, 10, crust, 1)
        c.fillRect(3, 3, 18, 6, crumb)
        c.fillRect(4, 3, 16, 2, crumbL)
        // Melting golden butter pat on top!
        c.fillRect(8, 1, 8, 3, GOLD)
        c.fillRect(9, 1, 6, 1, GOLD_L)
        c.fillRect(11, 3, 2, 2, GOLD_D)
        c.autoOutline()
        c.drawFace(11, 6, 4, expr, withWhiskers = false, noseColor = crust)
        return c.toBitmap()
    }

    // 7. RUBBER DUCK (20x19) — Goof! Super bouncy yellow duckie!
    private fun buildRubberDuck(expr: Expression): Bitmap {
        val c = PixelCanvas(20, 19)
        val yel = 0xFFFFEA52.toInt()
        val yelD = 0xFFE6B800.toInt()
        val yelL = 0xFFFFF8A6.toInt()
        val beak = 0xFFFF7F2A.toInt()
        val beakD = 0xFFD9531E.toInt()
        // Tuft
        c.fillRect(8, 1, 3, 2, yelL)
        // Head
        c.fillRoundRect(4, 3, 11, 8, yel, 2)
        c.fillRect(6, 3, 7, 2, yelL)
        // Chubby duck body
        c.fillRoundRect(2, 10, 16, 7, yel, 2)
        c.fillRect(3, 15, 14, 2, yelD)
        // Wing detail
        c.fillRoundRect(5, 11, 7, 4, yelL, 1)
        c.fillRect(5, 14, 7, 1, yelD)
        // Bright orange bill on right-ish center
        c.fillRect(14, 6, 4, 3, beak)
        c.fillRect(14, 8, 4, 1, beakD)
        // Glossy plastic highlight
        c.set(6, 4, WHITE)
        c.set(7, 4, WHITE)
        c.autoOutline()
        // Simple goofy duck eyes
        when (expr) {
            Expression.NORMAL -> {
                c.fillRect(7, 6, 2, 2, EYE); c.set(7, 6, WHITE)
                c.fillRect(11, 6, 2, 2, EYE); c.set(11, 6, WHITE)
                c.set(6, 8, CHEEK); c.set(12, 8, CHEEK)
            }
            Expression.PANIC -> {
                c.fillRect(6, 5, 3, 3, WHITE); c.set(7, 6, EYE)
                c.fillRect(10, 5, 3, 3, WHITE); c.set(11, 6, EYE)
            }
            Expression.HAPPY -> {
                c.set(6, 7, OL); c.set(7, 6, OL); c.set(8, 7, OL)
                c.set(10, 7, OL); c.set(11, 6, OL); c.set(12, 7, OL)
                c.set(6, 8, CHEEK); c.set(12, 8, CHEEK)
            }
        }
        return c.toBitmap()
    }

    // 8. TUNA CAN (26x13) — Goof! Heavy shiny blue tin!
    private fun buildTunaCan(expr: Expression): Bitmap {
        val c = PixelCanvas(26, 13)
        val metal = 0xFFB8C7D9.toInt()
        val metalL = 0xFFEAF2FA.toInt()
        val label = 0xFF48DBFB.toInt()
        val labelD = 0xFF1E9BB8.toInt()
        // Can body
        c.fillRoundRect(2, 2, 22, 9, label, 1)
        // Metallic rims
        c.fillRect(1, 1, 24, 2, metalL)
        c.fillRect(1, 10, 24, 2, metal)
        // Darker side stripe
        c.fillRect(2, 8, 22, 2, labelD)
        // Pull tab on top
        c.fillRect(17, 0, 5, 2, metalL)
        // Cute tiny fish emblem on left
        c.fillRect(4, 5, 3, 2, WHITE)
        c.set(3, 5, WHITE); c.set(3, 7, WHITE)
        c.autoOutline()
        c.drawFace(14, 6, 3, expr, withWhiskers = false, noseColor = WHITE)
        return c.toBitmap()
    }

    // 9. YARN BALL (19x19) — Goof! Bouncy magenta yarn sphere!
    private fun buildYarnBall(expr: Expression): Bitmap {
        val c = PixelCanvas(19, 19)
        val p1 = 0xFFFF6B9D.toInt()
        val p2 = 0xFFD63B70.toInt()
        val pL = 0xFFFFB3CE.toInt()
        c.fillEllipse(9.5f, 9.5f, 7.6f, 7.6f, p1)
        // Yarn wrap stripes
        for (i in 3..15) {
            c.set(i, (i * 0.6f).toInt() + 2, p2)
            c.set(i, 16 - (i * 0.5f).toInt(), pL)
        }
        c.fillRect(5, 4, 4, 2, pL)
        // Trailing loose yarn tail!
        c.set(16, 14, p2); c.set(17, 15, p1); c.set(17, 16, p2); c.set(16, 17, p1)
        c.autoOutline()
        c.drawFace(9, 9, 3, expr, withWhiskers = false, noseColor = GOLD)
        return c.toBitmap()
    }

    // 10. COSMIC CAT (24x21) — Rare sticky royal star queen!
    private fun buildCosmicCat(expr: Expression): Bitmap {
        val c = PixelCanvas(24, 21)
        val purp = 0xFF9B5DE5.toInt()
        val purpD = 0xFF5D2E9E.toInt()
        val purpL = 0xFFD0A9FF.toInt()
        // Golden pixel crown!
        c.fillRect(8, 1, 8, 3, GOLD)
        c.set(8, 0, GOLD_L)
        c.set(11, 0, GOLD_L); c.set(12, 0, GOLD_L)
        c.set(15, 0, GOLD_L)
        c.set(11, 2, CHEEK); c.set(12, 2, CHEEK)
        // Ears
        c.fillRect(3, 3, 4, 4, purp)
        c.set(4, 4, GOLD)
        c.fillRect(17, 3, 4, 4, purp)
        c.set(19, 4, GOLD)
        // Cosmic body
        c.fillRoundRect(2, 6, 20, 13, purp, 2)
        c.fillRect(4, 6, 16, 2, purpL)
        c.fillRect(3, 17, 18, 2, purpD)
        // Star belly & sparkles
        c.fillRoundRect(7, 12, 10, 6, purpD, 1)
        c.set(11, 14, GOLD_L); c.set(12, 14, GOLD_L); c.set(11, 15, GOLD); c.set(12, 13, GOLD)
        c.set(4, 9, GOLD_L); c.set(19, 10, GOLD_L); c.set(5, 16, WHITE)
        // Sticky golden glowing paws!
        c.fillRect(4, 18, 4, 2, GOLD_L)
        c.fillRect(16, 18, 4, 2, GOLD_L)
        c.autoOutline()
        c.drawFace(11, 11, 4, expr, noseColor = GOLD)
        return c.toBitmap()
    }
}
