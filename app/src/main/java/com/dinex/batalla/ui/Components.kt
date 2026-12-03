package com.dinex.batalla.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.dinex.batalla.R
import com.dinex.batalla.game.defOf
import com.dinex.batalla.render.portrait
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Dibuja una pieza del kit de interfaz estirándola sin deformar sus esquinas (9 partes).
 * c = tamaño de la esquina en la imagen; d = tamaño de la esquina en pantalla.
 */
fun DrawScope.nineSlice(img: ImageBitmap, c: Int, d: Float) {
    val sw = img.width; val sh = img.height
    val dw = size.width.roundToInt(); val dh = size.height.roundToInt()
    val k = min(d, min(dw, dh) / 2f).roundToInt()
    val sx = intArrayOf(0, c, sw - c, sw); val sy = intArrayOf(0, c, sh - c, sh)
    val dx = intArrayOf(0, k, dw - k, dw); val dy = intArrayOf(0, k, dh - k, dh)
    for (i in 0..2) for (j in 0..2) {
        if (dx[i + 1] <= dx[i] || dy[j + 1] <= dy[j]) continue
        drawImage(img, IntOffset(sx[i], sy[j]), IntSize(sx[i + 1] - sx[i], sy[j + 1] - sy[j]),
            IntOffset(dx[i], dy[j]), IntSize(dx[i + 1] - dx[i], dy[j + 1] - dy[j]), filterQuality = FilterQuality.Medium)
    }
}

/** Fondo con una pieza del kit (botón, marco). */
@Composable
fun Modifier.kit(id: Int, c: Int, d: Dp): Modifier {
    val img = ImageBitmap.imageResource(id)
    return drawBehind { nineSlice(img, c, d.toPx()) }
}

/** Botón del kit: dorado para la acción principal, naranja para la urgente, verde para el resto. */
@Composable
fun GameButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, gold: Boolean = false, small: Boolean = false,
               enabled: Boolean = true, sub: String? = null, icon: Int? = null, orange: Boolean = false) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    Row(
        modifier
            .graphicsLayer { val k = if (pressed) .94f else 1f; scaleX = k; scaleY = k }
            .alpha(if (enabled) 1f else .5f)
            .kit(if (gold) R.drawable.btn_oro else if (orange) R.drawable.btn_naranja else R.drawable.btn_verde, 44, if (small) 9.dp else 13.dp)
            .clickable(src, null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = if (small) 16.dp else 26.dp, vertical = if (small) 7.dp else 11.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) { Icon(icon, if (small) 16.dp else 22.dp); HSpace(6.dp) }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text, style = if (small) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium,
                color = if (gold) Color(0xFF3A2400) else Color.White, textAlign = TextAlign.Center)
            if (sub != null) Text(sub, style = MaterialTheme.typography.labelSmall, color = if (gold) Color(0xCC3A2400) else Color(0xCCFFFFFF))
        }
    }
}

/** Panel con el marco dorado del kit. */
@Composable
fun GamePanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) = Box(
    modifier.widthIn(max = 520.dp).kit(R.drawable.marco_panel, 70, 26.dp).padding(horizontal = 30.dp, vertical = 24.dp),
) { content() }

/** Ícono del kit (moneda, gema, candado, estrella, corona, pausa, x2, órdenes). */
@Composable
fun Icon(id: Int, size: Dp, modifier: Modifier = Modifier) = Image(painterResource(id), null, modifier.size(size), contentScale = ContentScale.Fit)

@Composable fun CoinIcon(size: Dp = 14.dp) = Icon(R.drawable.ic_moneda, size)
@Composable fun GemIcon(size: Dp = 14.dp) = Icon(R.drawable.ic_gema, size)

@Composable
fun GemPill(gems: Int, modifier: Modifier = Modifier) = Row(
    modifier.background(Color(0xE00B1410), RoundedCornerShape(20.dp)).border(1.5.dp, Pal.Gem, RoundedCornerShape(20.dp)).padding(start = 6.dp, end = 14.dp, top = 3.dp, bottom = 3.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
) { GemIcon(22.dp); Text("$gems", style = MaterialTheme.typography.titleMedium, color = Pal.Text) }

/** Días de Dinex Plus ganados. */
@Composable
fun PlusPill(days: Int, modifier: Modifier = Modifier) = Row(
    modifier.background(Color(0xE0241640), RoundedCornerShape(20.dp)).border(1.5.dp, Pal.PlusLine, RoundedCornerShape(20.dp)).padding(start = 6.dp, end = 14.dp, top = 3.dp, bottom = 3.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
) { Icon(R.drawable.ic_corona, 22.dp); Text("Plus: $days ${if (days == 1) "día" else "días"}", style = MaterialTheme.typography.titleSmall, color = Color.White) }

/** Retrato de una tropa o enemigo; bloqueado = silueta negra. */
@Composable
fun Portrait(type: String, modifier: Modifier, locked: Boolean = false) = Canvas(modifier) { portrait(type, defOf(type), if (locked) Color.Black else null) }

@Composable
fun Speech(text: String, modifier: Modifier = Modifier) = Text(
    text, modifier.background(Color(0xF2FFF6E0), RoundedCornerShape(14.dp, 14.dp, 14.dp, 3.dp)).border(2.dp, Pal.GoldDark, RoundedCornerShape(14.dp, 14.dp, 14.dp, 3.dp))
        .padding(horizontal = 14.dp, vertical = 10.dp),
    style = MaterialTheme.typography.bodyLarge, color = Color(0xFF2A1B00),
)

// ---------- Michi, el hermanito de Dinex ----------
private val MICHI = listOf(R.drawable.michi_1, R.drawable.michi_2, R.drawable.michi_3, R.drawable.michi_4, R.drawable.michi_5, R.drawable.michi_6)

/** Michi, el guía. pose: 1 saluda, 2 feliz, 3 señala, 4 sorprendido, 5 celebra con moneda, 6 triste. */
@Composable
fun Michi(modifier: Modifier, pose: Int = 1, waving: Boolean = true) {
    val tr = rememberInfiniteTransition(label = "michi")
    val rot = if (waving) tr.animateFloat(-4f, 4f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "vaivén").value else 0f
    val hop = tr.animateFloat(0f, 1f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "respira").value
    Image(painterResource(MICHI[(pose - 1).coerceIn(0, 5)]), "Michi", modifier.graphicsLayer {
        rotationZ = rot; transformOrigin = TransformOrigin(.5f, 1f)
        scaleY = 1 + .03f * hop; scaleX = 1 - .015f * hop // respira aunque esté quieto
    }, contentScale = ContentScale.Fit)
}

@Composable fun HSpace(w: Dp) = Spacer(Modifier.width(w))
