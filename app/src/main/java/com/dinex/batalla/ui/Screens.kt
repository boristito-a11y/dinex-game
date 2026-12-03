package com.dinex.batalla.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.dinex.batalla.R
import com.dinex.batalla.game.ARM_MAX
import com.dinex.batalla.game.CASTILLO
import com.dinex.batalla.game.ENEMIES
import com.dinex.batalla.game.ERAS
import com.dinex.batalla.game.LEVELS
import com.dinex.batalla.game.MINERO
import com.dinex.batalla.game.TROOPS
import com.dinex.batalla.game.TROOP_ORDER
import com.dinex.batalla.game.TUTORIAL
import com.dinex.batalla.game.UnitDef
import com.dinex.batalla.game.armCost
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun Screens(vm: GameViewModel, ui: UiState) {
    when (ui.screen) {
        Screen.INTRO -> Loading(vm)
        Screen.MENU -> Title(vm, ui.save)
        Screen.CAMPAIGN -> Campaign(vm, ui.save)
        Screen.LEVEL -> Box { Campaign(vm, ui.save); Dim(center = true) { LevelPanel(vm, ui.level, ui.save) } }
        Screen.ARMORY -> Armory(vm, ui.save)
        Screen.CODEX -> Codex(vm, ui.save)
        Screen.TUTORIAL -> Tutorial(vm, ui.tutorialStep, ui.tutorialThen != null)
        Screen.PAUSE -> Dim(center = true) { GamePanel { Guide(4, "Pausa", "Tranquilo, los gastos también esperan.") {
            GameButton("Seguir jugando", vm::resume, gold = true); GameButton("Mapa", vm::quit)
        } } }
        Screen.LEVEL_WIN -> Dim(center = true) { LevelWin(vm) }
        Screen.LEVEL_LOSE -> Dim(center = true) { GamePanel { Guide(6, "El Castillo cayó", "No te rindas: mejora tus tropas en la Armería o junta más oro antes de avanzar.") {
            GameButton("Reintentar", { vm.playLevel(vm.engine.run?.level ?: 1) }, gold = true); GameButton("Armería", vm::armory); GameButton("Mapa", vm::quit)
        } } }
        Screen.BATTLE -> Unit
    }
}

// ---------- piezas comunes ----------
@Composable private fun Title(t: String) = Text(t, style = MaterialTheme.typography.headlineSmall, color = Pal.Gold, textAlign = TextAlign.Center)
@Composable private fun Body(t: String, color: Color = Pal.Text) = Text(t, style = MaterialTheme.typography.bodyMedium, color = color, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 4.dp))

/** Michi explica: su cara cambia según lo que pasa. */
@Composable
private fun Guide(pose: Int, title: String, say: String, buttons: @Composable () -> Unit) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
    Michi(Modifier.size(120.dp), pose = pose, waving = pose != 6)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Title(title); Spacer(Modifier.height(6.dp)); Speech(say); Spacer(Modifier.height(12.dp))
        // si los botones no entran en una línea, bajan a la siguiente en vez de aplastarse
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) { buttons() }
    }
}

@Composable
private fun Dim(center: Boolean = false, content: @Composable () -> Unit) = Box(
    Modifier.fillMaxSize().background(Color(0xB3050A08)).clickable(remember { MutableInteractionSource() }, null) {}.padding(horizontal = 18.dp, vertical = 12.dp),
    contentAlignment = if (center) Alignment.Center else Alignment.TopStart,
) { content() }

@Composable
private fun Page(vm: GameViewModel, title: String, s: SaveView, content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xF20B1A12), Color(0xFF050A08)))).clickable(remember { MutableInteractionSource() }, null) {}
        .padding(horizontal = 18.dp, vertical = 10.dp),
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        GameButton("‹ Volver", vm::menu, small = true)
        Text(title, style = MaterialTheme.typography.headlineSmall, color = Pal.Gold, modifier = Modifier.weight(1f))
        PlusPill(s.plus); GemPill(s.gems)
    }
    content()
}

/** Dónde quedó una ilustración dibujada entera a lo alto (los costados se rellenan con la misma imagen oscurecida). */
private class Fit(val s: Float, val ox: Float, val oy: Float) {
    fun x(v: Float) = ox + v * s
    fun y(v: Float) = oy + v * s
}

private fun fitOf(w: Float, h: Float, img: ImageBitmap): Fit {
    val s = min(w / img.width, h / img.height)
    return Fit(s, (w - img.width * s) / 2, (h - img.height * s) / 2)
}

private fun DrawScope.illustration(img: ImageBitmap): Fit {
    val cover = max(size.width / img.width, size.height / img.height)
    drawImage(img, dstOffset = IntOffset(((size.width - img.width * cover) / 2).toInt(), ((size.height - img.height * cover) / 2).toInt()),
        dstSize = IntSize((img.width * cover).toInt(), (img.height * cover).toInt()), filterQuality = FilterQuality.Low)
    drawRect(Color(0xB3000000))
    val f = fitOf(size.width, size.height, img)
    drawImage(img, dstOffset = IntOffset(f.ox.roundToInt(), f.oy.roundToInt()), dstSize = IntSize((img.width * f.s).roundToInt(), (img.height * f.s).roundToInt()), filterQuality = FilterQuality.Medium)
    val edge = 40 * density // funde los bordes con el relleno
    drawRect(Brush.horizontalGradient(listOf(Color(0xB3000000), Color.Transparent), f.ox, f.ox + edge), Offset(f.ox, 0f), Size(edge, size.height))
    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color(0xB3000000)), size.width - f.ox - edge, size.width - f.ox), Offset(size.width - f.ox - edge, 0f), Size(edge, size.height))
    return f
}

// ---------- pantalla de carga: solo se mueve la barra ----------
@Composable
private fun Loading(vm: GameViewModel) {
    val img = ImageBitmap.imageResource(R.drawable.pantalla_carga)
    val p = remember { Animatable(0f) }
    val shine = rememberInfiniteTransition(label = "brillo").animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "brillo")
    LaunchedEffect(Unit) { p.animateTo(1f, tween(2600, easing = FastOutSlowInEasing)); delay(300); vm.introDone() }
    Canvas(Modifier.fillMaxSize().background(Color.Black)) {
        val f = illustration(img)
        // hueco de la barra en la ilustración (x 196-746, y 413-445): se vacía y se llena según el avance
        val x0 = f.x(197f); val x1 = f.x(745f); val y0 = f.y(412f); val y1 = f.y(445f)
        val r = CornerRadius((y1 - y0) / 2)
        drawRoundRect(Color(0xFF3B2A1A), Offset(x0, y0), Size(x1 - x0, y1 - y0), r)
        val w = (x1 - x0) * p.value
        if (w > 2) {
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFFFE27A), Color(0xFFF2B53A), Color(0xFFD08A10)), y0, y1), Offset(x0, y0), Size(w, y1 - y0), r)
            val sx = x0 + w * shine.value
            drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color(0x99FFFFFF), Color.Transparent), sx - 30, sx + 30), Offset(max(x0, sx - 30), y0 + 2), Size(min(60f, x0 + w - max(x0, sx - 30)).coerceAtLeast(0f), (y1 - y0) / 2))
        }
    }
}

// ---------- portada: el botón Jugar late ----------
private const val JX0 = 325f; private const val JY0 = 450f; private const val JX1 = 617f; private const val JY1 = 574f

@Composable
private fun Title(vm: GameViewModel, s: SaveView) {
    val img = ImageBitmap.imageResource(R.drawable.portada)
    val beat = rememberInfiniteTransition(label = "jugar").animateFloat(0f, 1f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "latido")
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) {
            detectTapGestures { pos ->
                val f = fitOf(size.width.toFloat(), size.height.toFloat(), img)
                if (pos.x in f.x(JX0)..f.x(JX1) && pos.y in f.y(JY0)..f.y(JY1)) vm.campaign()
            }
        }) {
            val f = illustration(img)
            // redibuja el botón Jugar un poco más grande y con brillo, al ritmo del latido
            // solo el marco del botón (x 347-592, y 456-570), recortado redondo para que no se vea el fondo
            val k = 1 + .06f * beat.value
            val w = (592 - 347) * f.s * k; val h = (570 - 456) * f.s * k
            val cx = f.x((347 + 592) / 2f); val cy = f.y((456 + 570) / 2f)
            drawCircle(Brush.radialGradient(listOf(Color(0x55FFE27A), Color.Transparent), Offset(cx, cy), w * .65f), w * .65f, Offset(cx, cy))
            val clip = Path().apply { addRoundRect(RoundRect(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2, CornerRadius(h * .18f))) }
            clipPath(clip) {
                drawImage(img, IntOffset(347, 456), IntSize(592 - 347, 570 - 456),
                    IntOffset((cx - w / 2).roundToInt(), (cy - h / 2).roundToInt()), IntSize(w.roundToInt(), h.roundToInt()), filterQuality = FilterQuality.Medium)
            }
        }
        Column(Modifier.align(Alignment.CenterStart).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            GameButton("Armería", vm::armory, icon = R.drawable.ic_avanzar)
            GameButton("Bestiario", vm::codex, icon = R.drawable.ic_estrella)
        }
        Column(Modifier.align(Alignment.TopEnd).padding(12.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GemPill(s.gems); PlusPill(s.plus)
        }
        Michi(Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 6.dp).size(110.dp), pose = 1)
    }
}

// ---------- campaña: el mapa con los 12 niveles ----------
/** Monedas del camino del mapa (en píxeles de la ilustración 2000×667) donde va cada nivel. */
private val NODES = listOf(85f to 360f, 188f to 342f, 298f to 362f, 432f to 343f, 598f to 385f, 718f to 345f, 818f to 345f, 925f to 343f,
    1067f to 380f, 1187f to 353f, 1303f to 362f, 1450f to 345f)

@Composable
private fun Campaign(vm: GameViewModel, s: SaveView) = BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black).clickable(remember { MutableInteractionSource() }, null) {}) {
    val k = maxHeight / 667f
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    LaunchedEffect(Unit) {
        val x = with(density) { (k * NODES[minOf(12, s.camp) - 1].first).toPx() - maxWidth.toPx() / 2 }
        scroll.scrollTo(x.toInt().coerceAtLeast(0))
    }
    Box(Modifier.fillMaxSize().horizontalScroll(scroll)) {
        Box(Modifier.width(k * 2000f).fillMaxHeight()) {
            Image(painterResource(R.drawable.mapa_campana), "Mapa de la campaña", Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
            ERAS.forEachIndexed { i, era ->
                Text("Era ${i + 1} · $era", style = MaterialTheme.typography.titleSmall, color = Color.White,
                    modifier = Modifier.offset(x = k * (60f + 500f * i), y = 58.dp).background(Color(0xB3000000), RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 4.dp))
            }
            NODES.forEachIndexed { i, (x, y) -> LevelNode(i + 1, s, vm, Modifier.offset(x = k * x - 30.dp, y = k * y - 30.dp)) }
        }
    }
    Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        GameButton("‹ Inicio", vm::menu, small = true)
        Spacer(Modifier.weight(1f))
        PlusPill(s.plus); GemPill(s.gems)
    }
}

@Composable
private fun LevelNode(level: Int, s: SaveView, vm: GameViewModel, modifier: Modifier) {
    val done = level in s.stars; val lock = level > s.camp; val next = level == s.camp
    val boss = LEVELS[level - 1].boss != null
    val glow = if (next) rememberInfiniteTransition(label = "nodo").animateFloat(1f, 1.18f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "pulso").value else 1f
    Box(modifier.size(60.dp).clickable(enabled = !lock) { vm.openLevel(level) }, contentAlignment = Alignment.Center) {
        if (next) Box(Modifier.size(60.dp).graphicsLayer { scaleX = glow; scaleY = glow }.border(3.dp, Color(0xFFFFE27A), CircleShape))
        Box(Modifier.size(44.dp).background(if (lock) Color(0xCC1A1A1A) else if (boss) Color(0xE68E2733) else Color(0xE63A2400), CircleShape)
            .border(2.5.dp, if (lock) Color(0xFF555555) else Pal.Gold, CircleShape), contentAlignment = Alignment.Center) {
            if (lock) Icon(R.drawable.ic_candado, 24.dp) else Text("$level", style = MaterialTheme.typography.titleLarge, color = Color.White)
        }
        if (done) Icon(R.drawable.ic_estrella, 22.dp, Modifier.align(Alignment.TopEnd))
        if (next) Michi(Modifier.size(64.dp).offset(y = (-58).dp), pose = 3)
    }
}

@Composable
private fun LevelPanel(vm: GameViewModel, level: Int, s: SaveView) = GamePanel {
    val lv = LEVELS[level - 1]
    val foes = (listOfNotNull(lv.boss) + lv.roster).distinct()
    val nt = TROOP_ORDER.firstOrNull { TROOPS.getValue(it).unlock == level + 1 }
    val first = level !in s.stars
    val tip = when {
        lv.boss != null && first -> "¡Ojo, aquí hay un jefe! Si lo vences por primera vez ganas 1 día de Dinex Plus."
        lv.boss != null -> "${ENEMIES.getValue(lv.boss).name}: ${ENEMIES.getValue(lv.boss).desc}"
        else -> ENEMIES.getValue(lv.roster.last()).let { "${it.name}: ${it.desc}" }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Michi(Modifier.size(110.dp), pose = if (lv.boss != null) 4 else 3)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Title("Nivel $level: ${lv.name}")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                foes.forEach { Portrait(it, Modifier.size(46.dp, 52.dp).background(Color(0x40000000), RoundedCornerShape(8.dp))) }
            }
            Speech(tip)
            Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Premio: ", style = MaterialTheme.typography.labelLarge, color = Pal.Text); GemIcon(18.dp); HSpace(4.dp)
                Text("${if (first) 10 + 4 * level else 4}" + if (nt != null && first) " y nuevo aliado: ${TROOPS.getValue(nt).name}" else "", style = MaterialTheme.typography.labelLarge, color = Pal.Text)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { GameButton("¡Jugar!", { vm.playLevel(level) }, gold = true); GameButton("Volver", vm::campaign) }
        }
    }
}

// ---------- carta con el marco del kit ----------
private const val CARD_W = 128
private val CARD_H = (CARD_W * 484f / 332f).dp

/** Carta: retrato en la ventana, nombre en la placa y un dato en la placa de la moneda. */
@Composable
private fun FrameCard(name: String, value: String, modifier: Modifier = Modifier, selected: Boolean = false, onClick: (() -> Unit)? = null, art: @Composable () -> Unit) {
    val w = CARD_W.dp
    Box(modifier.size(w, CARD_H).graphicsLayer { val k = if (selected) 1.06f else 1f; scaleX = k; scaleY = k }
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)) {
        Image(painterResource(R.drawable.marco_carta), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
        Box(Modifier.offset(w * .17f, CARD_H * .18f).size(w * .67f, CARD_H * .42f), contentAlignment = Alignment.BottomCenter) { art() }
        Text(name, style = MaterialTheme.typography.labelLarge, color = Color(0xFF3A2400), textAlign = TextAlign.Center, maxLines = 1,
            modifier = Modifier.offset(w * .12f, CARD_H * .655f).width(w * .76f))
        Text(value, style = MaterialTheme.typography.labelMedium, color = Color(0xFF3A2400), textAlign = TextAlign.Center, maxLines = 1,
            modifier = Modifier.offset(w * .36f, CARD_H * .832f).width(w * .49f))
        if (selected) Box(Modifier.matchParentSize().border(3.dp, Color(0xFFFFE27A), RoundedCornerShape(10.dp)))
    }
}

// ---------- armería ----------
@Composable
private fun Armory(vm: GameViewModel, s: SaveView) = Page(vm, "Armería", s) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
        Michi(Modifier.size(48.dp), pose = 3, waving = false); HSpace(8.dp)
        Speech("Con las gemas que ganas en la campaña haces más fuertes a tus tropas y a tu castillo.")
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
        items(TROOP_ORDER + CASTILLO) { id ->
            val lv = s.arm[id] ?: 0; val isC = id == CASTILLO; val d = TROOPS[id]
            val lock = !isC && d!!.unlock > s.camp; val max = lv >= ARM_MAX; val cost = armCost(lv)
            val stat = when { isC -> "Vida ${500 + 100 * lv}"; id == MINERO -> "Oro +${10 * lv}%"; else -> "Fuerza +${12 * lv}%" }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FrameCard(if (lock) "???" else if (isC) "Castillo" else d!!.name, if (lock) "Nivel ${d!!.unlock}" else "Nv $lv/$ARM_MAX") {
                    if (isC) Image(painterResource(R.drawable.castillo_1), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                    else Portrait(id, Modifier.fillMaxSize(), locked = lock)
                }
                Text(if (lock) "Se desbloquea en el nivel ${d!!.unlock}" else stat, style = MaterialTheme.typography.labelMedium, color = Pal.Mute)
                when {
                    lock -> Icon(R.drawable.ic_candado, 26.dp)
                    max -> GameButton("Máximo", {}, enabled = false, small = true)
                    else -> GameButton("Mejorar $cost", { vm.upgrade(id) }, gold = true, small = true, enabled = s.gems >= cost, icon = R.drawable.ic_gema)
                }
            }
        }
    }
}

// ---------- bestiario: se descubre jugando ----------
@Composable
private fun Codex(vm: GameViewModel, s: SaveView) = Page(vm, "Bestiario", s) {
    val all: List<UnitDef> = TROOP_ORDER.map { TROOPS.getValue(it) } + ENEMIES.values.filter { !it.hide }
    fun known(d: UnitDef) = if (d.id in TROOPS) d.unlock <= s.camp else LEVELS.take(s.camp.coerceAtMost(12)).any { d.id in it.roster || d.id == it.boss }
    var sel by remember { mutableStateOf(all.first().id) }
    val d = all.first { it.id == sel }
    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        // detalle del elegido
        Column(Modifier.width(250.dp).fillMaxHeight().background(Color(0x99000000), RoundedCornerShape(12.dp)).border(2.dp, Pal.GoldDark, RoundedCornerShape(12.dp)).padding(12.dp)) {
            if (known(d)) {
                Text(d.name, style = MaterialTheme.typography.titleLarge, color = if (d.id in TROOPS) Pal.Gold else Pal.RedLight)
                Text(d.role, style = MaterialTheme.typography.labelLarge, color = Pal.Mute)
                Text(d.desc, style = MaterialTheme.typography.bodyMedium, color = Pal.Text, modifier = Modifier.padding(vertical = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Chip("Vida ${d.hp.toInt()}"); Chip(if (d.heal > 0) "Cura ${d.heal.toInt()}" else if (d.dmg > 0) "Daño ${d.dmg.toInt()}" else "Junta oro")
                }
            } else {
                Text("???", style = MaterialTheme.typography.titleLarge, color = Pal.Mute)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 10.dp)) {
                    Michi(Modifier.size(64.dp), pose = 4, waving = false); HSpace(8.dp)
                    Text(if (d.id in TROOPS) "Se une a tu ejército en el nivel ${d.unlock}." else "Aún no lo has visto. Sigue avanzando en la campaña.",
                        style = MaterialTheme.typography.bodyMedium, color = Pal.Text)
                }
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxHeight()) {
            items(all) { u ->
                val k = known(u)
                FrameCard(if (k) u.name else "?", if (!k) "?" else if (u.cost > 0) "${u.cost} oro" else u.role, selected = u.id == sel, onClick = { sel = u.id }) {
                    Portrait(u.id, Modifier.fillMaxSize(), locked = !k)
                    if (!k) Text("?", style = MaterialTheme.typography.displaySmall, color = Color.White)
                }
            }
        }
    }
}

@Composable private fun Chip(t: String) = Text(t, style = MaterialTheme.typography.labelMedium, color = Pal.Text,
    modifier = Modifier.background(Color(0x4DFFFFFF), RoundedCornerShape(4.dp)).padding(horizontal = 8.dp, vertical = 2.dp))

// ---------- tutorial: Michi explica con distintas caras ----------
private val TUTORIAL_POSE = listOf(1, 3, 2, 3, 5)

@Composable
private fun Tutorial(vm: GameViewModel, step: Int, thenPlay: Boolean) = Box(
    Modifier.fillMaxSize().background(Color(0xD9050A08)).clickable(remember { MutableInteractionSource() }, null) {}.padding(24.dp), contentAlignment = Alignment.Center,
) {
    GamePanel(Modifier.width(720.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Michi(Modifier.size(150.dp), pose = TUTORIAL_POSE.getOrElse(step) { 1 })
            Column(Modifier.weight(1f)) {
                Speech(TUTORIAL[step])
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 12.dp)) {
                    repeat(TUTORIAL.size) { Box(Modifier.size(22.dp, 5.dp).background(if (it <= step) Pal.Gold else Pal.Line, RoundedCornerShape(3.dp))) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val last = step == TUTORIAL.size - 1
                    GameButton(if (!last) "Siguiente" else if (thenPlay) "¡A jugar!" else "Entendido", { vm.tutorialNext() }, gold = true)
                    if (!last) GameButton("Saltar", { vm.tutorialNext(skip = true) })
                }
            }
        }
    }
}

// ---------- victoria ----------
@Composable
private fun LevelWin(vm: GameViewModel) = GamePanel {
    val r = vm.engine.run ?: return@GamePanel
    val l = r.level
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Michi(Modifier.size(120.dp), pose = 5)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) { repeat(3) { Icon(R.drawable.ic_estrella, if (it == 1) 40.dp else 30.dp) } }
            Title(if (l == 12) "¡Derrotaste al Rey Fin de Mes!" else "¡Nivel superado!")
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                Text("Ganaste ", color = Pal.Text, style = MaterialTheme.typography.titleMedium); GemIcon(20.dp); Text(" ${r.gemsWon}", color = Pal.Text, style = MaterialTheme.typography.titleMedium)
            }
            if (r.plus) Row(Modifier.padding(vertical = 6.dp).background(Brush.linearGradient(listOf(Pal.Plus1, Pal.Plus2)), RoundedCornerShape(10.dp)).border(2.dp, Pal.PlusLine, RoundedCornerShape(10.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(R.drawable.ic_corona, 30.dp); HSpace(8.dp)
                Column { Text("¡+1 día de Dinex Plus!", style = MaterialTheme.typography.titleMedium, color = Color(0xFFFFE27A))
                    Text("Se activa en tu cuenta de DINEX.", style = MaterialTheme.typography.labelMedium, color = Color.White) }
            }
            r.newTroop?.let { t ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                    Portrait(t, Modifier.size(40.dp, 46.dp)); HSpace(6.dp)
                    Text("Nuevo aliado: ${TROOPS.getValue(t).name}", style = MaterialTheme.typography.labelLarge, color = Pal.Gold)
                }
            }
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (l < 12) GameButton("Siguiente nivel", { vm.playLevel(l + 1) }, gold = true)
                GameButton("Armería", vm::armory); GameButton("Mapa", vm::quit)
            }
        }
    }
}
