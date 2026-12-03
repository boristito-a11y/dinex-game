package com.dinex.batalla.render

import android.content.res.Resources
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.dinex.batalla.R
import com.dinex.batalla.game.MINERO
import kotlin.math.abs
import kotlin.math.sin

/** Ilustraciones del juego (recortadas del arte oficial), cargadas una vez al iniciar. */
object Sprites {
    val units = HashMap<String, ImageBitmap>()
    var castles: List<ImageBitmap> = emptyList()
    var towers: List<ImageBitmap> = emptyList()
    var backs: List<ImageBitmap> = emptyList()
    var mine: ImageBitmap? = null

    fun load(res: Resources) {
        fun img(id: Int) = ImageBitmap.imageResource(res, id)
        mapOf(
            MINERO to R.drawable.ali_minero, "espadachin" to R.drawable.ali_espadachin, "escudero" to R.drawable.ali_escudero,
            "arquero" to R.drawable.ali_arquero, "sanador" to R.drawable.ali_sanador, "lancero" to R.drawable.ali_lancero,
            "gigante" to R.drawable.ali_gigante, "hormiga" to R.drawable.ene_hormiga, "suscripcion" to R.drawable.ene_suscripcion,
            "antojo" to R.drawable.ene_antojo, "oferta" to R.drawable.ene_oferta, "cuota" to R.drawable.ene_cuota,
            "impulso" to R.drawable.ene_impulso, "finmes" to R.drawable.ene_finmes,
        ).forEach { (k, v) -> units[k] = img(v) }
        units["mini"] = units.getValue("oferta")
        castles = listOf(R.drawable.castillo_1, R.drawable.castillo_2, R.drawable.castillo_3).map(::img)
        towers = listOf(R.drawable.torre_1, R.drawable.torre_2, R.drawable.torre_3).map(::img)
        backs = listOf(R.drawable.fondo_valle, R.drawable.fondo_mercado, R.drawable.fondo_pantano, R.drawable.fondo_ciudadela).map(::img)
        mine = img(R.drawable.mina)
    }
}

/** Altura de cada personaje en el mundo, respetando las proporciones del arte. */
val SPRITE_H = mapOf(
    MINERO to 34f, "espadachin" to 37f, "escudero" to 39f, "arquero" to 36f, "sanador" to 37f, "lancero" to 43f, "gigante" to 62f,
    "hormiga" to 15f, "suscripcion" to 40f, "antojo" to 33f, "oferta" to 39f, "mini" to 27f, "cuota" to 44f, "impulso" to 64f, "finmes" to 78f,
)

private const val K = 8f // dibuja con más resolución para que las imágenes no tiemblen al moverse

/** Imagen apoyada en el suelo: (cx, bottom) es el centro de los pies. */
fun DrawScope.drawSprite(img: ImageBitmap, cx: Float, bottom: Float, w: Float, h: Float = w * img.height / img.width, tint: Color? = null) =
    at(cx, bottom, 1 / K) {
        drawImage(img, IntOffset.Zero, IntSize(img.width, img.height), IntOffset((-w / 2 * K).toInt(), (-h * K).toInt()), IntSize((w * K).toInt(), (h * K).toInt()),
            filterQuality = FilterQuality.Medium, colorFilter = tint?.let { ColorFilter.tint(it, BlendMode.SrcAtop) })
    }

/**
 * Personaje dibujado con su ilustración y animado por partes del movimiento:
 * balanceo al caminar, impulso al atacar, golpe con el pico, retroceso al recibir daño y respiración.
 * El arte de los aliados mira a la derecha y el de los enemigos a la izquierda.
 */
fun DrawScope.spriteBody(type: String, p: Pose, player: Boolean): Boolean {
    val img = Sprites.units[type] ?: return false
    val h = SPRITE_H[type] ?: 36f; val w = h * img.width / img.height
    val a = p.atk; val mv = p.mv
    val bob = -abs(sin(p.walk)) * 2.2f * mv
    var rot = sin(p.walk) * .05f * mv - .14f * p.hurt
    var dx = 0f
    if (a >= 0) { dx = sin(a * PI_F) * 5; rot += if (a < .35f) -.18f * (a / .35f) else -.18f + .42f * sin((a - .35f) / .65f * PI_F) }
    if (p.mode == PoseMode.MINE) rot += if (p.swing < .6f) -.15f * (p.swing / .6f) else -.15f + .4f * ((p.swing - .6f) / .4f)
    val breathe = 1 + .02f * sin(p.t * 3)
    at(dx, bob, 1f, breathe, rot) {
        at(0f, 0f, if (player) 1f else -1f, 1f) { drawSprite(img, 0f, 0f, w, h, if (p.hurt > 0) Color.White.copy(alpha = .55f * p.hurt) else null) }
    }
    if (p.mode == PoseMode.CARRY) coin(-4f, -h - 6 + bob, 4f)
    return true
}
