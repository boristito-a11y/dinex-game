package com.dinex.batalla.render

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import kotlin.math.PI

/* Utilidades de dibujo vectorial: todo el arte del juego se dibuja con código. */

const val PI_F = PI.toFloat()
val INK = Color(0xFF161A18)
val GOLD = Color(0xFFE2B23A)
val GOLD_D = Color(0xFF9A6C10)
val STEEL = Color(0xFFAEB9C6)
val STEEL_D = Color(0xFF6E7C8C)
val SKIN = Color(0xFFD8A476)
val BONE = Color(0xFFE8DFCB)

fun hex(v: Long) = Color(v)
fun shade(c: Color) = Color(c.red * .7f, c.green * .7f, c.blue * .7f, c.alpha)
fun vgrad(y0: Float, y1: Float, a: Color, b: Color) = Brush.verticalGradient(listOf(a, b), y0, y1)

fun circle(x: Float, y: Float, r: Float) = Path().apply { addOval(Rect(x - r, y - r, x + r, y + r)) }
fun oval(x: Float, y: Float, rx: Float, ry: Float, rot: Float = 0f) = Path().apply {
    addOval(Rect(x - rx, y - ry, x + rx, y + ry))
    if (rot != 0f) transform(Matrix().apply { translate(x, y); rotateZ(rot * 180 / PI_F); translate(-x, -y) })
}
fun poly(vararg p: Float) = Path().apply { moveTo(p[0], p[1]); for (i in 2 until p.size step 2) lineTo(p[i], p[i + 1]); close() }
fun rrect(x: Float, y: Float, w: Float, h: Float, r: Float) = Path().apply { addRoundRect(RoundRect(x, y, x + w, y + h, CornerRadius(r))) }
fun rrect4(x: Float, y: Float, w: Float, h: Float, tl: Float, tr: Float, br: Float, bl: Float) =
    Path().apply { addRoundRect(RoundRect(x, y, x + w, y + h, CornerRadius(tl), CornerRadius(tr), CornerRadius(br), CornerRadius(bl))) }

/** Arco como en el canvas de la web: ángulos en radianes, siempre en sentido horario. */
fun Path.arc(cx: Float, cy: Float, r: Float, a0: Float, a1: Float, move: Boolean = true) {
    var sweep = a1 - a0
    while (sweep < 0) sweep += 2 * PI_F
    arcTo(Rect(cx - r, cy - r, cx + r, cy + r), a0 * 180 / PI_F, sweep * 180 / PI_F, move)
}

fun DrawScope.shape(p: Path, fill: Brush, lw: Float = 1.6f, stroke: Color = INK) {
    drawPath(p, fill)
    if (lw > 0) drawPath(p, stroke, style = Stroke(lw, cap = StrokeCap.Round, join = StrokeJoin.Round))
}
fun DrawScope.shape(p: Path, fill: Color, lw: Float = 1.6f, stroke: Color = INK) {
    drawPath(p, fill)
    if (lw > 0) drawPath(p, stroke, style = Stroke(lw, cap = StrokeCap.Round, join = StrokeJoin.Round))
}
fun DrawScope.line(p: Path, color: Color, w: Float, cap: StrokeCap = StrokeCap.Round) =
    drawPath(p, color, style = Stroke(w, cap = cap, join = StrokeJoin.Round))

/** Segmento con contorno oscuro (brazos, piernas, mangos). */
fun DrawScope.seg(x1: Float, y1: Float, x2: Float, y2: Float, w: Float, col: Color) {
    drawLine(INK, Offset(x1, y1), Offset(x2, y2), w + 2, StrokeCap.Round)
    drawLine(col, Offset(x1, y1), Offset(x2, y2), w, StrokeCap.Round)
}

inline fun DrawScope.at(x: Float, y: Float, sx: Float = 1f, sy: Float = sx, rotRad: Float = 0f, block: DrawScope.() -> Unit) =
    withTransform({
        translate(x, y)
        if (sx != 1f || sy != 1f) scale(sx, sy, Offset.Zero)
        if (rotRad != 0f) rotate(rotRad * 180 / PI_F, Offset.Zero)
    }, block)

/** Dibuja con transparencia todo lo que haga block. */
inline fun DrawScope.alpha(a: Float, block: DrawScope.() -> Unit) {
    if (a >= .999f) { block(); return }
    drawIntoCanvas { c ->
        c.saveLayer(Rect(-4000f, -4000f, 8000f, 8000f), androidx.compose.ui.graphics.Paint().apply { alpha = a })
        block()
        c.restore()
    }
}

object Text {
    var typeface: Typeface? = null
    /** true mientras se dibuja un personaje volteado: el texto se vuelve a voltear para leerse bien. */
    var mirror = false
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND }

    fun DrawScope.label(text: String, x: Float, y: Float, size: Float, color: Color, outline: Color? = null) = drawIntoCanvas { c ->
        val n = c.nativeCanvas
        n.save(); n.translate(x, y); if (mirror) n.scale(-1f, 1f)
        val base = size * .36f
        fill.typeface = typeface; fill.textSize = size; fill.isFakeBoldText = typeface == null; fill.color = color.toArgb()
        if (outline != null) {
            stroke.typeface = typeface; stroke.textSize = size; stroke.strokeWidth = maxOf(2f, size * .28f); stroke.color = outline.toArgb()
            n.drawText(text, 0f, base, stroke)
        }
        n.drawText(text, 0f, base, fill)
        n.restore()
    }
}

fun DrawScope.coin(x: Float, y: Float, r: Float) {
    shape(circle(x, y, r), GOLD, maxOf(1f, r * .22f), hex(0xFF5E4023))
    line(circle(x, y, r * .6f), GOLD_D, maxOf(.8f, r * .16f))
    drawCircle(Color.White.copy(alpha = .55f), r * .2f, Offset(x - r * .3f, y - r * .3f))
}
