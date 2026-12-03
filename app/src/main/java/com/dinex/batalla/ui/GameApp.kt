package com.dinex.batalla.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.FilterQuality
import kotlin.math.roundToInt
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.alpha
import com.dinex.batalla.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dinex.batalla.game.Order
import com.dinex.batalla.render.drawScene
import kotlinx.coroutines.delay

private val BATTLE_SCREENS = setOf(Screen.BATTLE, Screen.PAUSE, Screen.LEVEL_WIN, Screen.LEVEL_LOSE)

@Composable
fun GameApp(vm: GameViewModel, onExit: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()

    // Bucle de juego sincronizado con la pantalla.
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) withFrameNanos { now ->
            val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(.05f)
            last = now; vm.tick(dt)
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { vm.pause() }
    BackHandler { if (!vm.back()) onExit() }

    Box(Modifier.fillMaxSize().background(Pal.Ink)) {
        val inBattle = ui.screen in BATTLE_SCREENS
        Column(Modifier.fillMaxSize()) {
            if (inBattle) TopBar(vm)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                SceneCanvas(vm)
                if (inBattle) BattleOverlay(vm)
            }
            if (inBattle) Controls(vm)
        }
        Screens(vm, ui)
        if (ui.screen == Screen.BATTLE) BannerView(vm, Modifier.align(Alignment.TopCenter).padding(top = 92.dp))
    }
}

@Composable
private fun SceneCanvas(vm: GameViewModel) {
    val frame by vm.frame.collectAsStateWithLifecycle()
    val density = LocalDensity.current.density
    Canvas(
        Modifier.fillMaxSize().clipToBounds()
            .pointerInput(Unit) { detectTapGestures { vm.tap(it.x, it.y, density) } }
            .pointerInput(Unit) { detectHorizontalDragGestures { change, dx -> change.consume(); vm.drag(dx) } }
    ) { drawScene(vm.engine, vm.cam, vm.bg, frame * 16.6f, density) }
}

@Composable
private fun TopBar(vm: GameViewModel) {
    val hud by vm.hud.collectAsStateWithLifecycle()
    val h = hud ?: return
    Row(
        Modifier.fillMaxWidth().height(40.dp).background(Brush.verticalGradient(listOf(Pal.Panel2, Pal.Panel))).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HpBar(CASTILLO_BAR, h.baseFrac, Modifier.weight(1f), false)
        Text(h.title, style = MaterialTheme.typography.titleSmall, color = Pal.Gold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(230.dp))
        Icon(R.drawable.ic_x2, 34.dp, Modifier.alpha(if (h.speed == 2) 1f else .55f).clickable(onClick = vm::toggleSpeed))
        Icon(R.drawable.ic_pausa, 34.dp, Modifier.clickable(onClick = vm::pause))
        HpBar(if (h.boss) JEFE_BAR else TORRE_BAR, h.towerFrac, Modifier.weight(1f), true)
    }
}

@Composable
private fun HpBar(bar: LifeBar, frac: Float, modifier: Modifier, mirror: Boolean) {
    val img = ImageBitmap.imageResource(bar.id)
    val f by animateFloatAsState(frac, tween(250), label = "vida")
    Canvas(modifier.height(40.dp)) {
        val k = size.height / img.height
        // 3 tramos: el emblema y la punta no se deforman; solo se estira el medio de la barra
        val a = bar.x0; val b = img.width - 60
        val left = a * k; val right = (img.width - b) * k; val mid = size.width - left - right
        fun sx(x: Int) = when { x <= a -> x * k; x >= b -> size.width - (img.width - x) * k; else -> left + (x - a).toFloat() / (b - a) * mid }
        fun piece(s0: Int, s1: Int) = drawImage(img, IntOffset(s0, 0), IntSize(s1 - s0, img.height),
            IntOffset(sx(s0).roundToInt(), 0), IntSize((sx(s1) - sx(s0)).roundToInt(), size.height.roundToInt()), filterQuality = FilterQuality.Medium)
        withTransform({ if (mirror) scale(-1f, 1f) }) {
            piece(0, a); piece(a, b); piece(b, img.width)
            // el hueco de la ilustración se vacía y se llena según la vida
            val x0 = sx(bar.x0); val x1 = sx(bar.x1); val y0 = bar.y0 * k; val y1 = bar.y1 * k; val r = CornerRadius(6 * k)
            drawRoundRect(Color(0xFF3C2816), Offset(x0, y0), Size(x1 - x0, y1 - y0), r)
            val w = (x1 - x0) * f
            if (w > 1) {
                drawRoundRect(Brush.verticalGradient(bar.colors, y0, y1), Offset(x0, y0), Size(w, y1 - y0), r)
                drawRoundRect(Color.White.copy(alpha = .3f), Offset(x0 + 4 * k, y0 + 3 * k), Size((w - 8 * k).coerceAtLeast(0f), (y1 - y0) * .22f), r)
            }
        }
    }
}

/** Ilustración de una barra de vida y su hueco de relleno (en píxeles de la imagen). */
private class LifeBar(val id: Int, val x0: Int, val x1: Int, val y0: Int, val y1: Int, val colors: List<Color>)

private val CASTILLO_BAR = LifeBar(R.drawable.vida_castillo, 113, 428, 37, 88, listOf(Color(0xFF8BEA5E), Color(0xFF2DB51A), Color(0xFF1C8A10)))
private val TORRE_BAR = LifeBar(R.drawable.vida_torre, 115, 437, 37, 88, listOf(Color(0xFFFF8A70), Color(0xFFE52220), Color(0xFFA81212)))
private val JEFE_BAR = LifeBar(R.drawable.vida_jefe, 113, 442, 33, 84, listOf(Color(0xFFE79BFF), Color(0xFFA318D6), Color(0xFF6E0E9E)))

@Composable
private fun BoxScope.BattleOverlay(vm: GameViewModel) {
    val hud by vm.hud.collectAsStateWithLifecycle()
    val h = hud ?: return
    Row(Modifier.align(Alignment.BottomStart).padding(10.dp).background(Color(0xD90B1410), RoundedCornerShape(6.dp)).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Golpe", style = MaterialTheme.typography.labelSmall, color = Pal.Mute)
        Box(Modifier.width(46.dp).height(6.dp).background(Color(0xFF070D0A), RoundedCornerShape(3.dp))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(h.strikeFrac.coerceIn(0f, 1f)).background(Pal.Gold, RoundedCornerShape(3.dp)))
        }
    }
    if (h.prep > 0) Row(Modifier.align(Alignment.BottomEnd).padding(10.dp).background(Color(0xE60B1410), RoundedCornerShape(8.dp)).padding(start = 14.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Prepárate", style = MaterialTheme.typography.labelLarge, color = Pal.Text)
        Text("${h.prep}", style = MaterialTheme.typography.headlineSmall, color = Pal.Gold)
        GameButton("Empezar ya", vm::skipPrep, orange = true, small = true)
    }
}

@Composable
private fun Controls(vm: GameViewModel) {
    val hud by vm.hud.collectAsStateWithLifecycle()
    val h = hud
    Row(
        Modifier.fillMaxWidth().height(72.dp).background(Brush.verticalGradient(listOf(Pal.Panel2, Pal.Panel))).padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(Modifier.fillMaxHeight().width(80.dp).background(Pal.Ink, RoundedCornerShape(8.dp)).border(1.5.dp, Pal.GoldDark, RoundedCornerShape(8.dp)),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            CoinIcon(26.dp); HSpace(4.dp); Text("${h?.coins ?: 0}", style = MaterialTheme.typography.headlineSmall, color = Pal.Gold)
        }
        Row(Modifier.weight(1f).fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            h?.troops?.forEach { t -> TroopCard(t, Modifier.weight(1f).fillMaxHeight()) { vm.buy(t.id) } }
        }
        for ((o, label, ic) in listOf(Triple(Order.DEFEND, "Defender", R.drawable.ic_defender), Triple(Order.ADVANCE, "Avanzar", R.drawable.ic_avanzar), Triple(Order.RETREAT, "Replegar", R.drawable.ic_replegar))) {
            val on = h?.order == o
            Box(Modifier.fillMaxHeight().width(70.dp).background(if (on) Brush.verticalGradient(listOf(Pal.GoldLight, Pal.Gold)) else Brush.verticalGradient(listOf(Color(0xFF2A4136), Color(0xFF1A2C24))), RoundedCornerShape(8.dp))
                .border(1.5.dp, if (on) Color(0xFF3A2A00) else Pal.Line, RoundedCornerShape(8.dp)).clickable { vm.order(o) }, contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(ic, 30.dp)
                    Text(label, style = MaterialTheme.typography.labelSmall, color = if (on) Color(0xFF2A1B00) else Pal.Mute)
                }
            }
        }
    }
}

@Composable
private fun TroopCard(t: TroopButton, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Box(modifier.background(Brush.verticalGradient(listOf(Color(0xFF2A4136), Color(0xFF1A2C24))), shape).border(1.5.dp, if (t.affordable) Pal.GoldDark else Pal.Line, shape).clickable(onClick = onClick)) {
        Column(Modifier.fillMaxSize().padding(vertical = 3.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
            Text(t.name, style = MaterialTheme.typography.labelSmall, color = Pal.Text, maxLines = 1)
            Portrait(t.id, Modifier.size(24.dp, 24.dp))
            Row(verticalAlignment = Alignment.CenterVertically) { CoinIcon(12.dp); HSpace(3.dp); Text("${t.cost}", style = MaterialTheme.typography.labelSmall, color = if (t.affordable) Pal.Gold else Pal.Mute) }
        }
        if (t.cooldown > 0) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(t.cooldown).background(Color(0x8C000000)))
        if (!t.affordable) Box(Modifier.matchParentSize().background(Color(0x66000000), shape))
    }
}

@Composable
private fun BannerView(vm: GameViewModel, modifier: Modifier) {
    val b by vm.banner.collectAsStateWithLifecycle()
    var shown by remember { mutableStateOf<Banner?>(null) }
    LaunchedEffect(b) { if (b != null) { shown = b; delay(2600); if (shown == b) shown = null } }
    AnimatedVisibility(shown != null, modifier, enter = fadeIn() + slideInVertically { -it }, exit = fadeOut()) {
        Row(Modifier.background(Color(0xE60B1410), RoundedCornerShape(8.dp)).border(1.5.dp, Pal.GoldDark, RoundedCornerShape(8.dp)).padding(end = 14.dp, top = 4.dp, bottom = 4.dp, start = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val t = shown?.text ?: ""
            Michi(Modifier.size(40.dp), pose = when { "vencido" in t -> 5; "Llegó" in t || "congel" in t || "Fase" in t -> 4; else -> 3 }, waving = false)
            Text(t, style = MaterialTheme.typography.labelLarge, color = Pal.Text)
        }
    }
}
