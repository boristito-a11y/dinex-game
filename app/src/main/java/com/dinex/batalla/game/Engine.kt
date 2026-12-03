package com.dinex.batalla.game

import com.dinex.batalla.game.World.BASE_X
import com.dinex.batalla.game.World.GROUND
import com.dinex.batalla.game.World.LANES
import com.dinex.batalla.game.World.TOWER_X
import com.dinex.batalla.game.World.laneY
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.random.Random

enum class Mode { DAILY, CAMPAIGN, DEMO }
enum class Phase { CURSE, BATTLE, LOSE, VICTORY, LEVEL_WIN, LEVEL_LOSE }
enum class Order { DEFEND, ADVANCE, RETREAT }
enum class MinerState { TO_MINE, GATHER, TO_BASE }
enum class FxKind { TEXT, RAIN, ARROW, BOLT, CORPSE, LOOT, SPARK, CHIP, HEAL, QUAKE, PLUS }

/** Un soldado o un enemigo en el campo. */
class Fighter(val id: Int, val player: Boolean, val type: String, val d: UnitDef, var x: Float, var lane: Int, var hp: Float, var dmg: Float) {
    var y = laneY(lane)
    val max = hp
    var cd = 0f
    var age = 0f
    var flash = 0f
    var atkT = 0f
    var atkDur = .36f
    var face = if (player) 1 else -1
    var moving = false
    var wph = 0f
    var shield = d.shield
    var down = 0f
    var revived = false
    var slotOff = 0f
    var ord = 0
    var blk = 0f
    var hop = 0f
    var st = MinerState.TO_MINE
    var w = 0f
    var carry = false
    var ms = 0
    var chT = 4f
    var charge = 0f
    var sumT = 3f
    var frT = 2f
    var phase = 0
    var dead = false
}

class Fx(val kind: FxKind, var x: Float, var y: Float, val max: Float, val x2: Float = 0f, val y2: Float = 0f,
         val text: String = "", val color: Long = 0xFFFFFFFF, val n: Int = 0, val r: Float = 0f, val unit: Fighter? = null) {
    var life = max
}

/** Estado de una partida: una ronda del Reto diario o un nivel de la campaña. */
class Run(val mode: Mode, var round: Float, val test: Boolean, seed: Long) {
    val rng = Random(seed)
    var phase = Phase.CURSE
    val picks = mutableListOf<String>()
    var baseMax = 500f
    var baseHp = 500f
    val units = mutableListOf<Fighter>()
    val fx = mutableListOf<Fx>()
    val q = mutableListOf<Pair<Float, () -> Unit>>()
    var bm = 1f
    var lm = 1f
    var gemsRun = 0
    val mods = Mods()
    var level = 0
    var roster: List<String> = emptyList()
    var bossType: String? = null
    var choices: List<Curse> = emptyList()
    var tip = ""
    var curseW = 1
    var t = 0f
    var coins = 0f
    var order = Order.DEFEND
    var anchor = 0f
    var towerMax = 0f
    var towerHp = 0f
    var prep = 0f
    var waveT = 0f
    var waveN = 0
    var towerCd = 0f
    var strikeT = 0f
    var freezeT = 0f
    val cds = mutableMapOf<String, Float>()
    var boss: Fighter? = null
    var bossSpawned = false
    var baseFlash = 0f
    var towerFlash = 0f
    var isBoss = false
    var bossT = 0f
    var botT = 0f
    var troops: List<String> = emptyList()
    var gemsWon = 0
    var newTroop: String? = null
    var prize = false
    val demo get() = mode == Mode.DEMO
}

/**
 * Motor del juego: reglas de combate, oleadas, formación y premios.
 * No depende de Android, así que se prueba con JUnit (ver EngineTest).
 */
class Engine(val save: SaveData) {
    var run: Run? = null
        private set
    var onBanner: (String) -> Unit = {}
    var onSave: () -> Unit = {}
    private var uid = 0
    private val g get() = run!!

    // ---------- reglas de escala ----------
    private fun late() = max(0f, g.round - 5)
    fun roundMult() = 1 + Cfg.roundStep * (g.round - 1) + Cfg.lateStep * late()
    private fun threatMult() = 1 + Cfg.threatStep * (if (g.test || g.mode != Mode.DAILY) 0 else save.threat)
    private fun armLv(t: String) = if (g.mode == Mode.CAMPAIGN) save.armLevel(t) else 0
    fun cost(t: String) = (TROOPS.getValue(t).cost * g.mods.cost).roundToInt()
    private fun banner(text: String) { if (!g.demo) onBanner(text) }
    private fun persist() = onSave()

    // ---------- inicio de partidas ----------
    /** Reto diario: 10 rondas, una dificultad antes de cada una. */
    fun newDaily(startRound: Int = 1, test: Boolean = false) {
        val seed = save.day.filter { it.isDigit() }.ifEmpty { "0" }.toLong() * 10 + save.used
        if (!test) { save.used++; persist() }
        val r = Run(Mode.DAILY, startRound.toFloat(), test, seed)
        run = r
        if (test) repeat(startRound - 1) { val c = CURSES[r.rng.nextInt(CURSES.size)]; c.apply(r.mods, r); r.picks += c.id }
        rollChoices()
    }

    /** Campaña: un nivel = una batalla. */
    fun startLevel(level: Int) {
        val lv = LEVELS[level - 1]
        val r = Run(Mode.CAMPAIGN, lv.p, false, level * 7919L)
        r.level = level; r.roster = lv.roster; r.bossType = lv.boss; r.bm = lv.bm; r.lm = lv.m
        r.baseMax = 500f + 100 * save.armLevel(CASTILLO); r.baseHp = r.baseMax
        run = r
        startRound()
    }

    /** Batalla de fondo del menú: dos ejércitos peleando solos. */
    fun startDemo() {
        run = Run(Mode.DEMO, 3f, true, System.nanoTime())
        startRound()
        repeat(2) { spawnTroop(MINERO) }
        g.prep = 0f; g.waveT = 1.5f; g.coins = 320f; g.towerMax = 1500f; g.towerHp = 1500f; g.baseMax = 1500f; g.baseHp = 1500f
    }

    fun clear() { run = null }

    private fun rollChoices() {
        val pool = CURSES.toMutableList()
        g.choices = List(3) { pool.removeAt(g.rng.nextInt(pool.size)) }
        g.tip = TIPS[g.rng.nextInt(TIPS.size)]
        g.phase = Phase.CURSE
    }

    fun pickCurse(i: Int) {
        val c = g.choices.getOrNull(i) ?: return
        c.apply(g.mods, g); g.picks += c.id; g.curseW = c.w
        startRound()
    }

    private fun startRound() {
        val r = g.round
        g.units.clear(); g.fx.clear(); g.q.clear()
        g.t = 0f; g.coins = Cfg.startCoins; g.order = Order.DEFEND; g.anchor = BASE_X + 310
        g.towerMax = ((Cfg.tower + Cfg.towerPer * r) * threatMult() * g.mods.tower).roundToInt().toFloat(); g.towerHp = g.towerMax
        g.prep = Cfg.prep; g.waveT = Cfg.prep; g.waveN = 0; g.towerCd = 1f; g.strikeT = 0f; g.freezeT = 0f; g.cds.clear()
        g.boss = null; g.bossSpawned = false; g.baseFlash = 0f; g.towerFlash = 0f
        g.isBoss = if (g.mode == Mode.DAILY) (r == 5f || r == 10f) else g.bossType != null
        g.bossT = 0f; g.botT = 0f
        g.troops = TROOP_ORDER.filter { g.mode != Mode.CAMPAIGN || TROOPS.getValue(it).unlock <= g.level }
        spawnTroop(MINERO)
        g.phase = Phase.BATTLE
        banner((if (g.mode == Mode.CAMPAIGN) "Nivel ${g.level}: ${LEVELS[g.level - 1].name}" else "Ronda ${r.toInt()}") +
            ". Tienes ${Cfg.prep.toInt()} s para prepararte.")
    }

    fun skipPrep() { val r = run ?: return; if (r.phase == Phase.BATTLE && r.prep > 0) { r.prep = 0f; r.waveT = 0f } }

    // ---------- unidades ----------
    private fun mk(player: Boolean, type: String, x: Float, lane: Int): Fighter {
        val d = defOf(type)
        var hp = d.hp; var dmg = d.dmg
        if (player) { val k = 1 + .12f * armLv(type); hp *= k; dmg *= k }
        else { val k = Cfg.edge * threatMult() * (if (d.boss) g.bm else roundMult()) * g.lm; hp *= k * g.mods.ehp; dmg *= k * g.mods.edmg }
        val u = Fighter(++uid, player, type, d, x, lane, hp, dmg)
        u.cd = g.rng.nextFloat() * .4f; u.wph = g.rng.nextFloat() * 6
        g.units += u
        return u
    }

    private fun spawnTroop(type: String): Fighter {
        if (type == MINERO) {
            val used = g.units.filter { it.type == MINERO && !it.dead }.map { it.ms }
            var ms = 0; while (ms in used) ms++
            return mk(true, type, BASE_X + 30, 2).also { it.ms = ms % World.SPOTS.size }
        }
        val cls = TROOPS.getValue(type).cls
        val cnt = IntArray(LANES)
        for (u in g.units) if (u.player && !u.dead && u.type != MINERO && u.d.cls == cls) cnt[u.lane]++
        var lane = 2; var best = 99
        for (l in intArrayOf(2, 1, 3, 0, 4)) if (cnt[l] < best) { best = cnt[l]; lane = l }
        return mk(true, type, BASE_X + 34, lane)
    }

    fun buy(type: String): Boolean {
        val r = run ?: return false
        if (r.phase != Phase.BATTLE || type !in r.troops) return false
        val c = cost(type)
        if (r.coins < c || (r.cds[type] ?: 0f) > 0) return false
        val mine = r.units.filter { it.player && !it.dead }
        val pigs = mine.count { it.type == MINERO }
        if (if (type == MINERO) pigs >= 6 else mine.size - pigs >= 25) return false
        r.coins -= c; r.cds[type] = TROOPS.getValue(type).cdSpawn; spawnTroop(type)
        return true
    }

    fun setOrder(o: Order) { val r = run ?: return; if (r.phase == Phase.BATTLE) r.order = o }

    /** Lluvia de monedas: daña a los enemigos cercanos a x. */
    fun strike(x: Float, y: Float): Boolean {
        val r = run ?: return false
        if (r.phase != Phase.BATTLE || r.demo) return false
        if (r.strikeT > 0) { fxText(x, y.coerceIn(World.GY0, World.GY1) - 34, "Recargando", 0xFFC9D3CC); return false }
        r.strikeT = r.mods.strikeCd
        later(.22f) { for (e in r.units.toList()) if (!e.player && !e.dead && abs(e.x - x) < 52 + e.d.r) hit(null, e, 28f) }
        r.fx += Fx(FxKind.RAIN, x, (World.GY0 + World.GY1) / 2, .6f)
        return true
    }

    private fun later(delay: Float, fn: () -> Unit) { g.q += (g.t + delay) to fn }

    // ---------- oleadas ----------
    private fun roster(r: Float): List<String> {
        if (g.mode == Mode.CAMPAIGN) return g.roster
        val a = mutableListOf("hormiga")
        if (r >= 2) a += "suscripcion"; if (r >= 3) a += "antojo"; if (r >= 4) a += "oferta"; if (r >= 6) a += "cuota"
        return a
    }

    private fun spawnEnemy(type: String, x: Float? = null, lane: Int? = null): Fighter {
        return mk(false, type, x ?: (TOWER_X - 34 - g.rng.nextFloat() * 10), lane ?: freeLane())
    }

    /** Carril con menos enemigos junto a la Torre (desempate al azar). */
    private fun freeLane(): Int {
        val cnt = IntArray(LANES)
        for (u in g.units) if (!u.player && !u.dead && u.x > TOWER_X - 150) cnt[u.lane]++
        val best = cnt.min()
        val opts = (0 until LANES).filter { cnt[it] == best }
        return opts[g.rng.nextInt(opts.size)]
    }

    private fun spawnWave() {
        val r = g.round
        var pts = (Cfg.wavePts + r * Cfg.wavePerRound + Cfg.waveLate * late()) * min(Cfg.waveCap, 1 + Cfg.waveGrow * g.waveN)
        if (g.isBoss) pts *= Cfg.bossWave
        val ro = roster(r)
        var guard = 0
        while (pts >= 1 && guard++ < 60) {
            val type = ro[g.rng.nextInt(ro.size)]; val c = ENEMIES.getValue(type).pts
            if (c > pts) { spawnEnemy("hormiga"); pts -= 1 } else { spawnEnemy(type); pts -= c }
        }
        repeat(g.mods.plague) { spawnEnemy("hormiga") }
        g.waveN++
        g.waveT = max(Cfg.waveIntMin, Cfg.waveInt - r * Cfg.waveIntStep)
    }

    // ---------- combate en carriles ----------
    private fun gapOf(a: Fighter, b: Fighter) = a.d.r + b.d.r + 4

    private fun fxText(x: Float, y: Float, text: String, color: Long) { g.fx += Fx(FxKind.TEXT, x, y, .9f, text = text, color = color) }

    private fun near1(x: Float, lane: Int, list: List<Fighter>, maxD: Float, ok: ((Fighter) -> Boolean)? = null): Fighter? {
        var best: Fighter? = null; var bd = maxD
        for (t in list) {
            if (t.dead || (ok != null && !ok(t))) continue
            val d = abs(t.x - x) - t.d.r + abs(t.lane - lane) * .5f
            if (d < bd) { bd = d; best = t }
        }
        return best
    }

    private fun swing(u: Fighter, tx: Float?, dur: Float = .36f) { u.atkDur = dur; u.atkT = dur; if (tx != null) u.face = if (tx >= u.x) 1 else -1 }

    private fun hit(att: Fighter?, t: Fighter, dmg0: Float) {
        if (t.dead) return
        var dmg = dmg0
        if (t.player) {
            if (t.shield) {
                t.shield = false; fxText(t.x, t.y - 44, "Bloqueo", 0xFF8CD2F5)
                g.fx += Fx(FxKind.SPARK, t.x + 6, t.y - 18, .2f, color = 0xFF8CD2F5); return
            }
            if (t.type != "escudero" && g.units.any { it.type == "escudero" && !it.dead && abs(it.x - t.x) < 75 }) dmg *= .7f
        }
        t.hp -= dmg; t.flash = .14f
        g.fx += Fx(FxKind.SPARK, t.x + (g.rng.nextFloat() * 6 - 3), t.y - 16 + (g.rng.nextFloat() * 10 - 5), .16f,
            color = if (t.player) 0xFFFF8A95 else 0xFFFFE58A)
        if (att != null && att.d.steal > 0 && t.type == MINERO) {
            val s = min(floor(g.coins).toInt(), att.d.steal)
            if (s > 0) { g.coins -= s; fxText(t.x, t.y - 40, "-$s", 0xFFFF8A95) }
        }
        if (t.hp <= 0) kill(t)
    }

    private fun kill(t: Fighter) {
        if (!t.player) {
            if (t.d.revive && !t.revived && t.down <= 0) { t.down = 3f; t.hp = 26f; return }
            if (t.d.splits) { spawnEnemy("mini", t.x + 4, max(0, t.lane - 1)); spawnEnemy("mini", t.x + 8, min(LANES - 1, t.lane + 1)) }
            if (t.d.boss) { g.boss = null; banner("¡Jefe vencido! Ahora derriba la Torre.") }
            val b = (t.d.pts * 2).roundToInt(); g.coins += b
            if (b >= 1) g.fx += Fx(FxKind.LOOT, t.x, t.y - 14, .5f, n = min(5, 1 + b / 4))
        }
        t.dead = true
        g.fx += Fx(FxKind.CORPSE, t.x, t.y, .7f, unit = t)
    }

    private fun hitBase(att: Fighter, dmg: Float) {
        g.baseHp -= dmg; g.baseFlash = .18f
        if (att.type == "impulso") {
            val s = min(floor(g.coins).toInt(), 15)
            if (s > 0) { g.coins -= s; fxText(BASE_X + 10, GROUND - 118, "-$s monedas", 0xFFFF8A95) }
        }
    }

    private fun hitTower(dmg: Float) {
        if (g.boss?.dead == false) { if (g.rng.nextFloat() < .3f) fxText(TOWER_X - 20, GROUND - 136, "Inmune", 0xFFC9B8FF); return }
        g.towerHp -= dmg; g.towerFlash = .12f
    }

    private class Formation(val lanes: List<MutableList<Fighter>>, val slow: Float)

    /** Formación: en cada carril, de adelante hacia atrás por tipo de tropa. */
    private fun formation(p: List<Fighter>): Formation {
        val lanes = List(LANES) { mutableListOf<Fighter>() }
        var slow = 999f
        for (u in p) if (u.type != MINERO && !u.dead) lanes[u.lane] += u
        for (a in lanes) {
            a.sortWith(compareBy({ it.d.cls }, { it.id }))
            var off = 0f
            for (i in a.indices) {
                val u = a[i]
                if (i > 0) off += gapOf(a[i - 1], u) + (if (u.d.cls >= 2 && a[i - 1].d.cls < 2) 12 else 0)
                u.slotOff = off; u.ord = i
                if (u.d.speed < slow) slow = u.d.speed
            }
        }
        return Formation(lanes, if (slow == 999f) 66f else slow)
    }

    private fun moveP(u: Fighter, tx: Float, sp: Float, dt: Float, f: Formation?) {
        val dx = tx - u.x
        if (abs(dx) < .5f) return
        if (dx > 0) u.face = 1 else if (g.order == Order.RETREAT) u.face = -1
        var nx = u.x + sign(dx) * min(abs(dx), sp * dt)
        if (dx > 0 && f != null) {
            val a = f.lanes[u.lane]
            for (i in 0 until min(u.ord, a.size)) {
                val v = a[i]; if (v.dead) continue
                val lim = v.x - gapOf(u, v)
                if (nx > lim) nx = max(min(u.x, lim), min(nx, lim))
            }
            if (nx < u.x - sp * dt) nx = u.x - sp * dt
        }
        if (abs(nx - u.x) > .05f) { u.moving = true; u.x = nx }
    }

    private fun moveE(u: Fighter, tx: Float, sp: Float, dt: Float, e: List<Fighter>) {
        val dx = tx - u.x
        if (abs(dx) < .5f) return
        u.face = if (dx > 0) 1 else -1
        var nx = u.x + sign(dx) * min(abs(dx), sp * dt)
        if (dx < 0 && !u.d.pass) {
            for (v in e) {
                if (v === u || v.dead || v.lane != u.lane || v.d.pass || v.x >= u.x) continue
                val lim = v.x + gapOf(u, v)
                if (nx < lim) nx = min(u.x, max(nx, lim))
            }
            if (nx > u.x - .05f) {
                u.blk += dt
                if (u.blk > .4f) {
                    u.blk = 0f
                    val opts = if (g.rng.nextBoolean()) intArrayOf(-1, 1) else intArrayOf(1, -1)
                    for (dl in opts) {
                        val l = u.lane + dl
                        if (l < 0 || l >= LANES) continue
                        if (e.none { it !== u && !it.dead && it.lane == l && !it.d.pass && abs(it.x - u.x) < gapOf(u, it) }) { u.lane = l; break }
                    }
                }
            } else u.blk = 0f
        }
        if (abs(nx - u.x) > .05f) { u.moving = true; u.x = nx }
    }

    private fun updMiner(u: Fighter, dt: Float) {
        if (g.freezeT > 0) return
        val sp = World.SPOTS[u.ms]
        val y = World.MINE_Y + sp.second; val mx = World.MINE_X + sp.first; val hx = BASE_X + 34
        if (u.st != MinerState.TO_BASE) u.y += (y - u.y).coerceIn(-30 * dt, 30 * dt)
        when (u.st) {
            MinerState.TO_MINE -> {
                val dx = mx - u.x
                if (abs(dx) < 1) { u.st = MinerState.GATHER; u.w = 2.6f; u.face = if (sp.first < 0) 1 else -1 }
                else { u.face = if (dx > 0) 1 else -1; u.x += sign(dx) * min(abs(dx), u.d.speed * dt); u.moving = true }
            }
            MinerState.GATHER -> {
                val before = u.w; u.w -= dt
                for (k in floatArrayOf(2f, 1.35f, .7f, .05f)) if (before > k && u.w <= k) g.fx += Fx(FxKind.CHIP, u.x + 12 * u.face, u.y - 6, .3f)
                if (u.w <= 0) { u.st = MinerState.TO_BASE; u.carry = true }
            }
            MinerState.TO_BASE -> {
                val dx = hx - u.x
                if (abs(dx) < 1) {
                    val c = (Cfg.pigCoins * g.mods.income * (1 + .1f * armLv(MINERO))).roundToInt()
                    g.coins += c; u.carry = false; u.st = MinerState.TO_MINE; fxText(u.x, u.y - 40, "+$c", 0xFFFFD75A)
                } else { u.face = if (dx > 0) 1 else -1; u.x += sign(dx) * min(abs(dx), u.d.speed * .9f * dt); u.moving = true }
            }
        }
    }

    private fun melee(u: Fighter, t: Fighter, e: List<Fighter>) {
        val dmg = u.dmg; swing(u, t.x)
        later(.15f) {
            hit(u, t, dmg)
            if (u.type == "lancero") e.firstOrNull { !it.dead && it !== t && it.lane == t.lane && it.x > t.x && it.x - t.x < 36 }?.let { hit(u, it, dmg * .6f) }
            if (u.type == "gigante") {
                g.fx += Fx(FxKind.QUAKE, t.x, t.y, .4f)
                for (o in e) if (!o.dead && o !== t && abs(o.x - t.x) < 40 && abs(o.lane - t.lane) <= 1) hit(u, o, dmg * .5f)
            }
        }
    }

    private fun shoot(u: Fighter, tx: Float, ty: Float, onHit: () -> Unit) {
        swing(u, tx, .5f)
        later(.3f) {
            if (u.dead) return@later
            val fl = .18f + abs(tx - u.x) / 650
            g.fx += Fx(FxKind.ARROW, u.x + u.face * 6, u.y - 28, fl, tx, ty)
            later(fl, onHit)
        }
    }

    private fun updP(u: Fighter, dt: Float, p: List<Fighter>, e: List<Fighter>, f: Formation) {
        val d = u.d; val order = g.order
        if (u.type == MINERO) return updMiner(u, dt)
        if (order != Order.RETREAT) u.face = 1
        val slotX = max(BASE_X + 26, g.anchor - u.slotOff)
        if (order == Order.RETREAT && u.x < BASE_X + 180) u.hp = min(u.max, u.hp + 7 * dt)
        if (d.healer) {
            if (u.cd <= 0) {
                u.cd = d.atk; var any = false
                for (a in p) if (!a.dead && a !== u && a.hp < a.max && abs(a.x - u.x) < d.range) {
                    a.hp = min(a.max, a.hp + d.heal * (1 + .12f * armLv(u.type))); any = true
                    g.fx += Fx(FxKind.PLUS, a.x, a.y - 38, .5f)
                }
                if (any) { swing(u, null, .5f); g.fx += Fx(FxKind.HEAL, u.x, u.y, .45f, r = d.range) }
            }
            moveP(u, slotX, d.speed, dt, f); return
        }
        val rng = d.range
        val aggro = if (d.ranged || order == Order.RETREAT) rng else 150f
        val t = near1(u.x, u.lane, e, aggro) { !(order == Order.DEFEND && !d.ranged && it.x > BASE_X + 480) }
        if (t != null) {
            if (abs(t.x - u.x) - t.d.r <= rng) {
                u.face = if (t.x >= u.x) 1 else -1
                if (u.cd <= 0) {
                    u.cd = d.atk; val dmg = u.dmg
                    if (d.ranged) shoot(u, t.x, t.y - 16) { hit(u, t, dmg) } else melee(u, t, e)
                } else if (d.ranged && u.atkT <= 0 && slotX > u.x) moveP(u, slotX, d.speed, dt, f)
            } else if (!d.ranged && order != Order.RETREAT) {
                u.face = if (t.x >= u.x) 1 else -1
                moveP(u, t.x - sign(t.x - u.x) * (t.d.r + rng - 3), d.speed, dt, f)
            } else moveP(u, slotX, d.speed, dt, f)
            return
        }
        if (order == Order.ADVANCE && TOWER_X - 34 - u.x <= rng) {
            u.face = 1
            if (u.cd <= 0) {
                u.cd = d.atk; val dmg = u.dmg
                if (d.ranged) shoot(u, TOWER_X - 20, GROUND - 70) { hitTower(dmg) }
                else { swing(u, TOWER_X); later(.15f) { hitTower(dmg) } }
            }
            return
        }
        moveP(u, slotX, d.speed, dt, f)
    }

    private fun updE(u: Fighter, dt: Float, p: List<Fighter>, e: List<Fighter>) {
        val d = u.d
        if (u.down > 0) {
            u.down -= dt
            if (u.down <= 0) { u.down = 0f; u.revived = true; u.hp = u.max * .6f; fxText(u.x, u.y - 44, "Se levantó", 0xFFC9B8FF) }
            return
        }
        var dmg = u.dmg; var sp = d.speed * g.mods.espd
        if (d.grows) dmg *= 1 + min(1.5f, u.age * .03f)
        if (u.type == "impulso") {
            u.chT -= dt
            if (u.chT <= 0) { u.chT = 6.5f; u.charge = 1.2f; fxText(u.x, u.y - 84, "¡Embiste!", 0xFFFF8A95) }
            if (u.charge > 0) { u.charge -= dt; sp *= 3.5f }
        }
        if (u.type == "finmes") {
            val fr = u.hp / u.max; val ph = if (fr > .66f) 1 else if (fr > .33f) 2 else 3
            if (ph != u.phase) { u.phase = ph; banner(listOf("", "Fase 1: llegan las hormigas.", "Fase 2: congela tus ingresos.", "Fase 3: furia de fin de mes.")[ph]) }
            if (ph != 2) { u.sumT -= dt; if (u.sumT <= 0) { u.sumT = 5f; for (i in 0 until 3) spawnEnemy("hormiga", u.x - 26, 1 + i) } }
            else { u.frT -= dt; if (u.frT <= 0) { u.frT = 9f; g.freezeT = 4f; banner("¡Ingresos congelados!") } }
            if (ph == 3) { sp *= 1.6f; dmg *= 1.5f }
        }
        var t: Fighter? = null
        if (u.charge <= 0) {
            if (u.type == "hormiga") t = near1(u.x, u.lane, p, 220f) { it.type == MINERO }
            if (d.jumper) t = near1(u.x, u.lane, p, 320f) { it.d.ranged || it.d.healer || it.type == MINERO } ?: near1(u.x, u.lane, p, 40f)
            else if (t == null) t = near1(u.x, u.lane, p, if (d.boss) 100f else 140f)
        }
        if (d.jumper) {
            val over = p.any { !it.dead && it.type != MINERO && !it.d.ranged && !it.d.healer && abs(it.x - u.x) < 16 }
            u.hop = if (over) min(1f, u.hop + dt * 6) else max(0f, u.hop - dt * 5)
        }
        if (t != null) {
            if (abs(t.x - u.x) - t.d.r <= d.range) {
                u.face = if (t.x >= u.x) 1 else -1
                if (u.cd <= 0) { u.cd = d.atk; swing(u, t.x); val dm = dmg; val tt = t; later(.15f) { if (!u.dead && u.down <= 0) hit(u, tt, dm) } }
            } else moveE(u, t.x - sign(t.x - u.x) * (t.d.r + d.range - 3), sp, dt, e)
            return
        }
        if (u.x <= BASE_X + 46 + d.r * .4f) {
            u.face = -1
            if (u.cd <= 0) { u.cd = d.atk; swing(u, null); val dm = dmg; later(.15f) { if (!u.dead && u.down <= 0) hitBase(u, dm) } }
        } else moveE(u, BASE_X + 42, sp, dt, e)
    }

    /** Avanza la batalla dt segundos. */
    fun update(dt: Float) {
        val r = run ?: return
        if (r.phase != Phase.BATTLE) return
        r.t += dt
        if (r.prep > 0) r.prep = max(0f, r.prep - dt)
        if (r.freezeT > 0) r.freezeT -= dt else r.coins += Cfg.passive * r.mods.income * dt
        for (k in r.cds.keys) r.cds[k] = max(0f, r.cds.getValue(k) - dt)
        r.strikeT = max(0f, r.strikeT - dt)
        r.baseFlash = max(0f, r.baseFlash - dt); r.towerFlash = max(0f, r.towerFlash - dt)
        r.waveT -= dt
        if (r.waveT <= 0) { if (r.waveN == 0 && !r.isBoss) banner("¡Ahí vienen los gastos!"); r.prep = 0f; spawnWave() }
        if (r.isBoss && !r.bossSpawned && r.prep <= 0) {
            r.bossT += dt
            if (r.bossT > Cfg.bossDelay) {
                val bt = if (r.mode == Mode.CAMPAIGN) r.bossType!! else if (r.round == 10f) "finmes" else "impulso"
                r.bossSpawned = true; r.boss = spawnEnemy(bt, TOWER_X - 46, 2); banner("¡Llegó ${ENEMIES.getValue(bt).name}!")
            }
        }
        val due = r.q.filter { it.first <= r.t }
        r.q.removeAll(due); due.forEach { it.second() }
        val p = r.units.filter { it.player && !it.dead }; val e = r.units.filter { !it.player && !it.dead }
        val f = formation(p)
        var goal = when (r.order) { Order.ADVANCE -> TOWER_X - 48; Order.DEFEND -> BASE_X + 310; Order.RETREAT -> BASE_X + 120 }
        if (r.order == Order.ADVANCE) {
            var fe = 1e9f
            for (o in e) if (o.down <= 0 && o.x > r.anchor - 30 && o.x < fe) fe = o.x
            goal = max(r.anchor, min(goal, fe - 28))
        }
        val va = (if (r.order == Order.RETREAT) 150f else f.slow) * dt
        r.anchor += (goal - r.anchor).coerceIn(-va * 1.7f, va)
        // la Torre también dispara: a la tropa más cercana
        r.towerCd -= dt
        if (r.towerCd <= 0) {
            val t = near1(TOWER_X, 0, p, Cfg.towerRange)
            if (t != null) {
                r.towerCd = Cfg.towerAtk
                val dm = Cfg.towerDmg * roundMult() * threatMult(); val fl = .14f + abs(TOWER_X - t.x) / 900
                r.fx += Fx(FxKind.BOLT, TOWER_X - 30, GROUND - 128, fl, t.x, t.y - 16)
                later(fl) { hit(null, t, dm) }
            } else r.towerCd = .2f
        }
        for (u in r.units.toList()) {
            if (u.dead) continue
            u.age += dt; u.cd -= dt; u.flash = max(0f, u.flash - dt); u.atkT = max(0f, u.atkT - dt); u.moving = false
            if (u.player) updP(u, dt, p, e, f) else updE(u, dt, p, e)
            if (u.moving) u.wph += dt * (4 + u.d.speed * .08f)
            if (u.type != MINERO) u.y += (laneY(u.lane) - u.y).coerceIn(-46 * dt, 46 * dt)
        }
        r.units.removeAll { it.dead }
        r.fx.forEach { it.life -= dt }; r.fx.removeAll { it.life <= 0 }
        if (r.demo) { if (r.towerHp <= 0 || r.baseHp <= 0) startDemo(); return }
        if (r.towerHp <= 0 && !(r.isBoss && !r.bossSpawned)) { if (r.mode == Mode.CAMPAIGN) winLevel() else winRound(); return }
        if (r.baseHp <= 0) {
            r.baseHp = 0f
            if (r.mode == Mode.CAMPAIGN) r.phase = Phase.LEVEL_LOSE else { r.phase = Phase.LOSE; finishRun(false) }
        }
    }

    private fun winRound() {
        if (!g.test) { val gm = 3 + 2 * g.curseW; g.gemsRun += gm; save.gems += gm; persist() }
        if (g.round >= 10) { g.phase = Phase.VICTORY; finishRun(true); return }
        g.baseHp = g.baseMax
        g.round += 1
        rollChoices()
    }

    private fun winLevel() {
        val l = g.level; val first = l !in save.stars
        g.gemsWon = if (first) 10 + 4 * l else 4
        save.gems += g.gemsWon; save.stars += l; save.camp = max(save.camp, l + 1); persist()
        g.newTroop = if (first) TROOP_ORDER.firstOrNull { TROOPS.getValue(it).unlock == l + 1 } else null
        g.phase = Phase.LEVEL_WIN
    }

    private fun finishRun(win: Boolean) {
        g.prize = false
        if (g.test) return
        save.best = max(save.best, if (win) 10 else g.round.toInt() - 1)
        if (win && !save.won) { save.won = true; save.threat++; g.prize = true }
        persist()
    }

    /** Bot de la batalla del menú. */
    fun demoBot() {
        val r = run ?: return
        if (!r.demo || r.t - r.botT < .6f) return
        r.botT = r.t
        val army = r.units.filter { it.player && it.type != MINERO }
        val want = mapOf("escudero" to 1f, "espadachin" to 2f, "arquero" to 2f, "sanador" to 1f, "lancero" to 1f)
        val bt = want.minBy { (t, k) -> army.count { it.type == t } / k }.key
        if (army.size < 16) buy(bt)
        r.order = if (army.size >= 7) Order.ADVANCE else if (army.size < 3) Order.DEFEND else r.order
    }

    /** Mejora una tropa o el Castillo en la Armería. */
    fun upgrade(id: String): Boolean {
        val lv = save.armLevel(id); val c = armCost(lv)
        if (lv >= ARM_MAX || save.gems < c) return false
        if (id != CASTILLO && TROOPS.getValue(id).unlock > save.camp) return false
        save.gems -= c; save.arm[id] = lv + 1; persist()
        return true
    }
}
