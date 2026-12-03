package com.dinex.batalla.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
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

private val BATTLE_SCREENS = setOf(Screen.BATTLE, Screen.PAUSE, Screen.CURSE, Screen.DAILY_LOSE, Screen.DAILY_WIN, Screen.LEVEL_WIN, Screen.LEVEL_LOSE)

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
        BannerView(vm, Modifier.align(Alignment.TopCenter).padding(top = if (inBattle) 92.dp else 16.dp))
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
        HpBar("Castillo", h.baseFrac, Pal.Green, Modifier.weight(1f), false)
        Text(h.title, style = MaterialTheme.typography.titleSmall, color = Pal.Gold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(250.dp))
        GameButton("x${h.speed}", vm::toggleSpeed, small = true)
        GameButton("Pausa", vm::pause, small = true)
        HpBar("Torre", h.towerFrac, Pal.Red, Modifier.weight(1f), true)
    }
}

@Composable
private fun HpBar(label: String, frac: Float, color: Color, modifier: Modifier, reverse: Boolean) = Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    val bar: @Composable () -> Unit = {
        Box(Modifier.weight(1f).height(13.dp).background(Color(0xFF070D0A), RoundedCornerShape(3.dp)).border(1.5.dp, Color(0xFF3E5A4B), RoundedCornerShape(3.dp))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(frac).align(if (reverse) Alignment.CenterEnd else Alignment.CenterStart)
                .background(Brush.verticalGradient(listOf(color.copy(alpha = .85f), color)), RoundedCornerShape(3.dp)))
        }
    }
    val text: @Composable () -> Unit = { Text(label, style = MaterialTheme.typography.labelSmall, color = Pal.Mute) }
    if (reverse) { bar(); text() } else { text(); bar() }
}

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
        GameButton("Empezar ya", vm::skipPrep, gold = true, small = true)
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
            CoinIcon(18.dp); HSpace(5.dp); Text("${h?.coins ?: 0}", style = MaterialTheme.typography.headlineSmall, color = Pal.Gold)
        }
        Row(Modifier.weight(1f).fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            h?.troops?.forEach { t -> TroopCard(t, Modifier.weight(1f).fillMaxHeight()) { vm.buy(t.id) } }
        }
        for ((o, label) in listOf(Order.DEFEND to "Defender", Order.ADVANCE to "Avanzar", Order.RETREAT to "Replegar")) {
            val on = h?.order == o
            Box(Modifier.fillMaxHeight().width(70.dp).background(if (on) Brush.verticalGradient(listOf(Pal.GoldLight, Pal.Gold)) else Brush.verticalGradient(listOf(Color(0xFF2A4136), Color(0xFF1A2C24))), RoundedCornerShape(8.dp))
                .border(1.5.dp, if (on) Color(0xFF3A2A00) else Pal.Line, RoundedCornerShape(8.dp)).clickable { vm.order(o) }, contentAlignment = Alignment.Center) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = if (on) Color(0xFF2A1B00) else Pal.Mute)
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
            Row(verticalAlignment = Alignment.CenterVertically) { CoinIcon(10.dp); HSpace(3.dp); Text("${t.cost}", style = MaterialTheme.typography.labelSmall, color = if (t.affordable) Pal.Gold else Pal.Mute) }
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
            Michi(Modifier.size(34.dp), pose = 3, waving = false)
            Text(shown?.text ?: "", style = MaterialTheme.typography.labelLarge, color = Pal.Text)
        }
    }
}
