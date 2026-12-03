package com.dinex.batalla.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dinex.batalla.data.SaveRepository
import com.dinex.batalla.game.Engine
import com.dinex.batalla.game.Mode
import com.dinex.batalla.game.Order
import com.dinex.batalla.game.Phase
import com.dinex.batalla.game.SaveData
import com.dinex.batalla.game.TROOPS
import com.dinex.batalla.game.World
import com.dinex.batalla.render.Backdrop
import com.dinex.batalla.render.Camera
import com.dinex.batalla.render.MM_H
import com.dinex.batalla.render.MM_W
import com.dinex.batalla.render.MM_Y
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.sin

enum class Screen { INTRO, MENU, CAMPAIGN, LEVEL, ARMORY, CODEX, TUTORIAL, CURSE, BATTLE, PAUSE, DAILY_LOSE, DAILY_WIN, LEVEL_WIN, LEVEL_LOSE }

/** Copia inmutable del progreso para que las pantallas se redibujen cuando cambia. */
data class SaveView(
    val gems: Int = 0, val camp: Int = 1, val stars: Set<Int> = emptySet(), val arm: Map<String, Int> = emptyMap(),
    val triesLeft: Int = 3, val won: Boolean = false, val threat: Int = 0, val best: Int = 0,
)

data class UiState(
    val loaded: Boolean = false,
    val screen: Screen = Screen.INTRO,
    val level: Int = 1,
    val tutorialStep: Int = 0,
    val tutorialThen: Int? = null,
    val save: SaveView = SaveView(),
)

data class TroopButton(val id: String, val name: String, val cost: Int, val affordable: Boolean, val cooldown: Float)

/** Datos de la barra de batalla. Se emite solo cuando algo cambia (StateFlow compara por igualdad). */
data class Hud(
    val title: String, val baseFrac: Float, val towerFrac: Float, val coins: Int, val prep: Int, val strikeFrac: Float,
    val order: Order, val troops: List<TroopButton>, val speed: Int,
)

data class Banner(val text: String, val id: Long)

/**
 * Une el motor del juego, el guardado y las pantallas.
 * La UI solo observa [ui], [hud], [banner] y [frame], y llama a las acciones públicas.
 */
class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = SaveRepository(app)
    var engine = Engine(SaveData()); private set
    val cam = Camera()
    val bg = Backdrop()

    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui.asStateFlow()
    private val _hud = MutableStateFlow<Hud?>(null)
    val hud: StateFlow<Hud?> = _hud.asStateFlow()
    private val _banner = MutableStateFlow<Banner?>(null)
    val banner: StateFlow<Banner?> = _banner.asStateFlow()
    private val _frame = MutableStateFlow(0L)
    /** Cambia en cada cuadro: el lienzo lo lee para redibujarse. */
    val frame: StateFlow<Long> = _frame.asStateFlow()

    private var speed = 1
    private var clock = 0f

    init {
        viewModelScope.launch {
            val save = repo.load()
            engine = Engine(save).also { e ->
                e.onBanner = { _banner.value = Banner(it, System.nanoTime()) }
                e.onSave = ::persist
            }
            engine.startDemo()
            _ui.update { it.copy(loaded = true, save = view()) }
        }
    }

    private fun view(s: SaveData = engine.save) =
        SaveView(s.gems, s.camp, s.stars.toSet(), s.arm.toMap(), s.triesLeft, s.won, s.threat, s.best)

    private fun persist() {
        val s = engine.save
        val copy = s.copy(arm = s.arm.toMutableMap(), stars = s.stars.toMutableSet())
        _ui.update { it.copy(save = view(copy)) }
        viewModelScope.launch { repo.store(copy) }
    }

    private fun go(screen: Screen) = _ui.update { it.copy(screen = screen) }

    // ---------- bucle de juego ----------
    fun tick(dt: Float) {
        if (!_ui.value.loaded) return
        clock += dt
        val r = engine.run
        val screen = _ui.value.screen
        if (r != null && r.phase == Phase.BATTLE && screen != Screen.PAUSE) {
            repeat(if (r.demo) 1 else speed) { engine.update(dt) }
            engine.demoBot()
        }
        if (engine.run?.demo == true) { cam.x = (World.W - cam.viewW) * (.5f + .5f * sin(clock * .09f)); cam.clamp() }
        syncPhase()
        _hud.value = buildHud()
        _frame.value++
    }

    private fun syncPhase() {
        val r = engine.run ?: return
        if (r.demo) return
        val want = when (r.phase) {
            Phase.CURSE -> Screen.CURSE
            Phase.BATTLE -> if (_ui.value.screen == Screen.PAUSE) Screen.PAUSE else Screen.BATTLE
            Phase.LOSE -> Screen.DAILY_LOSE
            Phase.VICTORY -> Screen.DAILY_WIN
            Phase.LEVEL_WIN -> Screen.LEVEL_WIN
            Phase.LEVEL_LOSE -> Screen.LEVEL_LOSE
        }
        if (want != _ui.value.screen) {
            if (want == Screen.BATTLE) cam.x = 0f
            go(want)
        }
    }

    private fun buildHud(): Hud? {
        val r = engine.run ?: return null
        if (r.demo) return null
        val title = if (r.mode == Mode.CAMPAIGN) "Nivel ${r.level}: ${com.dinex.batalla.game.LEVELS[r.level - 1].name}"
            else "Reto diario: ronda ${r.round.toInt()} de 10" + if (r.test) " (prueba)" else ""
        return Hud(
            title, (r.baseHp / r.baseMax).coerceIn(0f, 1f), if (r.towerMax > 0) (r.towerHp / r.towerMax).coerceIn(0f, 1f) else 1f,
            r.coins.toInt(), ceil(r.prep).toInt(), 1 - r.strikeT / r.mods.strikeCd, r.order,
            r.troops.map { id ->
                val c = engine.cost(id)
                TroopButton(id, TROOPS.getValue(id).name, c, r.coins >= c, ((r.cds[id] ?: 0f) / TROOPS.getValue(id).cdSpawn).let { (it * 10).toInt() / 10f })
            },
            speed,
        )
    }

    // ---------- navegación ----------
    private fun ensureDemo() { if (engine.run?.demo != true) engine.startDemo() }
    fun introDone() { ensureDemo(); go(Screen.MENU) }
    fun menu() { ensureDemo(); _ui.update { it.copy(screen = Screen.MENU, save = view()) } }
    fun campaign() { ensureDemo(); go(Screen.CAMPAIGN) }
    fun armory() { ensureDemo(); go(Screen.ARMORY) }
    fun codex() { ensureDemo(); go(Screen.CODEX) }
    fun tutorial() { ensureDemo(); _ui.update { it.copy(screen = Screen.TUTORIAL, tutorialStep = 0, tutorialThen = null) } }
    fun openLevel(level: Int) { if (level <= engine.save.camp) _ui.update { it.copy(screen = Screen.LEVEL, level = level) } }

    fun playLevel(level: Int) {
        if (level > engine.save.camp) return
        if (!engine.save.tutorial) {
            engine.save.tutorial = true; persist()
            _ui.update { it.copy(screen = Screen.TUTORIAL, tutorialStep = 0, tutorialThen = level) }
            return
        }
        engine.startLevel(level); cam.x = 0f; go(Screen.BATTLE)
    }

    fun tutorialNext(skip: Boolean = false) {
        val s = _ui.value
        val next = if (skip) com.dinex.batalla.game.TUTORIAL.size else s.tutorialStep + 1
        when {
            next < com.dinex.batalla.game.TUTORIAL.size -> _ui.update { it.copy(tutorialStep = next) }
            s.tutorialThen != null -> { engine.startLevel(s.tutorialThen); cam.x = 0f; go(Screen.BATTLE) }
            else -> menu()
        }
    }

    fun playDaily() { if (engine.save.triesLeft <= 0) return; engine.newDaily(); go(Screen.CURSE) }
    fun pickCurse(i: Int) { engine.pickCurse(i) }
    fun upgrade(id: String) { if (engine.upgrade(id)) _ui.update { it.copy(save = view()) } }

    // ---------- batalla ----------
    fun buy(id: String) { engine.buy(id) }
    fun order(o: Order) = engine.setOrder(o)
    fun skipPrep() = engine.skipPrep()
    fun toggleSpeed() { speed = if (speed == 1) 2 else 1 }
    fun pause() { if (_ui.value.screen == Screen.BATTLE) go(Screen.PAUSE) }
    fun resume() { if (_ui.value.screen == Screen.PAUSE) go(Screen.BATTLE) }
    fun quit() { engine.clear(); menu() }

    /** Toque en el campo: en el minimapa mueve la cámara; en el resto lanza la Lluvia de monedas. */
    fun tap(px: Float, py: Float, density: Float) {
        if (_ui.value.screen != Screen.BATTLE) return
        val w = MM_W * density; val mx = (cam.wPx - w) / 2
        if (px >= mx - 6 * density && px <= mx + w + 6 * density && py <= (MM_Y + MM_H + 8) * density) {
            cam.x = (px - mx) / w * World.W - cam.viewW / 2; cam.clamp(); return
        }
        engine.strike(cam.toWorldX(px), cam.toWorldY(py))
    }

    fun drag(dxPx: Float) {
        if (_ui.value.screen != Screen.BATTLE) return
        cam.x -= dxPx / cam.sc; cam.clamp()
    }

    /** Botón Atrás de Android. Devuelve false si debe cerrar la app. */
    fun back(): Boolean {
        when (_ui.value.screen) {
            Screen.MENU, Screen.INTRO -> return false
            Screen.BATTLE -> pause()
            Screen.PAUSE -> resume()
            Screen.LEVEL -> campaign()
            Screen.CURSE, Screen.DAILY_LOSE, Screen.DAILY_WIN, Screen.LEVEL_WIN, Screen.LEVEL_LOSE -> quit()
            else -> menu()
        }
        return true
    }

    // ---------- atajos de prueba (solo prototipo) ----------
    fun devDaily10() { engine.newDaily(10, test = true); go(Screen.CURSE) }
    fun devGems() { engine.save.gems += 200; persist() }
    fun devUnlock() { engine.save.camp = 12; persist() }
    fun devReset() {
        engine.save.apply { used = 0; won = false; threat = 0; gems = 0; arm.clear(); camp = 1; stars.clear(); tutorial = false }
        persist()
    }

}
