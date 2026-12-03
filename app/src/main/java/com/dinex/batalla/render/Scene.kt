package com.dinex.batalla.render

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.dinex.batalla.game.Engine
import com.dinex.batalla.game.FxKind
import com.dinex.batalla.game.Fx
import com.dinex.batalla.game.MINERO
import com.dinex.batalla.game.Mode
import com.dinex.batalla.game.Order
import com.dinex.batalla.game.Phase
import com.dinex.batalla.game.Run
import com.dinex.batalla.game.World
import com.dinex.batalla.game.World.BASE_X
import com.dinex.batalla.game.World.GROUND
import com.dinex.batalla.game.World.GY0
import com.dinex.batalla.game.World.GY1
import com.dinex.batalla.game.World.H
import com.dinex.batalla.game.World.HORIZON
import com.dinex.batalla.game.World.TOWER_X
import com.dinex.batalla.game.World.W
import com.dinex.batalla.render.Text.label
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Paleta de cada era de la campaña: cielo, montañas, suelo y camino. */
class Theme(val sky: List<Color>, val sun: Color, val r1: Color, val snow: Color, val r2: Color, val haze: Color,
            val r3: Color, val pf: Color, val g: List<Color>, val pine: Color, val road: List<Color>)

val THEMES = listOf(
    Theme(listOf(hex(0xFF2F5F8F), hex(0xFF6FA3C4), hex(0xFFC9DCD6), hex(0xFFF1DDB0)), hex(0xF2FFF4CE), hex(0xFF7E9DB8), hex(0xFFE8F1F4), hex(0xFF5F8296),
        hex(0x47F1DDB0), hex(0xFF3F6B55), hex(0xFF2C5544), listOf(hex(0xFF7FA25A), hex(0xFF5F8A49), hex(0xFF42703C)), hex(0xFF2F6048),
        listOf(hex(0xFFB49A68), hex(0xFF9C8254), hex(0xFF7C6440))),
    Theme(listOf(hex(0xFF3A2E5C), hex(0xFFB0607A), hex(0xFFF0A65A), hex(0xFFFCD9A0)), hex(0xF2FFC882), hex(0xFF9A6A60), hex(0xFFE8C9B0), hex(0xFF7A4E4A),
        hex(0x4DFCD9A0), hex(0xFF6B5A3A), hex(0xFF4E5A30), listOf(hex(0xFFB5A060), hex(0xFF9A8448), hex(0xFF7A6A38)), hex(0xFF5A6A30),
        listOf(hex(0xFFD2B47E), hex(0xFFB89A64), hex(0xFF8E7448))),
    Theme(listOf(hex(0xFF1E3A40), hex(0xFF3E6E6A), hex(0xFF8FB3A0), hex(0xFFC8D8B8)), hex(0xCCDCF0D2), hex(0xFF4E6E6A), hex(0xFFA8C8C0), hex(0xFF3A5A56),
        hex(0x59C8D8B8), hex(0xFF2E4A3E), hex(0xFF1E3A30), listOf(hex(0xFF5E7A4A), hex(0xFF4A6A40), hex(0xFF344E30)), hex(0xFF24442E),
        listOf(hex(0xFF8A8060), hex(0xFF76704E), hex(0xFF5A5440))),
    Theme(listOf(hex(0xFF1A1426), hex(0xFF5E2A3A), hex(0xFFC2603F), hex(0xFFF0A65A)), hex(0xF2FFBE78), hex(0xFF3A2A44), hex(0xFF8E6F86), hex(0xFF2E2238),
        hex(0x2EF0A65A), hex(0xFF22302A), hex(0xFF1A2A22), listOf(hex(0xFF4E6A46), hex(0xFF3E5A3C), hex(0xFF2C4430)), hex(0xFF1E3328),
        listOf(hex(0xFFB49A68), hex(0xFF9C8254), hex(0xFF7C6440))),
)

fun themeOf(r: Run?): Int = when {
    r == null || r.demo || r.phase != Phase.BATTLE -> 0
    r.mode == Mode.CAMPAIGN -> (r.level - 1) / 3
    else -> listOf(0, 0, 0, 1, 1, 2, 2, 2, 3, 3)[(r.round.toInt() - 1).coerceIn(0, 9)]
}

/** Cámara: cuánto se ve del mapa y desde dónde. Todo en unidades del mundo salvo sc (píxeles por unidad). */
class Camera {
    var x = 0f
    var sc = 1f
    var oy = 0f
    var viewW = W
    var wPx = 0f
    fun fit(w: Float, h: Float) {
        wPx = w; sc = max(h / World.VIEW_H, w / W); viewW = w / sc; oy = h - H * sc; clamp()
    }
    fun clamp() { x = if (viewW >= W) (W - viewW) / 2 else x.coerceIn(0f, W - viewW) }
    fun toWorldX(px: Float) = x + px / sc
    fun toWorldY(py: Float) = (py - oy) / sc
}

// ---------- capas de fondo (se dibujan una vez y se guardan como imagen) ----------
private fun DrawScope.ridge(x0: Float, x1: Float, base: Float, step: Float, hmin: Float, hvar: Float, seed: Int, fill: Color, snow: Color? = null) {
    val p = Path(); p.moveTo(x0, base + 40); p.lineTo(x0, base)
    val peaks = mutableListOf<Triple<Float, Float, Float>>()
    var i = 0; var x = x0
    while (x <= x1 + step) {
        val h = hmin + ((i * seed) % 9) / 8f * hvar; val px = x + step * (.35f + ((i * 5) % 4) * .08f)
        peaks += Triple(px, base - h, h)
        p.lineTo(px - step * .2f, base - h * .55f); p.lineTo(px, base - h); p.lineTo(px + step * .3f, base - h * .4f)
        x += step; i++
    }
    p.lineTo(x1 + step, base + 40); p.close(); drawPath(p, fill)
    if (snow != null) for ((px, py, h) in peaks) drawPath(poly(px, py, px - step * .09f, py + h * .22f, px - step * .03f, py + h * .16f, px + step * .03f, py + h * .25f, px + step * .11f, py + h * .17f), snow)
}

private fun DrawScope.pine(x: Float, y: Float, s: Float, col: Color) {
    drawRect(hex(0xFF3B2A20), Offset(x - 1.5f * s, y - 8 * s), Size(3 * s, 8 * s))
    for (i in 0 until 3) drawPath(poly(x, y - 38 * s + i * 9 * s, x + (7 + i * 3) * s, y - 16 * s + i * 6 * s, x - (7 + i * 3) * s, y - 16 * s + i * 6 * s), col)
}

private fun DrawScope.deadTree(x: Float, y: Float, s: Float) = line(Path().apply {
    moveTo(x, y); lineTo(x + s, y - 28 * s); moveTo(x, y - 14 * s); lineTo(x - 11 * s, y - 25 * s)
    moveTo(x + s, y - 20 * s); lineTo(x + 10 * s, y - 33 * s); moveTo(x - 11 * s, y - 25 * s); lineTo(x - 10 * s, y - 34 * s)
}, hex(0xFF241512), 3 * s)

private fun DrawScope.mineRock(x: Float, y: Float) {
    drawPath(oval(x, y + 2, 30f, 6f), hex(0x47080E0B))
    shape(poly(x - 28, y + 2, x - 22, y - 14, x - 8, y - 22, x + 6, y - 17, x + 20, y - 20, x + 29, y - 6, x + 30, y + 2), vgrad(y - 22, y + 2, hex(0xFF8E978F), hex(0xFF565E58)), 1.6f)
    line(Path().apply { moveTo(x - 8, y - 22); lineTo(x - 4, y - 6); moveTo(x + 6, y - 17); lineTo(x + 12, y - 2) }, hex(0x40000000), 1.2f)
    for ((dx, dy, r) in listOf(Triple(-15f, -8f, 3f), Triple(-2f, -12f, 3.6f), Triple(11f, -10f, 3f), Triple(19f, -4f, 2.4f), Triple(-8f, -2f, 2.2f), Triple(4f, -3f, 2.6f)))
        shape(poly(x + dx - r, y + dy, x + dx, y + dy - r, x + dx + r, y + dy, x + dx, y + dy + r * .8f), hex(0xFFF2C84B), 1f, GOLD_D)
}

private fun DrawScope.farLayer(t: Theme, fw: Float) {
    val x0 = -40f; val x1 = fw + 40
    drawRect(Brush.verticalGradient(0f to t.sky[0], .5f to t.sky[1], .85f to t.sky[2], 1f to t.sky[3], startY = -140f, endY = HORIZON + 4), Offset(x0, -300f), Size(x1 - x0, HORIZON + 500))
    val sx = fw * .62f; val sy = HORIZON - 34
    drawCircle(Brush.radialGradient(0f to t.sun, .25f to t.sun.copy(alpha = .45f), 1f to Color.Transparent, center = Offset(sx, sy), radius = 90f), 90f, Offset(sx, sy))
    ridge(x0, x1, HORIZON + 2, 170f, 58f, 44f, 4, t.r1, t.snow)
    ridge(x0 + 70, x1, HORIZON + 2, 120f, 34f, 26f, 7, t.r2)
    drawRect(t.haze, Offset(x0, HORIZON - 26), Size(x1 - x0, 30f))
}

private fun DrawScope.nearLayer(t: Theme) {
    val x0 = -40f; val x1 = W + 40
    ridge(x0 + 30, x1, HORIZON + 4, 90f, 12f, 12f, 5, t.r3)
    for (i in 0 until 60) pine(x0 + ((i * 197) % (W * .62f).toInt()), HORIZON + 7 + ((i * 7) % 6), .42f + ((i * 3) % 4) * .08f, t.pf)
    drawRect(Brush.verticalGradient(0f to t.g[0], .35f to t.g[1], 1f to t.g[2], startY = HORIZON, endY = H), Offset(x0, HORIZON + 2), Size(x1 - x0, H - HORIZON + 60))
    drawRect(Brush.horizontalGradient(listOf(Color(0x00462C24), Color(0xE0462C24)), TOWER_X - 620, TOWER_X - 60), Offset(TOWER_X - 620, HORIZON + 2), Size(x1 - TOWER_X + 620, H - HORIZON + 60))
    val ry = GY0 - 12; val rh = GY1 - GY0 + 22
    drawRect(t.road[2], Offset(x0, ry - 3), Size(x1 - x0, rh + 7))
    drawRect(Brush.verticalGradient(listOf(t.road[0], t.road[1]), ry, ry + rh), Offset(x0, ry), Size(x1 - x0, rh))
    drawRect(Brush.horizontalGradient(listOf(Color(0x003C2822), Color(0x8C3C2822)), TOWER_X - 560, TOWER_X - 40), Offset(TOWER_X - 560, ry), Size(x1 - TOWER_X + 560, rh))
    for (i in 0 until World.LANES - 1) {
        val y = (World.laneY(i) + World.laneY(i + 1)) / 2 + 1
        drawLine(hex(0x38463420), Offset(BASE_X + 60, y), Offset(TOWER_X - 50, y), 1f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 14f)))
    }
    for (i in 0 until 120) drawPath(oval(x0 + ((i * 173) % (x1 - x0).toInt()), ry + 4 + ((i * 61) % (rh - 8).toInt()), 2f + (i % 3), 1.1f), hex(0x59463420))
    for (i in 0 until 80) {
        val x = x0 + ((i * 211) % (W * .62f).toInt()); val y = if (i % 2 == 1) HORIZON + 8 + ((i * 13) % 10) else GY1 + 18 + ((i * 7) % (H - GY1 - 18).toInt())
        line(Path().apply { moveTo(x - 3, y); lineTo(x - 4, y - 5); moveTo(x, y); lineTo(x, y - 7); moveTo(x + 3, y); lineTo(x + 4, y - 5) }, if (i % 3 == 0) hex(0xFF4E7C3E) else hex(0xFF2F5A34), 1.4f)
    }
    for ((x, s) in listOf(BASE_X - 58 to 1.05f, BASE_X + 190 to .8f, BASE_X + 330 to .62f, BASE_X + 520 to .75f, BASE_X + 700 to .6f)) pine(x, HORIZON + 14 + s * 6, s, t.pine)
    for ((x, s) in listOf(TOWER_X - 160 to .8f, TOWER_X - 262 to .6f, TOWER_X - 420 to .7f, TOWER_X + 40 to 1f)) deadTree(x, HORIZON + 16, s)
    for (i in 0 until 14) {
        val x = TOWER_X - 260 + i * 24 + ((i * 13) % 9); val y = if (i % 2 == 1) HORIZON + 12 + (i % 3) * 3 else GY1 + 22 + (i % 3) * 5
        shape(poly(x - 3, y, x, y - 11 - (i % 3) * 3, x + 3, y), hex(0xFF3A2A26), 1.1f)
    }
    for (i in 0 until 5) { val x = BASE_X + 60 + i * 7; val y = HORIZON + 20 + (i % 2); shape(poly(x - 3, y, x - 3, y - 13, x, y - 18, x + 3, y - 13, x + 3, y), hex(0xFF7A5A36), 1.1f) }
    at(World.MINE_X, World.MINE_Y + 8, 1.4f) { mineRock(0f, 0f) }
}

/** Fondo guardado como imagen para no redibujarlo en cada cuadro. */
class Backdrop {
    private var key = ""
    var far: ImageBitmap? = null; var near: ImageBitmap? = null
    var bs = 1f; var fw = 0f
    fun ensure(cam: Camera, hPx: Float, theme: Int) {
        val k = "${cam.wPx}x$hPx|$theme"
        if (k == key && far != null) return
        key = k
        bs = min(cam.sc, 4000f / (W + 80))
        fw = cam.viewW + (W - cam.viewW) * World.PAR
        val h = (hPx * bs / cam.sc).toInt().coerceAtLeast(1)
        val oy = cam.oy * bs / cam.sc
        far = layer(((fw + 80) * bs).toInt(), h) { at(40 * bs, oy, bs) { farLayer(THEMES[theme], fw) } }
        near = layer(((W + 80) * bs).toInt(), h) { at(40 * bs, oy, bs) { nearLayer(THEMES[theme]) } }
    }
    private fun layer(w: Int, h: Int, block: DrawScope.() -> Unit): ImageBitmap {
        val img = ImageBitmap(w, h)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(img), Size(w.toFloat(), h.toFloat()), block)
        return img
    }
}

// ---------- edificios ----------
private fun DrawScope.flame(x: Float, y: Float, t: Float) {
    val f = sin(t * .02f + x) * 1.2f
    drawCircle(hex(0x59FFAA46), 7f, Offset(x, y - 4))
    drawPath(Path().apply { moveTo(x - 3, y); quadraticTo(x - 4, y - 6, x + f, y - 11); quadraticTo(x + 4, y - 6, x + 3, y); close() }, hex(0xFFFF9A3A))
    drawCircle(hex(0xFFFFE58A), 1.8f, Offset(x, y - 2))
}

private fun DrawScope.castle(t: Float, flash: Boolean, shake: Float) = at(BASE_X - 6 + shake, GROUND) {
    drawPath(oval(4f, 2f, 74f, 12f), hex(0x52080E0B))
    for (x in floatArrayOf(-58f, 52f)) {
        shape(rrect(x, -96f, 22f, 98f, 2f), vgrad(-96f, 2f, hex(0xFFD3D9D2), hex(0xFF858F87)), 2f)
        for (i in 0 until 3) shape(rrect(x - 2 + i * 9, -104f, 7f, 9f, 1f), hex(0xFFC6CDC6), 1.6f)
        shape(poly(x - 3, -104f, x + 11, -128f, x + 25, -104f), vgrad(-128f, -104f, hex(0xFF2F8A5C), hex(0xFF14523A)), 1.8f)
    }
    drawRect(hex(0xFF5E4023), Offset(-49f, -152f), Size(3f, 26f))
    val wv = sin(t * .004f) * 2
    shape(poly(-46f, -150f, -20f, -148 + wv, -20f, -128 + wv, -46f, -132f), GOLD, 1.5f); coin(-33f, -140 + wv * .5f, 4.5f)
    shape(poly(-40f, 2f, -38f, -82f, 52f, -82f, 54f, 2f), vgrad(-82f, 2f, hex(0xFFC6CDC6), hex(0xFF7E8880)), 2.2f)
    val bricks = Path()
    for (r in 0 until 5) { val y = -70f + r * 14; bricks.moveTo(-39f, y); bricks.lineTo(53f, y); for (k in 0 until 6) { val x = -32f + k * 16 + (r % 2) * 8; bricks.moveTo(x, y); bricks.lineTo(x, y + 14) } }
    line(bricks, hex(0x2E000000), 1.1f)
    for (i in 0 until 5) shape(rrect(-40f + i * 19, -92f, 12f, 11f, 1f), hex(0xFFC6CDC6), 1.8f)
    shape(rrect(-42f, -84f, 98f, 6f, 2f), GOLD, 1.5f, hex(0xFF5E4023))
    shape(rrect4(-8f, -48f, 32f, 50f, 16f, 16f, 0f, 0f), vgrad(-48f, 2f, hex(0xFFFFE27A), hex(0xFFB8861F)), 2.2f)
    line(Path().apply { for (x in floatArrayOf(0f, 8f, 16f)) { moveTo(x, -40 + abs(x - 8) * .4f); lineTo(x, 2f) } }, hex(0xFF8A5A00), 1.4f)
    coin(8f, -28f, 6f)
    flame(-24f, -56f, t); flame(38f, -56f, t + 40)
    if (flash) drawRect(hex(0x66FF5A64), Offset(-60f, -128f), Size(136f, 130f))
}

private fun DrawScope.tower(t: Float, flash: Boolean, shielded: Boolean) = at(TOWER_X + 6, GROUND) {
    drawPath(oval(-2f, 2f, 62f, 12f), hex(0x5C080E0B))
    for ((x, h) in listOf(-50f to 14f, -41f to 20f, 40f to 18f, 49f to 12f)) shape(poly(x - 5, 2f, x, -h, x + 5, 2f), hex(0xFF2A1A1C), 1.3f)
    shape(poly(-38f, 2f, -28f, -116f, 28f, -116f, 38f, 2f), vgrad(-116f, 2f, if (flash) hex(0xFFA8707A) else hex(0xFF5E3640), if (flash) hex(0xFF70404A) else hex(0xFF23121A)), 2.4f)
    val bricks = Path()
    for (r in 0 until 8) { val y = -104f + r * 14; bricks.moveTo(-29 - r * 1.1f, y); bricks.lineTo(29 + r * 1.1f, y); for (k in 0 until 4) { val x = -22f + k * 15 + (r % 2) * 7; bricks.moveTo(x, y); bricks.lineTo(x, y + 14) } }
    line(bricks, hex(0x47000000), 1.1f)
    shape(poly(-38f, -116f, -42f, -132f, 42f, -132f, 38f, -116f), if (flash) hex(0xFFA8707A) else hex(0xFF4A2832), 2.2f)
    for (i in 0 until 5) { val x = -42f + i * 19; shape(poly(x, -132f, x + 4, -146f, x + 8, -132f), hex(0xFF2A161C), 1.6f) }
    seg(-10f, -138f, -46f, -134f, 2f, hex(0xFF6B4A2E))
    line(Path().apply { arc(-30f, -136f, 11f, PI.toFloat() * .55f, PI.toFloat() * 1.45f) }, hex(0xFF8E978F), 1.6f)
    val gl = .75f + .25f * sin(t * .006f)
    drawCircle(Color(1f, .43f, .24f, .28f * gl), 22f, Offset(0f, -84f))
    shape(circle(0f, -84f, 10f), Color(1f, (120 + 60 * gl) / 255f, .27f), 2f)
    drawPath(oval(0f, -84f, 3f, 9f), hex(0xFF23121A))
    for (x in floatArrayOf(-17f, 17f)) shape(rrect4(x - 3, -58f, 6f, 13f, 3f, 3f, 0f, 0f), hex(0xFFFF8A4A), 1.4f)
    shape(rrect4(-15f, -36f, 30f, 38f, 15f, 15f, 0f, 0f), hex(0xFF0F0709), 2f)
    line(Path().apply { for (i in -1..1) { moveTo(i * 8f, -32f); lineTo(i * 8f, 2f) }; moveTo(-14f, -18f); lineTo(14f, -18f) }, hex(0xFF4A3A3A), 1.6f)
    shape(poly(-60f, -100f, -38f, -100f, -38f, -58f, -49f, -66f, -60f, -58f), hex(0xFFA82835), 1.8f); label("%", -49f, -83f, 15f, hex(0xFFFFE4E6))
    if (shielded) {
        drawPath(oval(0f, -70f, 64f, 86f), hex(0x229684DC))
        drawPath(oval(0f, -70f, 64f, 86f), hex(0xE6AA96F0), style = Stroke(3f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 7f), t * .03f)))
    }
}

// ---------- efectos ----------
private fun DrawScope.fx(f: Fx, frozen: Boolean) {
    val k = f.life / f.max; val q = 1 - k
    when (f.kind) {
        FxKind.TEXT -> alpha(min(1f, k * 2.2f)) { label(f.text, f.x, f.y - q * 20, 13f, Color(f.color), INK) }
        FxKind.RAIN -> if (q < .4f) { val p = q / .4f; for (i in 0 until 7) coin(f.x + (i - 3) * 13 + (i % 2) * 4, f.y - 170 * (1 - p) - (i % 3) * 20 * (1 - p), 5.5f) }
            else {
                val p = (q - .4f) / .6f
                val o = oval(f.x, f.y, 52 * (.4f + p * .6f), 30 * (.4f + p * .6f))
                drawPath(o, Color(1f, .9f, .54f, .4f * (1 - p))); line(o, Color(.89f, .7f, .23f, 1 - p), 3.5f)
                for (i in 0 until 7) { val a = i * .9f; coin(f.x + cos(a) * p * 46, f.y - abs(sin(a)) * p * 30 - 8 * (1 - p), 3.6f) }
            }
        FxKind.ARROW -> {
            val dx = f.x2 - f.x; val h = 10 + abs(dx) * .1f
            val x = f.x + dx * q; val y = f.y + (f.y2 - f.y) * q - sin(q * PI.toFloat()) * h
            val dy = (f.y2 - f.y) - cos(q * PI.toFloat()) * PI.toFloat() * h
            at(x, y, rotRad = atan2(dy, dx)) {
                seg(-7f, 0f, 4f, 0f, .9f, hex(0xFFC9A36B)); shape(poly(4f, -2f, 8f, 0f, 4f, 2f), STEEL, .8f)
                drawRect(hex(0xFFE8DFCB), Offset(-8f, -1.8f), Size(3f, 3.6f))
            }
        }
        FxKind.BOLT -> {
            val x = f.x + (f.x2 - f.x) * q; val y = f.y + (f.y2 - f.y) * q
            at(x, y, rotRad = atan2(f.y2 - f.y, f.x2 - f.x)) {
                drawPath(oval(-6f, 0f, 12f, 4f), hex(0x73FF8C3C)); seg(-12f, 0f, 2f, 0f, 1.6f, hex(0xFF3B2A20)); shape(poly(2f, -3f, 8f, 0f, 2f, 3f), hex(0xFFFF8A4A), 1f)
            }
        }
        FxKind.CORPSE -> f.unit?.let { u ->
            val s = scaleOf(u)
            alpha(min(1f, k * 1.6f)) {
                at(u.x, u.y, u.face * s, s, -min(1f, q * 2.4f) * 1.45f) {
                    Text.mirror = u.face < 0
                    if (u.type == "hormiga") ant(u.d.r, u.age, false) else SPECS[u.type]?.let { rig(it, Pose(walk = 0f, hurt = 1f)) }
                    Text.mirror = false
                }
            }
        }
        FxKind.LOOT -> for (i in 0 until f.n) { val a = -1.57f + (i - (f.n - 1) / 2f) * .5f; coin(f.x + cos(a) * q * 24, f.y + sin(a) * q * 30 + q * q * 28, 3.6f) }
        FxKind.SPARK -> line(Path().apply { for (i in 0 until 5) { val a = i * 1.26f + .6f; val r0 = 2 + q * 5; val r1 = r0 + 5 * k; moveTo(f.x + cos(a) * r0, f.y + sin(a) * r0); lineTo(f.x + cos(a) * r1, f.y + sin(a) * r1) } }, Color(f.color), 1.8f)
        FxKind.CHIP -> for (i in 0 until 4) { val a = -2.4f + i * .5f; drawRect(if (i % 2 == 1) hex(0xFFF2C84B) else hex(0xFFC9D3CC), Offset(f.x + cos(a) * q * 16 - 1, f.y + sin(a) * q * 16 + q * q * 14 - 1), Size(2.4f, 2.4f)) }
        FxKind.HEAL -> line(oval(f.x, f.y, f.r * (.3f + q * .7f), f.r * .26f * (.3f + q * .7f)), Color(.39f, .85f, .59f, k * .8f), 2.2f)
        FxKind.QUAKE -> line(oval(f.x, f.y, 44 * (.3f + q * .7f), 14 * (.3f + q * .7f)), Color(.79f, .64f, .42f, k), 3f)
        FxKind.PLUS -> alpha(k) { val y = f.y - q * 14; drawRect(hex(0xFF63D896), Offset(f.x - 1.5f, y - 5), Size(3f, 10f)); drawRect(hex(0xFF63D896), Offset(f.x - 5, y - 1.5f), Size(10f, 3f)) }
    }
}

private fun DrawScope.clouds(t: Float, cam: Camera) {
    val span = cam.viewW + 500
    for (i in 0 until 6) {
        val x = ((i * 290 + t * .005f * (i + 2) - cam.x * .25f) % span + span) % span - 220; val y = 18f + (i % 4) * 16
        val c = Color.White.copy(alpha = .55f)
        drawPath(oval(x, y, 34f, 6f), c); drawPath(oval(x + 20, y - 4, 20f, 6f), c); drawPath(oval(x - 18, y - 3, 16f, 5f), c)
    }
}

const val MM_W = 230f
const val MM_H = 16f
const val MM_Y = 6f

private fun DrawScope.minimap(r: Run, cam: Camera, d: Float) {
    val w = MM_W * d; val h = MM_H * d; val x = (size.width - w) / 2; val y = MM_Y * d
    drawRoundRect(hex(0xD90B1410), Offset(x - 3 * d, y - 3 * d), Size(w + 6 * d, h + 6 * d), androidx.compose.ui.geometry.CornerRadius(5 * d))
    drawRoundRect(GOLD_D, Offset(x - 3 * d, y - 3 * d), Size(w + 6 * d, h + 6 * d), androidx.compose.ui.geometry.CornerRadius(5 * d), style = Stroke(1.2f * d))
    drawRect(hex(0xFF5C4A30), Offset(x, y + h * .45f), Size(w, h * .3f))
    for (u in r.units) {
        if (u.dead) continue
        val c = if (u.player) (if (u.type == MINERO) hex(0xFFFFD75A) else hex(0xFF63D896)) else (if (u.d.boss) hex(0xFFC9B8FF) else hex(0xFFF0747F))
        val s = (if (u.d.boss) 4f else 2.4f) * d
        drawRect(c, Offset(x + u.x / W * w - s / 2, y + (2 + (if (u.type == MINERO) 0f else u.lane * 2.2f) + (if (u.d.boss) 2f else 0f)) * d), Size(s, s))
    }
    drawRect(GOLD, Offset(x + d, y + 2 * d), Size(5 * d, h - 4 * d)); drawRect(hex(0xFFC8434F), Offset(x + w - 6 * d, y + 2 * d), Size(5 * d, h - 4 * d))
    drawRect(Color.White, Offset(x + cam.x / W * w, y - d), Size(cam.viewW / W * w, h + 2 * d), style = Stroke(1.4f * d))
}

/** Dibuja el campo de batalla completo. t = tiempo en ms para animaciones del decorado; d = densidad de pantalla. */
fun DrawScope.drawScene(engine: Engine, cam: Camera, bg: Backdrop, t: Float, d: Float) {
    cam.fit(size.width, size.height)
    val r = engine.run
    bg.ensure(cam, size.height, themeOf(r))
    val k = cam.sc / bg.bs
    bg.far?.let { drawImage(it, srcOffset = IntOffset.Zero, srcSize = IntSize(it.width, it.height), dstOffset = IntOffset(((-cam.x * World.PAR - 40) * cam.sc).toInt(), 0),
        dstSize = IntSize((it.width * k).toInt(), (it.height * k).toInt()), filterQuality = FilterQuality.Low) }
    at(0f, cam.oy, cam.sc) { clouds(t, cam) }
    bg.near?.let { drawImage(it, srcOffset = IntOffset.Zero, srcSize = IntSize(it.width, it.height), dstOffset = IntOffset(((-cam.x - 40) * cam.sc).toInt(), 0),
        dstSize = IntSize((it.width * k).toInt(), (it.height * k).toInt()), filterQuality = FilterQuality.Low) }
    at(-cam.x * cam.sc, cam.oy, cam.sc) {
        val shake = if (r != null && r.baseFlash > 0) (sin(t) * 2) else 0f
        castle(t, r != null && r.baseFlash > 0, shake)
        tower(t, r != null && r.towerFlash > 0, r?.boss?.dead == false)
        if (r == null) return@at
        if (r.phase == Phase.BATTLE && !r.demo) dashedV(r.anchor + 14, GY0 - 10, GY1 + 8, if (r.order == Order.ADVANCE) hex(0x80E2B23A) else hex(0x7363D896))
        for (f in r.fx) if (f.kind == FxKind.CORPSE) fx(f, false)
        val frozen = r.freezeT > 0
        for (u in r.units.sortedWith(compareBy({ it.y }, { it.x }))) if (!u.dead && u.x > cam.x - 80 && u.x < cam.x + cam.viewW + 80) fighter(u, frozen)
        for (f in r.fx) if (f.kind != FxKind.CORPSE) fx(f, frozen)
        if (frozen) drawRect(hex(0x338CD2F5), Offset(0f, HORIZON), Size(BASE_X + 600, H))
    }
    if (r == null || r.demo || r.phase != Phase.BATTLE) return
    minimap(r, cam, d)
    r.boss?.let { b ->
        if (b.dead) return@let
        val w = 240 * d; val x = (size.width - w) / 2; val y = 32 * d
        drawRect(INK, Offset(x - 2 * d, y - 2 * d), Size(w + 4 * d, 12 * d)); drawRect(hex(0xFF2A2140), Offset(x, y), Size(w, 8 * d))
        drawRect(hex(0xFFA08CE8), Offset(x, y), Size(max(4f, w * b.hp / b.max), 8 * d))
        label(b.d.name, size.width / 2, y + 18 * d, 11.5f * d, Color.White, INK)
    }
}
