package com.dinex.batalla.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dinex.batalla.game.ARM_MAX
import com.dinex.batalla.game.CASTILLO
import com.dinex.batalla.game.DAILY_INTRO
import com.dinex.batalla.game.ENEMIES
import com.dinex.batalla.game.ERAS
import com.dinex.batalla.game.LEVELS
import com.dinex.batalla.game.MAX_TRIES
import com.dinex.batalla.game.MINERO
import com.dinex.batalla.game.TROOPS
import com.dinex.batalla.game.TROOP_ORDER
import com.dinex.batalla.game.TUTORIAL
import com.dinex.batalla.game.UnitDef
import com.dinex.batalla.game.armCost
import com.dinex.batalla.render.THEMES
import kotlinx.coroutines.delay

@Composable
fun Screens(vm: GameViewModel, ui: UiState) {
    when (ui.screen) {
        Screen.INTRO -> Intro(vm)
        Screen.MENU -> Menu(vm, ui.save)
        Screen.CAMPAIGN -> Campaign(vm, ui.save)
        Screen.LEVEL -> Dim(center = true) { LevelPanel(vm, ui.level, ui.save) }
        Screen.ARMORY -> Armory(vm, ui.save)
        Screen.CODEX -> Codex(vm, ui.save)
        Screen.TUTORIAL -> Tutorial(vm, ui.tutorialStep, ui.tutorialThen != null)
        Screen.CURSE -> Dim { CursePick(vm) }
        Screen.PAUSE -> Dim(center = true) { GamePanel { Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Title("Pausa"); Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { GameButton("Seguir jugando", vm::resume, gold = true); GameButton("Abandonar", vm::quit) }
        } } }
        Screen.DAILY_LOSE -> Dim(center = true) { DailyLose(vm, ui.save) }
        Screen.DAILY_WIN -> Dim(center = true) { DailyWin(vm, ui.save) }
        Screen.LEVEL_WIN -> Dim(center = true) { LevelWin(vm) }
        Screen.LEVEL_LOSE -> Dim(center = true) { GamePanel { Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Title("El Castillo cayó")
            Body("Mejora tus tropas en la Armería o cambia tu estrategia y vuelve a intentarlo.")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GameButton("Reintentar", { vm.playLevel(vm.engine.run?.level ?: 1) }, gold = true); GameButton("Armería", vm::armory); GameButton("Menú", vm::quit)
            }
        } } }
        Screen.BATTLE -> Unit
    }
}

// ---------- piezas comunes ----------
@Composable private fun Title(t: String) = Text(t, style = MaterialTheme.typography.headlineSmall, color = Pal.Gold, textAlign = TextAlign.Center)
@Composable private fun Body(t: String, color: Color = Pal.Mute) = Text(t, style = MaterialTheme.typography.bodyMedium, color = color, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 6.dp))

@Composable
private fun Dim(center: Boolean = false, content: @Composable () -> Unit) = Box(
    Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xE60B1410), Color(0xF7050A08)))).clickable(remember { MutableInteractionSource() }, null) {}
        .padding(horizontal = 18.dp, vertical = 12.dp),
    contentAlignment = if (center) Alignment.Center else Alignment.TopStart,
) { content() }

@Composable
private fun Page(vm: GameViewModel, title: String, gems: Int, content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xEE0B1410), Color(0xF7050A08)))).clickable(remember { MutableInteractionSource() }, null) {}
        .padding(horizontal = 18.dp, vertical = 10.dp),
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        GameButton("‹ Volver", vm::menu, small = true)
        Text(title, style = MaterialTheme.typography.headlineSmall, color = Pal.Gold, modifier = Modifier.weight(1f))
        GemPill(gems)
    }
    content()
}

@Composable
private fun Logo(center: Boolean = false) {
    Column(horizontalAlignment = if (center) Alignment.CenterHorizontally else Alignment.Start) {
        Box {
            val style = MaterialTheme.typography.displaySmall.copy(fontSize = 58.sp, letterSpacing = (-1).sp)
            Text("Batalla", style = style, color = Pal.Brown, modifier = Modifier.offset(y = 5.dp))
            Text("Batalla", style = style, color = Color(0xFF2A1B00), modifier = Modifier.offset(x = 2.dp, y = 2.dp))
            Text("Batalla", style = style, color = Color(0xFFFFD75A))
        }
        Text("de la Quincena", style = MaterialTheme.typography.titleMedium, color = Color.White,
            modifier = Modifier.background(Brush.verticalGradient(listOf(Color(0xFFD8434F), Color(0xFFA82835)))).padding(horizontal = 14.dp, vertical = 3.dp))
    }
}

// ---------- intro animada ----------
@Composable
private fun Intro(vm: GameViewModel) {
    val run = remember { Animatable(-1f) }; val drop = remember { Animatable(0f) }; val tag = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        run.animateTo(0f, spring(dampingRatio = .55f, stiffness = Spring.StiffnessLow))
        drop.animateTo(1f, spring(dampingRatio = .5f, stiffness = Spring.StiffnessMediumLow))
        tag.animateTo(1f, tween(500)); delay(1100); vm.introDone()
    }
    Column(
        Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFF24402F), Pal.Ink))).clickable(remember { MutableInteractionSource() }, null) { vm.introDone() },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Michi(Modifier.size(140.dp).graphicsLayer { translationX = run.value * size.width * 4; rotationZ = run.value * 14 })
        Box(Modifier.graphicsLayer { alpha = drop.value; translationY = (1 - drop.value) * -120f; scaleX = 1.3f - .3f * drop.value; scaleY = scaleX }) { Logo(center = true) }
        Text("Defiende tu oro. Derrota al derroche.", style = MaterialTheme.typography.titleMedium, color = Pal.Mute, modifier = Modifier.padding(top = 10.dp).alpha(tag.value))
        Text("Toca para continuar", style = MaterialTheme.typography.labelSmall, color = Pal.Mute, modifier = Modifier.padding(top = 18.dp).alpha(tag.value * .7f))
    }
}

// ---------- menú principal ----------
@Composable
private fun Menu(vm: GameViewModel, s: SaveView) {
    val pulse = rememberInfiniteTransition(label = "menu").animateFloat(1f, 1.04f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "pulso")
    val say = when { s.won -> "¡Ya ganaste tu Plus de hoy! Mañana el reto será más duro."; s.triesLeft > 0 -> "¡Te reto a ganar el Plus de hoy!"; else -> "Vuelve mañana por más intentos." }
    Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0x330B1410), Color(0xD9050A08)))).padding(horizontal = 18.dp, vertical = 12.dp)) {
        GemPill(s.gems, Modifier.align(Alignment.TopEnd))
        Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) { Michi(Modifier.size(150.dp)); Speech(say, Modifier.width(180.dp)) }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Logo()
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    GameButton("Campaña", vm::campaign, gold = true, sub = if (s.camp > 12) "Completada" else "Nivel ${minOf(12, s.camp)} de 12",
                        modifier = Modifier.graphicsLayer { scaleX = pulse.value; scaleY = pulse.value })
                    PlusCard(s, vm::playDaily)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GameButton("Armería", vm::armory); GameButton("Bestiario", vm::codex); GameButton("Cómo se juega", vm::tutorial)
                }
            }
        }
        Row(Modifier.align(Alignment.BottomEnd), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Pruebas:", style = MaterialTheme.typography.labelSmall, color = Pal.Mute)
            GameButton("Reto ronda 10", vm::devDaily10, small = true); GameButton("+200 gemas", vm::devGems, small = true)
            GameButton("Abrir niveles", vm::devUnlock, small = true); GameButton("Reiniciar", vm::devReset, small = true)
        }
    }
}

@Composable
private fun PlusCard(s: SaveView, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Column(
        Modifier.width(330.dp).background(Brush.linearGradient(listOf(Pal.Plus1, Color(0xFF4B2D8A), Pal.Plus2)), shape).border(2.dp, Pal.PlusLine, shape)
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp).alpha(if (s.triesLeft > 0 && !s.won) 1f else .7f),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Reto diario", style = MaterialTheme.typography.titleMedium, color = Color.White, modifier = Modifier.weight(1f))
            Text("PLUS", style = MaterialTheme.typography.labelSmall, color = Color(0xFF2A1B00), modifier = Modifier.background(Pal.Gold, RoundedCornerShape(4.dp)).padding(horizontal = 8.dp, vertical = 2.dp))
        }
        Text(buildAnnotatedString {
            append("Vence al Rey Fin de Mes en 10 rondas y gana ")
            withStyle(SpanStyle(color = Color(0xFFFFE27A), fontWeight = FontWeight.ExtraBold)) { append("24 h de Dinex Plus gratis") }
            append(". Solo los mejores estrategas lo logran. ¿Eres uno?")
        }, style = MaterialTheme.typography.bodySmall, color = Color(0xFFE7DEFF))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(top = 4.dp)) {
            repeat(MAX_TRIES) { Dot(if (it < s.triesLeft) Pal.Gold else Color(0x55000000)) }
            Text(if (s.triesLeft > 0) "Intentos de hoy. Se renuevan a medianoche." else "Sin intentos hasta medianoche.", style = MaterialTheme.typography.labelSmall, color = Pal.PlusLine)
        }
    }
}

// ---------- campaña como línea de tiempo ----------
@Composable
private fun Campaign(vm: GameViewModel, s: SaveView) = Page(vm, "Campaña", s.gems) {
    val scroll = rememberScrollState()
    LaunchedEffect(Unit) { scroll.scrollTo(((minOf(12, s.camp) - 1) / 3) * 900) }
    Row(Modifier.fillMaxWidth().horizontalScroll(scroll).border(2.dp, Pal.GoldDark, RoundedCornerShape(12.dp))) {
        ERAS.forEachIndexed { e, era ->
            val t = THEMES[e]
            Column(Modifier.width(520.dp).background(Brush.verticalGradient(0f to t.sky[1], .45f to t.sky[3], .46f to t.g[1], 1f to t.g[2])).padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text("Era ${e + 1}", style = MaterialTheme.typography.labelSmall, color = Color.White)
                Text(era, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Box(Modifier.fillMaxWidth().padding(top = 36.dp)) {
                    Box(Modifier.fillMaxWidth().padding(top = 24.dp).height(6.dp).background(Brush.horizontalGradient(listOf(Pal.GoldLight, Pal.Gold, Pal.GoldLight))))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        for (k in 1..3) LevelNode(e * 3 + k, s, vm)
                    }
                }
            }
        }
    }
}

@Composable
private fun LevelNode(level: Int, s: SaveView, vm: GameViewModel) {
    val lv = LEVELS[level - 1]; val done = level in s.stars; val lock = level > s.camp; val next = level == s.camp
    val unlocks = if (level == 1) listOf(MINERO, "espadachin", "escudero") else TROOP_ORDER.filter { TROOPS.getValue(it).unlock == level }
    Column(Modifier.width(150.dp).clickable(enabled = !lock) { vm.openLevel(level) }.alpha(if (lock) .5f else 1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            val fill = when { next -> Brush.verticalGradient(listOf(Color(0xFFFFE27A), Pal.Gold)); lv.boss != null -> Brush.verticalGradient(listOf(Color(0xFFF0747F), Color(0xFF8E2733)))
                done -> Brush.verticalGradient(listOf(Pal.GoldLight, Color(0xFFC08A1C))); else -> Brush.verticalGradient(listOf(Pal.Ink, Pal.Ink)) }
            Box(Modifier.size(52.dp).background(fill, CircleShape).border(3.dp, Pal.Ink, CircleShape), contentAlignment = Alignment.Center) {
                Text(if (lock) "🔒" else "$level", style = MaterialTheme.typography.headlineSmall, color = if (done || next) Color(0xFF2A1B00) else Color.White)
            }
            if (next) Michi(Modifier.size(42.dp).offset(y = (-46).dp), waving = true)
            if (lv.boss != null) Text("Jefe", style = MaterialTheme.typography.labelSmall, color = Color.White,
                modifier = Modifier.offset(x = 30.dp, y = (-26).dp).background(Pal.Red, RoundedCornerShape(4.dp)).padding(horizontal = 6.dp))
        }
        Text(lv.name, style = MaterialTheme.typography.bodySmall, color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
        if (unlocks.isNotEmpty()) Row(Modifier.padding(top = 3.dp).background(Color(0xE00B1410), RoundedCornerShape(6.dp)).padding(end = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            unlocks.forEach { Portrait(it, Modifier.size(24.dp, 28.dp)) }
            Text(if (level == 1) "Empiezas" else "Nuevo: ${TROOPS.getValue(unlocks[0]).name}", style = MaterialTheme.typography.labelSmall, color = Pal.Gold)
        }
    }
}

@Composable
private fun LevelPanel(vm: GameViewModel, level: Int, s: SaveView) = GamePanel {
    val lv = LEVELS[level - 1]
    val foes = (listOfNotNull(lv.boss) + lv.roster).distinct()
    val nt = TROOP_ORDER.firstOrNull { TROOPS.getValue(it).unlock == level + 1 }
    val first = level !in s.stars
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Title("Nivel $level: ${lv.name}")
        Body("Enemigos de este nivel")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { foes.forEach { Portrait(it, Modifier.size(46.dp, 52.dp).background(Color(0x40000000), RoundedCornerShape(8.dp))) } }
        Row(Modifier.padding(vertical = 10.dp).background(Color(0x4D000000), RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Premio ", style = MaterialTheme.typography.labelLarge, color = Pal.Text); GemIcon(); HSpace(4.dp)
            Text("${if (first) 10 + 4 * level else 4}" + if (nt != null && first) " y nuevo aliado: ${TROOPS.getValue(nt).name}" else "", style = MaterialTheme.typography.labelLarge, color = Pal.Text)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { GameButton("Jugar", { vm.playLevel(level) }, gold = true); GameButton("Volver", vm::campaign) }
    }
}

// ---------- armería ----------
@Composable
private fun Armory(vm: GameViewModel, s: SaveView) = Page(vm, "Armería", s.gems) {
    LazyVerticalGrid(GridCells.Fixed(4), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
        items(TROOP_ORDER + CASTILLO) { id ->
            val lv = s.arm[id] ?: 0; val isC = id == CASTILLO; val d = TROOPS[id]
            val lock = !isC && d!!.unlock > s.camp; val max = lv >= ARM_MAX; val cost = armCost(lv)
            val stat = when { isC -> "Vida ${500 + 100 * lv}" + if (max) "" else " → ${600 + 100 * lv}"
                id == MINERO -> "Oro por viaje +${10 * lv}%" + if (max) "" else " → +${10 * lv + 10}%"
                else -> "Vida y daño +${12 * lv}%" + if (max) "" else " → +${12 * lv + 12}%" }
            Card(lock) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isC) Portrait(id, Modifier.size(52.dp, 58.dp)); HSpace(8.dp)
                    Column {
                        Text(if (isC) "Castillo Dorado" else d!!.name, style = MaterialTheme.typography.titleMedium, color = Pal.Text)
                        Text("Nivel $lv de $ARM_MAX", style = MaterialTheme.typography.labelSmall, color = Pal.Gold)
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(top = 4.dp)) {
                            repeat(ARM_MAX) { Box(Modifier.size(12.dp, 6.dp).background(if (it < lv) Pal.Gold else Pal.Ink, RoundedCornerShape(2.dp))) }
                        }
                    }
                }
                Text(stat, style = MaterialTheme.typography.bodySmall, color = Pal.Mute, modifier = Modifier.padding(vertical = 6.dp))
                when {
                    lock -> GameButton("Se desbloquea en el nivel ${d!!.unlock}", {}, enabled = false, small = true, modifier = Modifier.fillMaxWidth())
                    max -> GameButton("Nivel máximo", {}, enabled = false, small = true, modifier = Modifier.fillMaxWidth())
                    else -> GameButton("Mejorar · $cost gemas", { vm.upgrade(id) }, gold = true, small = true, enabled = s.gems >= cost, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
    Text("Las mejoras se usan en la Campaña. En el Reto diario todos juegan con las mismas tropas.", style = MaterialTheme.typography.bodySmall, color = Pal.Mute,
        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
}

@Composable
private fun Card(dim: Boolean = false, content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.background(Brush.verticalGradient(listOf(Pal.Card, Color(0xFF15251E))), RoundedCornerShape(10.dp))
        .border(2.dp, if (dim) Pal.Line else Pal.GoldDark, RoundedCornerShape(10.dp)).padding(10.dp), content = content,
)

// ---------- bestiario ----------
@Composable
private fun Codex(vm: GameViewModel, s: SaveView) = Page(vm, "Bestiario", s.gems) {
    val entries: List<Pair<String?, UnitDef?>> = listOf<Pair<String?, UnitDef?>>("Tus aliados" to null) + TROOP_ORDER.map { null to TROOPS.getValue(it) } +
        listOf<Pair<String?, UnitDef?>>("La Horda del Derroche" to null) + ENEMIES.values.filter { !it.hide }.map { null to it }
    LazyVerticalGrid(GridCells.Fixed(4), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        entries.forEach { (header, d) ->
            if (header != null) item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(4) }) {
                Text(header, style = MaterialTheme.typography.titleSmall, color = Pal.Mute)
            } else if (d != null) item {
                Card {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Portrait(d.id, Modifier.size(52.dp, 58.dp)); HSpace(8.dp)
                        Column { Text(d.name, style = MaterialTheme.typography.titleMedium, color = Pal.Text); Text(d.role, style = MaterialTheme.typography.labelSmall, color = Pal.Gold) }
                    }
                    Text(d.desc, style = MaterialTheme.typography.bodySmall, color = Pal.Mute, modifier = Modifier.padding(vertical = 4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Chip("Vida ${d.hp.toInt()}"); Chip(if (d.heal > 0) "Cura ${d.heal.toInt()}" else if (d.dmg > 0) "Daño ${d.dmg.toInt()}" else "Recolecta oro")
                        if (d.cost > 0) Chip("${d.cost} oro")
                        if (d.unlock > s.camp) Chip("Nivel ${d.unlock}")
                    }
                }
            }
        }
    }
}

@Composable private fun Chip(t: String) = Text(t, style = MaterialTheme.typography.labelSmall, color = Pal.Text,
    modifier = Modifier.background(Color(0x4D000000), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 1.dp))

// ---------- tutorial ----------
@Composable
private fun Tutorial(vm: GameViewModel, step: Int, thenPlay: Boolean) = Box(
    Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xEE0B1410), Color(0xF7050A08)))).padding(24.dp), contentAlignment = Alignment.Center,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.width(700.dp)) {
        Michi(Modifier.size(150.dp))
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

// ---------- reto diario ----------
@Composable
private fun CursePick(vm: GameViewModel) {
    val r = vm.engine.run ?: return
    val round = r.round.toInt(); val intro = DAILY_INTRO[round]
    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Title((if (r.picks.isNotEmpty() && !r.test) "¡Ronda superada! " else "") + "Elige una dificultad")
                Text("Viene la ronda $round de 10. Mientras más dura, más gemas ganas.", style = MaterialTheme.typography.bodyMedium, color = Pal.Mute)
            }
            if (intro != null) Row(Modifier.weight(1.1f).background(Color(0x24C8434F), RoundedCornerShape(10.dp)).border(1.5.dp, Color(0x99C8434F), RoundedCornerShape(10.dp)).padding(6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Portrait(intro, Modifier.size(48.dp, 54.dp)); HSpace(8.dp)
                Column { Text("Nuevo: ${ENEMIES.getValue(intro).name}", style = MaterialTheme.typography.titleSmall, color = Pal.RedLight)
                    Text(ENEMIES.getValue(intro).desc, style = MaterialTheme.typography.bodySmall, color = Pal.Text) }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            r.choices.forEachIndexed { i, c ->
                Column(Modifier.weight(1f).background(Brush.verticalGradient(listOf(Color(0xFF3A1F26), Color(0xFF22131A))), RoundedCornerShape(10.dp))
                    .border(2.dp, Color(0xFF8E2733), RoundedCornerShape(10.dp)).clickable { vm.pickCurse(i) }) {
                    Row(Modifier.fillMaxWidth().background(Color(0xFF8E2733)).padding(horizontal = 12.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Dificultad " + "▲".repeat(c.w), style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.weight(1f))
                        GemIcon(11.dp); HSpace(4.dp); Text("${3 + 2 * c.w}", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                    Column(Modifier.padding(12.dp)) {
                        Text(c.name, style = MaterialTheme.typography.titleMedium, color = Pal.Text)
                        Text(c.desc, style = MaterialTheme.typography.bodySmall, color = Color(0xFFE4C6CB), modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Michi(Modifier.size(52.dp), waving = false); Speech(r.tip, Modifier.weight(1f)); GameButton("Abandonar", vm::quit, small = true)
        }
    }
}

@Composable
private fun DailyLose(vm: GameViewModel, s: SaveView) = GamePanel {
    val r = vm.engine.run ?: return@GamePanel
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Title("El Castillo cayó")
        Body("Llegaste a la ronda ${r.round.toInt()} de 10. " + if (r.test) "Era una partida de prueba." else "Te quedan ${s.triesLeft} de $MAX_TRIES intentos hoy.")
        if (r.gemsRun > 0) Row(verticalAlignment = Alignment.CenterVertically) { Text("Ganaste ", color = Pal.Text, style = MaterialTheme.typography.labelLarge); GemIcon(); Text(" ${r.gemsRun}", color = Pal.Text, style = MaterialTheme.typography.labelLarge) }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (r.test) GameButton("Intentar otra vez", vm::devDaily10, gold = true) else if (s.triesLeft > 0) GameButton("Intentar otra vez", vm::playDaily, gold = true)
            GameButton("Volver al inicio", vm::quit)
        }
    }
}

@Composable
private fun DailyWin(vm: GameViewModel, s: SaveView) = GamePanel {
    val r = vm.engine.run ?: return@GamePanel
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Michi(Modifier.size(86.dp))
        Title("¡Venciste al Rey Fin de Mes!")
        if (r.prize) {
            Column(Modifier.padding(vertical = 10.dp).background(Brush.linearGradient(listOf(Color(0xFF4B2D8A), Pal.Plus2)), RoundedCornerShape(10.dp)).border(2.dp, Pal.PlusLine, RoundedCornerShape(10.dp)).padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Ganaste 24 h de Dinex Plus", style = MaterialTheme.typography.headlineSmall, color = Color(0xFFFFE27A))
                Text("En el prototipo el premio es simulado.", style = MaterialTheme.typography.bodySmall, color = Color.White)
            }
            Body("Mañana tu Amenaza sube a ${s.threat}: los gastos llegarán más fuertes.")
        } else Body(if (r.test) "Era una partida de prueba, así que no hay premio." else "Ya habías ganado el premio de hoy.")
        GameButton("Volver al inicio", vm::quit, gold = true)
    }
}

@Composable
private fun LevelWin(vm: GameViewModel) = GamePanel {
    val r = vm.engine.run ?: return@GamePanel
    val l = r.level
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Title(if (l == 12) "¡Derrotaste al Rey Fin de Mes!" else "¡Nivel superado!")
        Body(if (l == 12) "Completaste la campaña. Ahora ve por el Reto diario." else "${LEVELS[l - 1].name} quedó atrás.")
        Row(verticalAlignment = Alignment.CenterVertically) { Text("Ganaste ", color = Pal.Text, style = MaterialTheme.typography.labelLarge); GemIcon(); Text(" ${r.gemsWon}", color = Pal.Text, style = MaterialTheme.typography.labelLarge) }
        r.newTroop?.let { t ->
            Portrait(t, Modifier.padding(top = 8.dp).size(46.dp, 52.dp).background(Color(0x40000000), RoundedCornerShape(8.dp)))
            Body("Nuevo aliado: ${TROOPS.getValue(t).name}. ${TROOPS.getValue(t).desc}", Pal.Gold)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (l < 12) GameButton("Siguiente nivel", { vm.playLevel(l + 1) }, gold = true)
            GameButton("Armería", vm::armory); GameButton("Menú", vm::quit)
        }
    }
}
