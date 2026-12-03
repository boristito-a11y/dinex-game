package com.dinex.batalla.render

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.dinex.batalla.game.Fighter
import com.dinex.batalla.game.MINERO
import com.dinex.batalla.game.MinerState
import com.dinex.batalla.game.UnitDef
import com.dinex.batalla.render.Text.label
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Aspecto de cada personaje: colores, casco, arma y accesorios. */
data class Spec(
    val s: Float, val body: Color, val skin: Color, val helmet: String, val weapon: String,
    val bulk: Float = 1f, val trim: Color? = null, val leg: Color? = null, val boot: Color? = null,
    val crest: Color? = null, val shield: String? = null, val armor: Color? = null, val robe: Color? = null,
    val hood: Color? = null, val eye: Color? = null, val hair: Color? = null, val poncho: Boolean = false,
    val cape: Color? = null, val helmCol: Color? = null, val tab: String? = null, val tabCol: Color = Color.White, val lean: Float = 0f,
)

val SPECS = mapOf(
    MINERO to Spec(1.08f, hex(0xFF8A6238), SKIN, "miner", "pick", leg = hex(0xFF4E5A44), boot = hex(0xFF3B2A20)),
    "espadachin" to Spec(1.14f, hex(0xFF1F7A4F), SKIN, "helm", "sword", trim = GOLD, leg = hex(0xFF3E4A52), boot = hex(0xFF2B2F36),
        crest = hex(0xFF3FD08A), shield = "coin", armor = hex(0xFFC6D0DC)),
    "escudero" to Spec(1.26f, STEEL, SKIN, "great", "mace", bulk = 1.35f, trim = GOLD, leg = STEEL_D, boot = hex(0xFF3B414B),
        shield = "tower", armor = GOLD),
    "arquero" to Spec(1.1f, hex(0xFFA8472F), SKIN, "chullo", "bow", trim = hex(0xFFF0D9A8), leg = hex(0xFF3B332B), boot = hex(0xFF2B2019), poncho = true),
    "sanador" to Spec(1.1f, hex(0xFF2C5F7C), SKIN, "cap", "staff", trim = GOLD, robe = hex(0xFF234B63), boot = hex(0xFF2B2019)),
    "lancero" to Spec(1.16f, hex(0xFF2F5D8A), SKIN, "helm", "spear", trim = GOLD, leg = hex(0xFF2B3A4A), boot = hex(0xFF1F2630),
        crest = hex(0xFFD8434F), armor = hex(0xFFC6D0DC)),
    "gigante" to Spec(1.9f, hex(0xFF4E7A58), hex(0xFFC99A72), "band", "club", bulk = 1.55f, trim = hex(0xFFC9A36B), leg = hex(0xFF3B4F3E),
        boot = hex(0xFF2B2019), armor = hex(0xFF8E6F4A)),
    "suscripcion" to Spec(1.12f, hex(0xFF5B4A8E), hex(0xFF2A2140), "hood", "sickle", robe = hex(0xFF372B5E), hood = hex(0xFF372B5E), eye = hex(0xFFC9B8FF)),
    "antojo" to Spec(.95f, hex(0xFFB5532A), hex(0xFFC9703A), "spikes", "dagger", leg = hex(0xFF5A2A18), boot = hex(0xFF2B1A12),
        hair = hex(0xFFF0A030), eye = hex(0xFFFFE58A), lean = .32f),
    "oferta" to Spec(1.22f, hex(0xFFC9A21F), hex(0xFFB98A5E), "band", "club", bulk = 1.4f, trim = hex(0xFFB3202C), leg = hex(0xFF5A4A1A),
        boot = hex(0xFF2B2019), tab = "2x1", tabCol = hex(0xFF8E1420)),
    "mini" to Spec(.84f, hex(0xFFC9A21F), hex(0xFFB98A5E), "band", "club", bulk = 1.2f, trim = hex(0xFFB3202C), leg = hex(0xFF5A4A1A), boot = hex(0xFF2B2019)),
    "cuota" to Spec(1.3f, hex(0xFF7A2A36), hex(0xFF3E1017), "great", "mace", bulk = 1.45f, trim = hex(0xFFC96A75), leg = hex(0xFF4A1620),
        boot = hex(0xFF1F0B0F), helmCol = hex(0xFF5A1B25), eye = hex(0xFFFF8A4A), armor = hex(0xFF5A1B25), tab = "%", tabCol = hex(0xFFFFE4E6)),
    "impulso" to Spec(2.15f, hex(0xFFA82835), hex(0xFF8E4A3A), "horn", "axe", bulk = 1.5f, trim = hex(0xFFFFD27A), leg = hex(0xFF4A1620),
        boot = hex(0xFF1F0B0F), helmCol = hex(0xFF3B2026), eye = hex(0xFFFFE58A), cape = hex(0xFFD8434F), armor = hex(0xFF3B2026)),
    "finmes" to Spec(2.55f, hex(0xFF262E35), hex(0xFF161B20), "crown", "great", bulk = 1.45f, trim = hex(0xFFB84754), leg = hex(0xFF161B20),
        boot = hex(0xFF0B0E11), helmCol = hex(0xFF1B2228), eye = hex(0xFFFF4A4A), shield = "calendar", cape = hex(0xFF5A1B25), armor = hex(0xFFB84754)),
)

enum class PoseMode { IDLE, MINE, CARRY }
class Pose(val walk: Float = .6f, val mv: Float = 0f, val atk: Float = -1f, val t: Float = 0f, val hurt: Float = 0f,
           val mode: PoseMode = PoseMode.IDLE, val swing: Float = 0f, val block: Boolean = false)

private val WLEN = mapOf("sword" to 12f, "great" to 17f, "mace" to 11f, "club" to 11f, "axe" to 13f, "sickle" to 10f)

private fun DrawScope.weapon(w: String, S: Float, p: Pose) {
    when (w) {
        "sword", "great" -> {
            val l = WLEN.getValue(w) * S; val t = (if (w == "great") 1.6f else 1.05f) * S
            shape(poly(.8f * S, -t, l - 2.2f * S, -t, l, 0f, l - 2.2f * S, t, .8f * S, t), if (w == "great") hex(0xFF7B8794) else hex(0xFFE4EAF0), 1.2f)
            drawLine(Color.White.copy(alpha = .6f), Offset(2 * S, -t * .2f), Offset(l - 3 * S, -t * .2f), .6f * S)
            shape(rrect(-.4f * S, -2.7f * S, 1.5f * S, 5.4f * S, .6f * S), if (w == "great") hex(0xFFB84754) else GOLD, 1.1f)
            seg(-2.6f * S, 0f, -.6f * S, 0f, 1.4f * S, hex(0xFF5E4023))
        }
        "mace" -> {
            seg(-1.5f * S, 0f, 8f * S, 0f, 1.5f * S, hex(0xFF6B4A2E))
            val pts = FloatArray(16) { i -> val k = i / 2; val a = k * PI_F / 4; val r = if (k % 2 == 1) 3.9f * S else 2.7f * S; if (i % 2 == 0) 9.6f * S + cos(a) * r else sin(a) * r }
            shape(poly(*pts), STEEL_D, 1.2f)
        }
        "club" -> {
            shape(Path().apply { moveTo(-1.5f * S, -.8f * S); lineTo(10 * S, -2.4f * S); quadraticTo(12.4f * S, 0f, 10 * S, 2.4f * S); lineTo(-1.5f * S, .8f * S); close() }, hex(0xFF7A5A36), 1.2f)
            for (k in floatArrayOf(5f, 8f)) drawRect(Color.Black.copy(alpha = .25f), Offset(k * S, -1.6f * S), androidx.compose.ui.geometry.Size(.6f * S, 3.2f * S))
        }
        "axe" -> {
            seg(-2 * S, 0f, 12 * S, 0f, 1.5f * S, hex(0xFF5E4023))
            shape(Path().apply {
                moveTo(8.5f * S, -.6f * S); quadraticTo(10 * S, -6 * S, 14 * S, -5.4f * S); quadraticTo(12.2f * S, 0f, 14 * S, 5.4f * S)
                quadraticTo(10 * S, 6 * S, 8.5f * S, .6f * S); close()
            }, STEEL, 1.2f)
        }
        "sickle" -> {
            seg(-1.5f * S, 0f, 5.5f * S, 0f, 1.3f * S, hex(0xFF3B2A20))
            val a = Path().apply { arc(7.5f * S, -3.4f * S, 4.6f * S, .4f, PI_F * 1.25f) }
            line(a, INK, 2.6f * S); line(a, hex(0xFFD9D0F2), 1.3f * S)
        }
        "pick" -> {
            seg(-2 * S, 0f, 9 * S, 0f, 1.4f * S, hex(0xFF7A5A36))
            val a = Path().apply { moveTo(8 * S, -5 * S); quadraticTo(11.2f * S, 0f, 8 * S, 5 * S) }
            line(a, INK, 2.8f * S); line(a, STEEL, 1.5f * S)
        }
        "dagger" -> shape(poly(.5f * S, -.9f * S, 5 * S, -.7f * S, 6.8f * S, 0f, 5 * S, .7f * S, .5f * S, .9f * S), hex(0xFFE4EAF0), 1.1f)
        "staff" -> {
            seg(-8 * S, 0f, 11 * S, 0f, 1.3f * S, hex(0xFF6B4A2E))
            val glow = p.atk >= 0
            if (glow) drawCircle(hex(0x6663D896), 5 * S, Offset(12.6f * S, 0f))
            shape(circle(12.6f * S, 0f, 2.3f * S), if (glow) hex(0xFFB6FFD3) else hex(0xFF63D896), 1.2f)
        }
        "spear" -> {
            seg(-9 * S, 0f, 15 * S, 0f, 1.2f * S, hex(0xFF7A5A36))
            shape(poly(15 * S, -1.7f * S, 20.5f * S, 0f, 15 * S, 1.7f * S), hex(0xFFE4EAF0), 1.1f)
            drawRect(hex(0xFFD8434F), Offset(13.3f * S, -1.3f * S), androidx.compose.ui.geometry.Size(1.5f * S, 2.6f * S))
        }
        "bow" -> {
            val draw = p.atk >= 0 && p.atk < .55f
            val pull = if (draw) (p.atk / .55f) * 4 * S else 0f
            val cx = -8 * S; val r = 8 * S; val ex = cx + r * cos(1.15f); val ey = r * sin(1.15f)
            val a = Path().apply { arc(cx, 0f, r, -1.15f, 1.15f) }
            line(a, INK, 2.6f * S); line(a, hex(0xFF8A5A2E), 1.4f * S)
            line(Path().apply { moveTo(ex, -ey); lineTo(ex - pull, 0f); lineTo(ex, ey) }, hex(0xFFE8DFCB), .6f * S)
            if (draw) {
                seg(ex - pull, 0f, ex - pull + 10 * S, 0f, .6f * S, hex(0xFFC9A36B))
                shape(poly(ex - pull + 10 * S, -1.2f * S, ex - pull + 12.5f * S, 0f, ex - pull + 10 * S, 1.2f * S), STEEL, .8f)
            }
        }
    }
}

private fun DrawScope.head(sp: Spec, x: Float, y: Float, r: Float) {
    shape(circle(x, y, r), sp.skin, 1.5f)
    when (sp.helmet) {
        "hood" -> {
            shape(Path().apply {
                moveTo(x - r * 1.3f, y + r * 1.15f); quadraticTo(x - r * 1.6f, y - r * 1.3f, x + r * .2f, y - r * 1.6f)
                quadraticTo(x + r * 1.35f, y - r * 1.1f, x + r * 1.15f, y + r * .2f); lineTo(x + r * .5f, y + r * 1.15f); close()
            }, sp.hood!!, 1.5f)
            drawPath(oval(x + r * .38f, y + r * .05f, r * .62f, r * .74f), hex(0xFF120D1E))
        }
        "helm" -> {
            shape(Path().apply { arc(x, y - r * .1f, r * 1.14f, PI_F * .98f, PI_F * 2.05f); lineTo(x + r * .98f, y + r * .5f); lineTo(x + r * .52f, y + r * .1f); lineTo(x - r * 1.12f, y + r * .1f); close() },
                vgrad(y - r * 1.2f, y + r * .4f, hex(0xFFDCE5EE), hex(0xFF8496AA)), 1.5f)
            shape(Path().apply { moveTo(x - r, y - r * .95f); quadraticTo(x - r * .1f, y - r * 2.3f, x + r * .95f, y - r); quadraticTo(x, y - r * 1.5f, x - r, y - r * .95f) }, sp.crest!!, 1.3f)
        }
        "chullo" -> {
            shape(Path().apply { arc(x, y - r * .15f, r * 1.12f, PI_F, 0f); lineTo(x + r * 1.12f, y + r * .05f); lineTo(x - r * 1.12f, y + r * .05f); close() }, hex(0xFFC8323C), 1.5f)
            drawRect(hex(0xFFF4EFE6), Offset(x - r * 1.05f, y - r * .42f), androidx.compose.ui.geometry.Size(r * 2.1f, r * .32f))
            for (i in 0 until 4) drawRect(hex(0xFF1F7A4F), Offset(x - r * .9f + i * r * .5f, y - r * .36f), androidx.compose.ui.geometry.Size(r * .22f, r * .2f))
            shape(poly(x - r * 1.05f, y, x - r * .15f, y, x - r * .6f, y + r * 1.45f), hex(0xFFC8323C), 1.3f)
            shape(circle(x, y - r * 1.4f, r * .36f), hex(0xFFF4EFE6), 1.2f)
        }
        "miner" -> {
            shape(Path().apply { arc(x, y - r * .15f, r * 1.12f, PI_F, 0f); lineTo(x + r * 1.55f, y - r * .02f); lineTo(x - r * 1.12f, y - r * .02f); close() }, hex(0xFFC9912A), 1.5f)
            shape(circle(x + r * .92f, y - r * .55f, r * .3f), hex(0xFFFFF4BE), 1.1f)
        }
        "great" -> {
            val p = rrect(x - r * 1.18f, y - r * 1.28f, r * 2.36f, r * 2.5f, r * .5f)
            if (sp.helmCol != null) shape(p, sp.helmCol, 1.5f) else shape(p, vgrad(y - r * 1.3f, y + r * 1.2f, hex(0xFFDCE5EE), hex(0xFF8496AA)), 1.5f)
            drawRect(hex(0xFF0F1316), Offset(x - r * .05f, y - r * .38f), androidx.compose.ui.geometry.Size(r * 1.22f, r * .32f))
            drawRect(hex(0xFF0F1316), Offset(x + r * .5f, y - r * .95f), androidx.compose.ui.geometry.Size(r * .2f, r * 1.6f))
        }
        "cap" -> {
            shape(Path().apply { arc(x, y - r * .2f, r * 1.1f, PI_F, 0f); close() }, sp.body, 1.5f)
            drawRect(sp.trim!!, Offset(x - r * 1.05f, y - r * .32f), androidx.compose.ui.geometry.Size(r * 2.1f, r * .28f))
            shape(Path().apply { moveTo(x - r * .5f, y + r * .6f); quadraticTo(x + r * .3f, y + r * 1.9f, x + r * .9f, y + r * .5f) }, hex(0xFFE8E2D4), 1.1f)
        }
        "band" -> drawRect(sp.trim ?: hex(0xFFB3202C), Offset(x - r * 1.02f, y - r * .6f), androidx.compose.ui.geometry.Size(r * 2.04f, r * .42f))
        "spikes" -> {
            val p = Path()
            for (i in 0 until 4) {
                val a0 = PI_F * (1.02f + i * .22f)
                p.moveTo(x + cos(a0) * r, y + sin(a0) * r); p.lineTo(x + cos(a0 + .1f) * r * 1.95f, y + sin(a0 + .1f) * r * 1.95f); p.lineTo(x + cos(a0 + .24f) * r, y + sin(a0 + .24f) * r)
            }
            shape(p, sp.hair!!, 1.2f)
        }
        "horn", "crown" -> {
            for (k in intArrayOf(-1, 1)) shape(Path().apply {
                moveTo(x + k * r * .7f, y - r * .8f); quadraticTo(x + k * r * 2, y - r * 1.1f, x + k * r * 1.7f, y - r * 2.3f)
                quadraticTo(x + k * r * 1.2f, y - r * 1.4f, x + k * r * .3f, y - r * 1.1f); close()
            }, BONE, 1.3f)
            shape(Path().apply { arc(x, y - r * .1f, r * 1.16f, PI_F * .95f, PI_F * 2.05f); lineTo(x + r * 1.02f, y + r * .55f); lineTo(x + r * .5f, y + r * .14f); lineTo(x - r * 1.14f, y + r * .14f); close() }, sp.helmCol!!, 1.5f)
            if (sp.helmet == "crown") shape(Path().apply {
                moveTo(x - r * .85f, y - r)
                for (i in 0 until 4) { lineTo(x - r * .85f + (i + .5f) * r * .42f, y - r * 1.8f); lineTo(x - r * .85f + (i + 1) * r * .42f, y - r * 1.08f) }
                close()
            }, sp.trim!!, 1.2f)
        }
    }
    when {
        sp.helmet == "great" -> if (sp.eye != null) drawRect(sp.eye, Offset(x + r * .2f, y - r * .32f), androidx.compose.ui.geometry.Size(r * .75f, r * .2f))
        sp.eye != null -> drawCircle(sp.eye, r * .25f, Offset(x + r * .44f, y - r * .05f))
        else -> drawCircle(INK, r * .17f, Offset(x + r * .46f, y - r * .05f))
    }
}

private fun DrawScope.shieldOf(sp: Spec, x: Float, y: Float, S: Float, p: Pose) {
    if (sp.shield == "coin") {
        shape(circle(x, y, 5.2f * S), vgrad(y - 5 * S, y + 5 * S, hex(0xFFFFE27A), hex(0xFFC8962A)), 1.7f)
        line(circle(x, y, 3.5f * S), GOLD_D, 1.1f)
        drawCircle(GOLD_D, 1.3f * S, Offset(x, y))
        if (p.block) line(circle(x, y, 6.8f * S), hex(0xF28CD2F5), 2f)
    } else {
        val cal = sp.shield == "calendar"; val w = (if (cal) 7.5f else 6.8f) * S; val h = (if (cal) 13f else 12.5f) * S
        val path = rrect4(x - w / 2, y - h / 2, w, h, 1.5f * S, 1.5f * S, 3 * S, 3 * S)
        if (cal) {
            shape(path, hex(0xFF1B2228), 1.7f)
            drawRect(hex(0xFFB84754), Offset(x - w / 2 + 1, y - h / 2 + 1), androidx.compose.ui.geometry.Size(w - 2, h * .22f))
            label("30", x, y + h * .12f, 4.4f * S, hex(0xFFF7FAF7))
        } else {
            shape(path, vgrad(y - h / 2, y + h / 2, hex(0xFFDCE5EE), hex(0xFF8496AA)), 1.7f)
            line(Path().apply { arc(x, y - .8f * S, 1.4f * S, PI_F, 0f) }, GOLD_D, 1.1f * S)
            drawRect(GOLD, Offset(x - 2 * S, y - .8f * S), androidx.compose.ui.geometry.Size(4 * S, 3.2f * S))
        }
    }
}

/** Guerrero articulado mirando a la derecha. El origen es el punto entre los pies. */
fun DrawScope.rig(sp: Spec, p: Pose) {
    val S = sp.s; val B = sp.bulk; val leg = 9.5f * S; val tor = 10 * S; val hr = 4 * S; val arm = 8 * S
    val a = p.atk; val ph = p.walk; val mv = p.mv; val w = sp.weapon
    var lean = sp.lean + mv * .07f
    if (p.mode == PoseMode.CARRY) lean += .32f
    if (p.mode == PoseMode.MINE) lean += .12f + (if (p.swing > .6f) (p.swing - .6f) * 1.1f else 0f)
    if (a >= 0 && w != "staff" && w != "bow") lean += sin(min(1f, a * 1.5f) * PI_F) * .22f
    if (p.hurt > 0) lean -= .28f * p.hurt
    val hipY = -leg - abs(sin(ph)) * 1.1f * S * mv
    val nx = sin(lean) * tor; val ny = hipY - cos(lean) * tor
    val hx = nx + sin(lean) * hr; val hy = ny - cos(lean) * hr * .95f
    val sx = sin(lean) * tor * .84f; val sy = hipY - cos(lean) * tor * .84f
    val lc = sp.leg ?: sp.body
    sp.cape?.let { cape ->
        val wv = sin(p.t * 5) * 1.5f * S + mv * 3 * S
        shape(Path().apply { moveTo(sx + 1.5f * S, sy - 1.5f * S); lineTo(sx - 3 * S, sy - .5f * S); quadraticTo(-7 * S - wv, hipY - 2 * S, -6.5f * S - wv * 1.5f, -2.5f * S); lineTo(-1 * S, -4.5f * S); close() }, cape, 1.5f)
    }
    if (p.mode == PoseMode.CARRY) {
        shape(oval(sx - 5 * S, sy + 1.5f * S, 4.4f * S, 5 * S, -.3f), hex(0xFFB89B6A), 1.5f)
        shape(circle(sx - 5.6f * S, sy - 3 * S, 1.6f * S), GOLD, 1.1f)
    }
    if (sp.shield == null && p.mode != PoseMode.CARRY) {
        val sw = .3f - sin(ph) * .5f * mv
        seg(sx, sy, sx + sin(sw) * arm * .9f, sy + cos(sw) * arm * .9f, 2.6f * S * B, shade(sp.body))
    }
    if (sp.robe == null) {
        val st = 4.4f * S * mv
        for (k in intArrayOf(1, 0)) {
            val s = if (k == 1) -1 else 1
            val fx = sin(ph) * st * s; val lift = max(0f, cos(ph) * s) * 2.4f * S * mv
            val kx = fx * .5f + 1.6f * S; val ky = (hipY - lift) * .5f; val col = if (k == 1) shade(lc) else lc
            seg(0f, hipY, kx, ky, 3.3f * S * B, col); seg(kx, ky, fx, -lift - S, 3 * S * B, col)
            seg(fx - .6f * S, -lift - .7f * S, fx + 2 * S, -lift - .7f * S, 2.3f * S, sp.boot ?: INK)
        }
    }
    seg(0f, hipY, nx, ny + 1.5f * S, 6 * S * B, sp.body)
    drawLine(Color.White.copy(alpha = .22f), Offset(-1.7f * S * B, hipY - 1.2f * S), Offset(nx - 1.7f * S * B, ny + 2.4f * S), 1.1f * S, StrokeCap.Round)
    sp.robe?.let { robe ->
        val sw = sin(ph) * 1.5f * S * mv
        shape(poly(-3.3f * S * B, hipY - 2 * S, 3.3f * S * B, hipY - 2 * S, 4.8f * S + sw, -.5f * S, -4.8f * S + sw, -.5f * S), robe, 1.5f)
        sp.trim?.let { drawLine(it, Offset(-4.4f * S + sw, -1.6f * S), Offset(4.4f * S + sw, -1.6f * S), S) }
    }
    if (sp.poncho) {
        val mx = nx * .5f
        shape(poly(nx - 4.4f * S, ny + 2.5f * S, nx + 4.4f * S, ny + 2.5f * S, mx + 5.8f * S, hipY - 1.5f * S, mx, hipY + 2 * S, mx - 5.8f * S, hipY - 1.5f * S), sp.body, 1.5f)
        line(Path().apply { moveTo(mx - 4.6f * S, hipY - 3.2f * S); lineTo(mx, hipY - .6f * S); lineTo(mx + 4.6f * S, hipY - 3.2f * S) }, sp.trim!!, 1.2f * S)
    } else if (sp.trim != null && sp.robe == null) {
        drawLine(sp.trim, Offset(-2.9f * S * B, hipY - 1.4f * S), Offset(2.9f * S * B, hipY - 1.4f * S), 1.5f * S)
    }
    sp.tab?.let { label(it, nx * .5f + .4f * S, (ny + hipY) * .5f + .8f * S, if (it.length > 1) 3.5f * S else 5.6f * S, sp.tabCol) }
    head(sp, hx, hy, hr)
    if (sp.shield != null) shieldOf(sp, nx * .5f + 4.4f * S * B, (ny + hipY) * .5f + .5f * S, S, p)
    // brazo del arma: phi = ángulo del brazo, psi = ángulo del arma
    var phi: Float; var psi: Float?; var len = 1f
    val sw = sin(ph) * .35f * mv
    when {
        p.mode == PoseMode.CARRY -> { phi = -2.4f; psi = null; len = .8f }
        w == "pick" -> if (p.mode == PoseMode.MINE) { val q = p.swing; phi = if (q < .6f) -2f + q * .4f else min(.85f, -1.76f + (q - .6f) * 8); psi = phi - .3f } else { phi = 1.1f + sw; psi = -2f }
        w == "bow" -> if (a >= 0) { phi = -.12f; psi = 0f } else { phi = .95f + sw; psi = -.95f }
        w == "staff" -> if (a >= 0) { phi = -.4f - sin(a * PI_F) * .6f; psi = -1.5f } else { phi = .35f + sw * .4f; psi = -1.52f }
        w == "dagger" -> if (a >= 0) { phi = .05f; len = .55f + sin(a * PI_F) * .7f; psi = 0f } else { phi = .9f + sw; psi = .25f }
        w == "spear" -> if (a >= 0) { phi = -.05f; len = .5f + sin(a * PI_F) * .75f; psi = 0f } else { phi = .55f + sw; psi = -1.25f }
        a >= 0 -> when {
            a < .35f -> { val q = a / .35f; phi = -.2f - 1.6f * q; psi = -1.2f - 1.4f * q }
            a < .6f -> { val q = (a - .35f) / .25f; phi = -1.8f + 2.6f * q; psi = -2.6f + 3.3f * q }
            else -> { val q = (a - .6f) / .4f; phi = .8f; psi = .7f - 1.85f * q }
        }
        else -> { phi = .75f + sw; psi = -1.15f }
    }
    val ax = sx + cos(phi) * arm * len; val ay = sy + sin(phi) * arm * len
    val wl = WLEN[w]
    if (a >= .35f && a < .66f && wl != null) {
        line(Path().apply { arc(sx, sy, arm + wl * S * .75f, -2f, min(1.1f, -2f + (a - .35f) * 12)) }, Color.White.copy(alpha = .5f), 2.4f * S)
    }
    seg(sx, sy, ax, ay, 2.7f * S * B, sp.body)
    sp.armor?.let { shape(oval(sx + .4f * S, sy + .4f * S, 2.6f * S * B, 2 * S * B, lean), it, 1.2f) }
    shape(circle(ax, ay, 1.5f * S), sp.skin, 1f)
    if (psi != null) at(ax, ay, rotRad = psi) { weapon(w, S, p) }
}

fun DrawScope.ant(r: Float, age: Float, moving: Boolean) {
    val t = age * 26 * (if (moving) 1 else 0)
    val legs = Path()
    for (i in 0 until 3) {
        val bx = -r * .5f + i * r * .55f; val k = sin(t + i * 2.1f) * r * .4f
        legs.moveTo(bx, -r * .7f); legs.lineTo(bx - r * .25f + k, -r * .15f); legs.lineTo(bx - r * .4f + k * 1.4f, 0f)
    }
    legs.moveTo(r * 1.25f, -r * 1.3f); legs.quadraticTo(r * 1.9f, -r * 2.3f, r * 2.3f, -r * 1.7f)
    line(legs, INK, 1.3f)
    shape(oval(-r * 1.05f, -r * .95f, r * .95f, r * .7f, -.2f), vgrad(-r * 1.7f, -r * .2f, hex(0xFF8E2F3A), hex(0xFF4A141C)), 1.4f)
    shape(circle(0f, -r * .8f, r * .5f), hex(0xFF6E1F2A), 1.4f)
    shape(oval(r * .95f, -r * 1.05f, r * .62f, r * .56f), vgrad(-r * 1.6f, -r * .5f, hex(0xFF8E2F3A), hex(0xFF55161F)), 1.4f)
    drawCircle(hex(0xFFFFE58A), r * .16f, Offset(r * 1.2f, -r * 1.12f))
    drawPath(oval(-r * 1.2f, -r * 1.25f, r * .4f, r * .15f, -.3f), Color.White.copy(alpha = .35f))
}

fun poseOf(u: Fighter): Pose {
    val mine = u.type == MINERO && u.st == MinerState.GATHER
    return Pose(u.wph, if (u.moving) 1f else 0f, if (u.atkT > 0) 1 - u.atkT / u.atkDur else -1f, u.age,
        if (u.flash > 0) u.flash / .14f else 0f, if (mine) PoseMode.MINE else if (u.carry) PoseMode.CARRY else PoseMode.IDLE,
        if (mine) ((2.6f - u.w) % .65f) / .65f else 0f, u.shield)
}

fun scaleOf(u: Fighter): Float {
    var s = if (u.type == MINERO) 1.08f else 1.02f + .04f * u.lane
    if (u.d.grows) s *= 1 + min(.3f, u.age * .007f)
    return s
}

/** Personaje en su posición, con sombra, animación y barra de vida. frozen = ingresos congelados. */
fun DrawScope.fighter(u: Fighter, frozen: Boolean) {
    val s = scaleOf(u); val sp = SPECS[u.type]; val r = u.d.r
    val hgt = (SPRITE_H[u.type] ?: if (sp != null) 31 * sp.s else r * 2.2f) * s
    val hop = if (u.hop > 0) sin(u.hop * PI_F * .5f) * 16 else 0f
    at(u.x, u.y) {
        drawPath(oval(0f, 1f, r * 1.15f * s, r * .34f * s), hex(0x4D080E0B))
        if (u.type == "finmes" && u.phase >= 2) {
            val col = if (u.phase == 3) Color(1f, .35f, .35f, .5f + .4f * sin(u.age * 12)) else hex(0xCC8CD2F5)
            line(oval(0f, 0f, r * 1.7f, r * .5f), col, 3f)
        }
        val a = if (u.down > 0) .75f else if (u.type == MINERO && frozen) .6f else 1f
        alpha(a) {
            at(0f, -hop, u.face * s, s, if (u.down > 0) -1.35f else 0f) {
                Text.mirror = u.face < 0
                if (u.type == "impulso" && u.charge > 0) for (i in 0 until 4) {
                    val y = -12f - i * 12; val l = 10f + ((i * 7 + floor(u.age * 20).toInt()) % 3) * 6
                    drawLine(Color.White.copy(alpha = .75f), Offset(-26f, y), Offset(-26 - l, y), 2.2f, StrokeCap.Round)
                }
                if (!spriteBody(u.type, poseOf(u), u.player)) { if (u.type == "hormiga") ant(r, u.age, u.moving) else rig(sp!!, poseOf(u)) }
                Text.mirror = false
            }
        }
    }
    if (u.down > 0) label("${kotlin.math.ceil(u.down).toInt()}", u.x, u.y - 22, 12f, Color.White, hex(0xFF372B5E))
    else if (u.hp < u.max && !u.d.boss) {
        val w = max(16f, r * 2.1f); val x = u.x - w / 2; val y = u.y - hgt - 7 - hop
        drawRect(INK, Offset(x - 1, y - 1), androidx.compose.ui.geometry.Size(w + 2, 5f))
        drawRect(if (u.player) hex(0xFF63D896) else hex(0xFFF0747F), Offset(x, y), androidx.compose.ui.geometry.Size(max(1.5f, w * max(0f, u.hp / u.max)), 3f))
    }
}

/** Retrato para botones, fichas y paneles. Dibuja dentro de un recuadro de w x h. */
fun DrawScope.portrait(type: String, def: UnitDef, tint: Color? = null) {
    Sprites.units[type]?.let { img ->
        val k = minOf(size.width / img.width, size.height / img.height)
        drawSprite(img, size.width / 2, size.height, img.width * k, img.height * k, tint); return
    }
    val sp = SPECS[type]
    val k = size.height / (if (sp != null) max(40f, 36 * sp.s) else 26f) * .86f
    at(size.width * .44f, size.height * .94f, k) {
        if (type == "hormiga") at(4f, 0f) { ant(def.r, .4f, false) } else rig(sp!!, Pose())
    }
}

val DASH = PathEffect.dashPathEffect(floatArrayOf(5f, 6f))
fun DrawScope.dashedV(x: Float, y0: Float, y1: Float, color: Color) =
    drawLine(color, Offset(x, y0), Offset(x, y1), 2f, pathEffect = DASH)
