package com.dinex.batalla.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
private val MICHI_INK = Color(0xFF2A1A10)
private fun svg(d: String): Path = PathParser().parsePathString(d).toPath()
private val TAIL = svg("M140 196C186 192 192 146 168 132")
private val SCARF = svg("M56 130Q100 150 144 130L146 146Q100 166 54 146Z")
private val SCARF_END = svg("M118 148L132 182L112 178Z")
private val EAR_L = svg("M52 66L44 18L86 44Z"); private val EAR_R = svg("M148 66L156 18L114 44Z")
private val EAR_IN_L = svg("M56 56L52 30L74 46Z"); private val EAR_IN_R = svg("M144 56L148 30L126 46Z")
private val HAT = svg("M64 64Q66 20 100 18Q134 20 136 64Z")
private val FLAP_L = svg("M52 62L66 64L56 100Z"); private val FLAP_R = svg("M148 62L134 64L144 100Z")
private val STRIPES = svg("M92 72L95 80M100 70L100 80M108 72L105 80")
private val NOSE = svg("M95 113L105 113L100 119Z")
private val MOUTH = svg("M100 119Q94 127 88 122M100 119Q106 127 112 122")
private val WHISKERS = svg("M70 118L40 112M70 123L42 126M130 118L160 112M130 123L158 126")
private val ARM = svg("M134 160Q158 148 160 122")

private fun DrawScope.michiBody(wave: Float) {
    val fur = vgrad(40f, 210f, Color(0xFFFFB766), Color(0xFFE8802C))
    val hat = vgrad(18f, 104f, Color(0xFFEA4752), Color(0xFFB02532))
    line(TAIL, MICHI_INK, 20f); line(TAIL, Color(0xFFF0923A), 12f)
    shape(oval(100f, 172f, 48f, 42f), fur, 4f, MICHI_INK)
    drawPath(oval(100f, 182f, 26f, 24f), Color(0xFFFFE8CC))
    for (x in floatArrayOf(78f, 122f)) shape(oval(x, 210f, 17f, 9f), Color(0xFFFFE8CC), 4f, MICHI_INK)
    shape(SCARF, Color(0xFF17A79B), 4f, MICHI_INK); shape(SCARF_END, Color(0xFF17A79B), 4f, MICHI_INK)
    shape(EAR_L, fur, 4f, MICHI_INK); shape(EAR_R, fur, 4f, MICHI_INK)
    drawPath(EAR_IN_L, Color(0xFFFF9FB0)); drawPath(EAR_IN_R, Color(0xFFFF9FB0))
    shape(oval(100f, 94f, 60f, 50f), fur, 4f, MICHI_INK)
    shape(HAT, hat, 4f, MICHI_INK)
    shape(com.dinex.batalla.render.rrect(62f, 52f, 76f, 14f, 3f), Color(0xFFF4EFE6), 4f, MICHI_INK)
    for (x in intArrayOf(68, 82, 96, 110, 124)) drawRect(Color(0xFF1F7A4F), Offset(x.toFloat(), 56f), androidx.compose.ui.geometry.Size(6f, 6f))
    shape(FLAP_L, hat, 4f, MICHI_INK); shape(FLAP_R, hat, 4f, MICHI_INK)
    for (x in floatArrayOf(56f, 144f)) shape(circle(x, 106f, 6f), Color(0xFFF4EFE6), 4f, MICHI_INK)
    shape(circle(100f, 16f, 12f), Color(0xFFF4EFE6), 4f, MICHI_INK)
    line(STRIPES, Color(0xFFC8641E), 3f)
    for (x in floatArrayOf(80f, 120f)) {
        shape(oval(x, 98f, 13f, 15f), Color.White, 4f, MICHI_INK)
        drawCircle(MICHI_INK, 8f, Offset(x + 3, 101f)); drawCircle(Color.White, 3f, Offset(x + 6, 96f))
    }
    for (x in floatArrayOf(66f, 134f)) drawPath(oval(x, 116f, 8f, 5f), Color(0x99FF8FA0))
    shape(NOSE, Color(0xFFFF7A8A), 4f, MICHI_INK)
    line(MOUTH, MICHI_INK, 3f); line(WHISKERS, MICHI_INK, 2.5f)
    at(138f, 156f, rotRad = wave) {
        at(-138f, -156f) {
            line(ARM, MICHI_INK, 22f); line(ARM, Color(0xFFF0923A), 14f)
            shape(circle(160f, 118f, 13f), Color(0xFFFFE8CC), 4f, MICHI_INK)
        }
    }
}

/** Michi saludando con la pata. */
@Composable
fun Michi(modifier: Modifier, waving: Boolean = true) {
    val wave = if (waving) {
        val t = rememberInfiniteTransition(label = "michi")
        t.animateFloat(0f, -.28f, infiniteRepeatable(tween(650, easing = LinearEasing), RepeatMode.Reverse), label = "pata").value
    } else 0f
    Canvas(modifier) {
        val k = minOf(size.width / 200f, size.height / 220f)
        at((size.width - 200 * k) / 2, (size.height - 220 * k) / 2, k) { michiBody(wave) }
    }
}

@Composable fun Dot(color: Color, size: Dp = 13.dp) = Box(Modifier.size(size).background(color, CircleShape))
@Composable fun HSpace(w: Dp) = Spacer(Modifier.width(w))
