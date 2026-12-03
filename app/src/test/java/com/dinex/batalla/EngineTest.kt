package com.dinex.batalla

import com.dinex.batalla.game.CASTILLO
import com.dinex.batalla.game.Engine
import com.dinex.batalla.game.MINERO
import com.dinex.batalla.game.Order
import com.dinex.batalla.game.Phase
import com.dinex.batalla.game.SaveData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class EngineTest {
    /** Bot sencillo: Mineros primero, luego un ejército mixto, y avanza cuando es fuerte. */
    private fun playBattle(e: Engine, seconds: Float = 400f) {
        var t = 0f
        while (e.run!!.phase == Phase.BATTLE && t < seconds) {
            val r = e.run!!
            val army = r.units.count { it.player && it.type != MINERO }
            if (r.units.count { it.type == MINERO } < 4) e.buy(MINERO)
            else listOf("escudero", "espadachin", "espadachin", "arquero").firstOrNull { e.buy(it) }
            e.setOrder(if (army >= 6) Order.ADVANCE else Order.DEFEND)
            e.update(.05f); t += .05f
        }
    }

    private fun Engine.wait(seconds: Float) { var t = 0f; while (t < seconds) { update(.05f); t += .05f } }

    /** Nivel 1 con oro de sobra y [n] espadachines ya formados (durante la preparación no hay enemigos). */
    private fun armyReady(n: Int): Engine {
        val e = Engine(SaveData())
        e.startLevel(1)
        e.run!!.coins = 5000f
        repeat(n) { e.buy("espadachin"); e.wait(2.1f) }
        e.wait(4f)
        return e
    }

    private fun Engine.troops() = run!!.units.filter { it.player && it.type != MINERO }

    @Test fun nivel1SeGanaConUnEjercitoBasico() {
        val save = SaveData()
        val e = Engine(save)
        e.startLevel(1)
        playBattle(e)
        assertEquals(Phase.LEVEL_WIN, e.run!!.phase)
        assertTrue(1 in save.stars)
        assertEquals(2, save.camp)
        assertEquals(14, save.gems)
    }

    @Test fun armeriaCobraGemasYRespetaDesbloqueos() {
        val save = SaveData(gems = 40)
        val e = Engine(save)
        assertTrue(e.upgrade(CASTILLO))
        assertEquals(25, save.gems); assertEquals(1, save.armLevel(CASTILLO))
        assertFalse("el Gigante aún no está desbloqueado", e.upgrade("gigante"))
        assertFalse("no alcanzan las gemas", e.upgrade(CASTILLO).also { e.upgrade(CASTILLO) })
    }

    @Test fun formacionMiraHaciaLaTorreSinEnemigos() {
        val e = armyReady(4)
        assertTrue(e.troops().isNotEmpty())
        assertTrue(e.troops().all { it.face == 1 })
    }

    @Test fun tropaNuevaNoHaceRetrocederALasDemas() {
        val e = armyReady(6)
        val antes = e.troops().associate { it.id to it.x }
        e.buy("espadachin"); e.wait(5f)
        for (u in e.troops()) antes[u.id]?.let { assertTrue("${u.type} ${u.id} retrocedió", u.x >= it - .5f) }
    }

    @Test fun alReplegarseMiranAtrasYAlAvanzarAdelante() {
        val e = armyReady(4)
        e.setOrder(Order.RETREAT); e.wait(.3f)
        assertTrue(e.troops().all { it.face == -1 })
        e.setOrder(Order.ADVANCE); e.wait(.3f)
        assertTrue(e.troops().all { it.face == 1 })
    }

    @Test fun lasFilasDeAtrasTambienPelean() {
        val e = armyReady(8)
        e.skipPrep()
        val pelearon = mutableSetOf<Int>()
        var t = 0f
        while (t < 40f && e.run!!.phase == Phase.BATTLE) {
            e.update(.05f); t += .05f
            e.troops().filter { it.atkT > 0 }.forEach { pelearon += it.id }
        }
        val ejercito = e.troops().map { it.id } + pelearon
        assertTrue("solo pelearon ${pelearon.size} de ${ejercito.distinct().size}", pelearon.size >= ejercito.distinct().size * 3 / 4)
    }

    @Test fun jefeDaUnDiaDePlusSoloLaPrimeraVez() {
        val save = SaveData(camp = 4)
        val e = Engine(save)
        repeat(2) {
            e.startLevel(4)
            e.run!!.bossSpawned = true; e.run!!.towerHp = 0f
            e.update(.05f)
            assertEquals(Phase.LEVEL_WIN, e.run!!.phase)
        }
        assertEquals(1, save.plus)
        assertFalse(e.run!!.plus)
    }

    @Test fun laBatallaDeFondoDelMenuArrancaSinErrores() {
        val e = Engine(SaveData()); e.startDemo()
        repeat(600) { e.update(1 / 30f); e.demoBot() }
        assertTrue(e.run!!.units.isNotEmpty())
    }

    @Test fun elEscuderoVaAdelanteDeLosEspadachines() {
        val e = armyReady(5) // un espadachín por carril
        e.run!!.prep = 999f; e.run!!.waveT = 999f
        repeat(5) { e.buy("escudero"); e.wait(4.1f) } // un escudero por carril, llegan después
        e.wait(8f)
        fun check(momento: String) {
            var pares = 0
            for (esc in e.troops().filter { it.type == "escudero" }) for (u in e.troops().filter { it.type == "espadachin" && it.lane == esc.lane }) {
                pares++; assertTrue("$momento: espadachín ${u.id} delante del escudero", u.x < esc.x)
            }
            assertTrue(pares > 0)
        }
        check("defendiendo")
        e.setOrder(Order.ADVANCE); e.wait(3f)
        check("avanzando")
    }

    @Test fun despuesDePelearVuelvenASusFilas() {
        val e = armyReady(10) // dos por carril
        e.run!!.prep = 999f; e.run!!.waveT = 999f
        val front = e.troops().maxOf { it.x }
        for (u in e.troops()) u.x = front + 20 // como si todos hubieran perseguido al mismo enemigo
        e.wait(6f)
        for (l in 0 until 5) {
            val xs = e.troops().filter { it.lane == l }.map { it.x }.sorted()
            for (i in 1 until xs.size) assertTrue("carril $l amontonado: $xs", xs[i] - xs[i - 1] > 20)
        }
        assertTrue(e.troops().all { it.face == 1 })
    }

    @Test fun alPasarDeAvanzarADefenderVuelvenMirandoAtras() {
        val e = armyReady(5)
        e.run!!.prep = 999f; e.run!!.waveT = 999f
        e.setOrder(Order.ADVANCE); e.wait(4f)
        e.setOrder(Order.DEFEND); e.wait(.5f)
        val volviendo = e.troops().filter { it.moving }
        assertTrue(volviendo.isNotEmpty())
        assertTrue(volviendo.all { it.face == -1 })
        e.wait(20f) // ya en su fila: miran otra vez al enemigo
        assertTrue(e.troops().all { it.face == 1 })
    }

    @Test fun alLlegarUnEscuderoLosDeAtrasRetrocedenMirandoAtras() {
        val e = armyReady(5)
        e.run!!.prep = 999f; e.run!!.waveT = 999f
        e.buy("escudero")
        val esc = e.troops().first { it.type == "escudero" }
        e.troops().first { it.type == "espadachin" }.lane = esc.lane // que el escudero llegue a un carril con espadachín
        e.wait(.3f)
        val cediendo = e.troops().filter { it.lane == esc.lane && it.type == "espadachin" && it.moving }
        assertTrue(cediendo.isNotEmpty())
        assertTrue(cediendo.all { it.face == -1 })
    }

    @Test fun elArqueroSiempreVaDetrasDeLosEspadachines() {
        val e = Engine(SaveData(camp = 3)); e.startLevel(3)
        e.run!!.coins = 5000f; e.run!!.prep = 999f; e.run!!.waveT = 999f
        assertTrue(e.buy("arquero")); e.wait(2.6f) // el arquero llega primero
        repeat(3) { assertTrue(e.buy("espadachin")); e.wait(2.3f) }
        e.wait(8f)
        val arqueros = e.troops().filter { it.type == "arquero" }
        val espadas = e.troops().filter { it.type == "espadachin" }
        assertTrue("arquero delante: ${arqueros.map { it.x }} vs ${espadas.map { it.x }}", arqueros.all { a -> espadas.all { it.x > a.x } })
    }

    @Test fun siMuereUnoDeAdelanteOtroOcupaSuLugar() {
        val e = Engine(SaveData()); e.startLevel(1)
        e.run!!.coins = 5000f; e.run!!.prep = 999f; e.run!!.waveT = 999f
        repeat(7) { assertTrue(e.buy("espadachin")); e.wait(2.3f) } // 5 adelante y 2 en la segunda fila
        e.wait(8f)
        val frente = e.troops().maxOf { it.x }
        e.troops().filter { it.x > frente - 1 && e.troops().count { o -> o.lane == it.lane } == 1 }.first().dead = true
        e.wait(6f)
        val porCarril = e.troops().groupBy { it.lane }
        assertEquals(5, porCarril.size) // ningún carril quedó vacío
        assertTrue(porCarril.values.all { l -> abs(l.maxOf { it.x } - frente) < 2 }) // y la primera fila está completa
    }
}
