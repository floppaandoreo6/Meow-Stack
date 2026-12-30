package com.example.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Expression
import com.example.data.PieceKind
import com.example.game.CatArtLoader
import com.example.ui.theme.ButterGold
import com.example.ui.theme.ButterGoldDark
import com.example.ui.theme.CreamMilk
import com.example.ui.theme.PlumDeep
import com.example.ui.theme.PlumOutline
import com.example.ui.theme.PlumPanel
import com.example.ui.theme.PlumSoft
import com.example.ui.theme.TomatoRed

/**
 * Chunky 16-bit retro arcade button with crisp plum outline, top shine, and tactile bevel press.
 */
@Composable
fun PixelButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    bgColor: Color,
    shadowColor: Color,
    textColor: Color = PlumOutline,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    testTag: String = "",
    minHeight: Dp = 52.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (pressed && enabled) 4.dp else 0.dp,
        animationSpec = spring(stiffness = 900f),
        label = "btnPress"
    )

    val actualBg = if (enabled) bgColor else PlumSoft.copy(alpha = 0.5f)
    val actualShadow = if (enabled) shadowColor else PlumDeep
    val actualText = if (enabled) textColor else CreamMilk.copy(alpha = 0.55f)
    val shape = RoundedCornerShape(4.dp)

    Box(
        modifier = modifier
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .height(minHeight + 4.dp)
            .widthIn(min = 48.dp)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = CreamMilk.copy(alpha = 0.35f)),
                onClick = onClick
            )
    ) {
        // Hard bottom shadow / bevel block
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(minHeight)
                .align(Alignment.BottomCenter)
                .background(actualShadow, shape)
                .border(2.5.dp, PlumOutline, shape)
        )
        // Main top face
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(minHeight)
                .offset(y = pressOffset)
                .background(actualBg, shape)
                .border(2.5.dp, PlumOutline, shape)
                .clip(shape)
        ) {
            // Crisp retro top specular highlight bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(Color.White.copy(alpha = if (enabled) 0.32f else 0.08f))
            )
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = actualText,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = if (text.length > 6) 11.sp else 13.sp,
                        letterSpacing = 0.5.sp
                    ),
                    color = actualText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Square retro icon button with guaranteed >= 48.dp touch target.
 */
@Composable
fun PixelIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    bgColor: Color = PlumPanel,
    iconTint: Color = CreamMilk,
    testTag: String = ""
) {
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = modifier
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .size(48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .offset(y = 2.dp)
                .background(PlumOutline, shape)
        )
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(bgColor, shape)
                .border(2.dp, PlumOutline, shape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun PixelPanel(
    modifier: Modifier = Modifier,
    bgColor: Color = PlumPanel.copy(alpha = 0.95f),
    borderColor: Color = PlumOutline,
    accentRim: Color = Color.White.copy(alpha = 0.14f),
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(6.dp)
    Box(modifier = modifier) {
        // Hard drop shadow
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .background(PlumOutline.copy(alpha = 0.72f), shape)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgColor, shape)
                .border(3.dp, borderColor, shape)
                .border(1.5.dp, accentRim, shape)
                .padding(16.dp)
        ) {
            content()
        }
    }
}

@Composable
fun SpriteThumbnail(
    kind: PieceKind,
    expression: Expression = Expression.NORMAL,
    modifier: Modifier = Modifier,
    silhouette: Boolean = false
) {
    val context = LocalContext.current
    val bitmap = remember(kind) { CatArtLoader.get(context, kind) }
    Canvas(modifier = modifier) {
        val bw = bitmap.width.toFloat()
        val bh = bitmap.height.toFloat()
        val scale = minOf(size.width / bw, size.height / bh)
        val dw = (bw * scale).toInt()
        val dh = (bh * scale).toInt()
        val ox = ((size.width - dw) / 2f).toInt()
        val oy = ((size.height - dh) / 2f).toInt()
        drawImage(
            image = bitmap,
            dstOffset = IntOffset(ox, oy),
            dstSize = IntSize(dw, dh),
            filterQuality = FilterQuality.High,
            alpha = if (silhouette) 0.32f else 1f,
            colorFilter = if (silhouette) {
                androidx.compose.ui.graphics.ColorFilter.tint(PlumOutline)
            } else null
        )
        if (expression == Expression.PANIC && !silhouette) {
            val dx = size.width * 0.80f
            val dy = size.height * 0.25f
            drawCircle(color = PlumOutline, radius = size.minDimension * 0.11f, center = Offset(dx, dy))
            drawCircle(color = Color(0xFF48DBFB), radius = size.minDimension * 0.08f, center = Offset(dx, dy))
            drawCircle(color = Color.White, radius = size.minDimension * 0.03f, center = Offset(dx - 2f, dy - 2f))
        }
    }
}

@Composable
fun PixelHeartsBar(
    lives: Int,
    maxLives: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until maxLives) {
            val filled = i < lives
            Canvas(modifier = Modifier.size(20.dp)) {
                val u = size.width / 7f
                val col = if (filled) TomatoRed else PlumOutline.copy(alpha = 0.5f)
                val shine = if (filled) CreamMilk else Color.Transparent
                val pixels = listOf(
                    1 to 1, 2 to 1, 4 to 1, 5 to 1,
                    0 to 2, 1 to 2, 2 to 2, 3 to 2, 4 to 2, 5 to 2, 6 to 2,
                    0 to 3, 1 to 3, 2 to 3, 3 to 3, 4 to 3, 5 to 3, 6 to 3,
                    1 to 4, 2 to 4, 3 to 4, 4 to 4, 5 to 4,
                    2 to 5, 3 to 5, 4 to 5,
                    3 to 6
                )
                for ((px, py) in pixels) {
                    drawRect(
                        color = col,
                        topLeft = Offset(px * u, py * u),
                        size = Size(u + 0.5f, u + 0.5f)
                    )
                }
                if (filled) {
                    drawRect(color = shine, topLeft = Offset(1 * u, 2 * u), size = Size(u, u))
                }
            }
        }
    }
}

@Composable
fun PixelStatBar(
    label: String,
    value: Int,
    max: Int = 5,
    fillColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = CreamMilk.copy(alpha = 0.85f),
            modifier = Modifier.widthIn(min = 38.dp)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 0 until max) {
                Box(
                    modifier = Modifier
                        .size(width = 12.dp, height = 8.dp)
                        .background(if (i < value) fillColor else PlumDeep)
                        .border(1.dp, PlumOutline)
                )
            }
        }
    }
}

@Composable
fun CatnipMeterBar(
    progress: Float,
    armed: Boolean,
    modifier: Modifier = Modifier
) {
    val fillCol = if (armed || progress >= 1f) ButterGold else Color(0xFF2ED573)
    val shape = RoundedCornerShape(3.dp)
    Box(
        modifier = modifier
            .height(10.dp)
            .background(PlumDeep, shape)
            .border(1.5.dp, PlumOutline, shape)
            .clip(shape)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(if (armed) 1f else progress.coerceIn(0f, 1f))
                .background(fillCol)
        )
        if (progress >= 1f || armed) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(ButterGoldDark.copy(alpha = 0.4f))
                    .align(Alignment.BottomCenter)
            )
        }
    }
}
