package com.example.game

import android.content.Context
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.R
import com.example.data.Expression
import com.example.data.PieceKind

/**
 * Loads and caches realistic transparent PNG cutouts of our meme cats and goofy props.
 * Falls back cleanly to PixelSprites if a resource fails to decode (e.g. headless tests).
 */
object CatArtLoader {

    private val cache = mutableMapOf<PieceKind, ImageBitmap>()

    @DrawableRes
    fun drawableRes(kind: PieceKind): Int = when (kind) {
        PieceKind.MOCHI_TABBY -> R.drawable.cat_mochi_tabby
        PieceKind.NOODLE_TUX -> R.drawable.cat_noodle_tux
        PieceKind.CHONK_LOAF -> R.drawable.cat_chonk_loaf
        PieceKind.TINY_BEAN -> R.drawable.cat_tiny_bean
        PieceKind.BOX_CAT -> R.drawable.cat_box_cat
        PieceKind.BUTTER_TOAST -> R.drawable.cat_butter_toast
        PieceKind.RUBBER_DUCK -> R.drawable.cat_rubber_duck
        PieceKind.TUNA_CAN -> R.drawable.cat_tuna_can
        PieceKind.YARN_BALL -> R.drawable.cat_yarn_ball
        PieceKind.COSMIC_CAT -> R.drawable.cat_cosmic_cat
        PieceKind.GRUMPY_CAT -> R.drawable.cat_grumpy_cat
        PieceKind.BONGO_CAT -> R.drawable.cat_bongo_cat
        PieceKind.KEYBOARD_CAT -> R.drawable.cat_keyboard_cat
        PieceKind.MAXWELL_CAT -> R.drawable.cat_maxwell_cat
        PieceKind.NYAN_CAT -> R.drawable.cat_nyan_cat
        PieceKind.SILVER_BENGAL -> R.drawable.cat_silver_bengal
        PieceKind.BROWN_BENGAL -> R.drawable.cat_brown_bengal
    }

    fun get(context: Context, kind: PieceKind): ImageBitmap {
        return cache.getOrPut(kind) {
            val resId = drawableRes(kind)
            val bmp = BitmapFactory.decodeResource(context.resources, resId)
            bmp?.asImageBitmap() ?: PixelSprites.get(kind, Expression.NORMAL)
        }
    }

    fun preloadAll(context: Context) {
        PieceKind.entries.forEach { get(context, it) }
    }
}
