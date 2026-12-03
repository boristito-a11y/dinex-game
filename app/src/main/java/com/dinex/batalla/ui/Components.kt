package com.dinex.batalla.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.dinex.batalla.R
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dinex.batalla.game.defOf
import com.dinex.batalla.render.at
import com.dinex.batalla.render.circle
import com.dinex.batalla.render.line
import com.dinex.batalla.render.oval
import com.dinex.batalla.render.portrait
import com.dinex.batalla.render.shape
import com.dinex.batalla.render.vgrad

/** Botón con relieve, estilo videojuego. gold = acción principal. */
@Composable
fun GameButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, gold: Boolean = false, small: Boolean = false,
               enabled: Boolean = true, sub: String? = null) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val drop = if (small) 2.dp else 4.dp
    val shape = RoundedCornerShape(if (small) 6.dp else 8.dp)
    val brush = if (gold) Brush.verticalGradient(listOf(Pal.GoldLight, Pal.Gold, Color(0xFFC08A1C))) else Brush.verticalGradient(listOf(Color(0xFF2E4A3D), Color(0xFF1E332A)))
    Column(
        modifier
            .graphicsLayer { translationY = if (pressed) drop.toPx() * .7f else 0f }
            .drawBehind { if (!pressed) drawRoundRect(if (gold) Pal.Brown else Pal.Ink, Offset(0f, drop.toPx()), size, CornerRadius(8.dp.toPx())) }
            .alpha(if (enabled) 1f else .45f)
            .background(brush, shape)
            .border(2.dp, if (gold) Color(0xFF3A2A00) else Pal.Ink, shape)
            .clickable(src, null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = if (small) 10.dp else 18.dp, vertical = if (small) 6.dp else 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, style = if (small) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge,
            color = if (gold) Color(0xFF2A1B00) else Pal.Text, textAlign = TextAlign.Center)
        if (sub != null) Text(sub, style = MaterialTheme.typography.labelSmall, color = if (gold) Color(0xCC2A1B00) else Pal.Mute)
    }
}

/** Panel con marco dorado. */
@Composable
fun GamePanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .widthIn(max = 480.dp)
            .background(Brush.verticalGradient(listOf(Pal.Panel2, Pal.Panel)), shape)
            .border(2.dp, Pal.GoldDark, shape)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) { content() }
}

@Composable fun CoinIcon(size: Dp = 14.dp) = Canvas(Modifier.size(size)) {
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE58A), Pal.Gold, Pal.GoldDark), Offset(this.size.width * .35f, this.size.height * .3f), this.size.width * .7f))
    drawCircle(Pal.Brown, this.size.width / 2, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
}

@Composable fun GemIcon(size: Dp = 13.dp) = Canvas(Modifier.size(size)) {
    val w = this.size.width
    shape(Path().apply { moveTo(w / 2, 0f); lineTo(w, w / 2); lineTo(w / 2, w); lineTo(0f, w / 2); close() },
        Brush.linearGradient(listOf(Color(0xFFB9F3FF), Pal.Gem, Color(0xFF1A7FB0))), 1.2.dp.toPx(), Color(0xFF0C3A52))
}

@Composable
fun GemPill(gems: Int, modifier: Modifier = Modifier) = Row(
    modifier.background(Color(0xE00B1410), RoundedCornerShape(8.dp)).border(1.5.dp, Pal.Gem, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 5.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
) { GemIcon(); Text("$gems", style = MaterialTheme.typography.titleMedium, color = Pal.Text) }

/** Retrato de una tropa o enemigo dibujado con el mismo esqueleto del juego. */
@Composable
fun Portrait(type: String, modifier: Modifier) = Canvas(modifier) { portrait(type, defOf(type)) }

@Composable
fun Speech(text: String, modifier: Modifier = Modifier) = Text(
    text, modifier.background(Color(0xE00B1410), RoundedCornerShape(10.dp, 10.dp, 10.dp, 2.dp)).border(1.5.dp, Pal.Line, RoundedCornerShape(10.dp, 10.dp, 10.dp, 2.dp))
        .padding(horizontal = 12.dp, vertical = 8.dp),
    style = MaterialTheme.typography.bodyMedium, color = Pal.Text,
)

// ---------- Michi, el hermanito de Dinex ----------
private val MICHI = listOf(R.drawable.michi_1, R.drawable.michi_2, R.drawable.michi_3, R.drawable.michi_4, R.drawable.michi_5, R.drawable.michi_6)

/** Michi. pose: 1 saluda, 2 feliz, 3 señala, 4 sorprendido, 5 celebra con moneda, 6 triste. */
@Composable
fun Michi(modifier: Modifier, pose: Int = 1, waving: Boolean = true) {
    val rot = if (waving) rememberInfiniteTransition(label = "michi").animateFloat(-4f, 4f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "vaivén").value else 0f
    Image(painterResource(MICHI[(pose - 1).coerceIn(0, 5)]), "Michi", modifier.graphicsLayer { rotationZ = rot; transformOrigin = TransformOrigin(.5f, 1f) }, contentScale = ContentScale.Fit)
}

@Composable
fun GameLogo(modifier: Modifier) = Image(painterResource(R.drawable.logo), "Batalla de la Quincena", modifier, contentScale = ContentScale.Fit)

@Composable fun Dot(color: Color, size: Dp = 13.dp) = Box(Modifier.size(size).background(color, CircleShape))
@Composable fun HSpace(w: Dp) = Spacer(Modifier.width(w))
