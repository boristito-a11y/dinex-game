package com.dinex.batalla

import com.dinex.batalla.game.CURSES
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

class EngineTest {
    private fun engine(save: SaveData = SaveData(day = "2026-12-02")) = Engine(save)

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

    @Test fun nivel1SeGanaConUnEjercitoBasico() {
        val save = SaveData(day = "2026-12-02")
        val e = engine(save)
        e.startLevel(1)
        playBattle(e)
        assertEquals(Phase.LEVEL_WIN, e.run!!.phase)
        assertTrue(1 in save.stars)
        assertEquals(2, save.camp)
        assertEquals(14, save.gems)
    }

    @Test fun elegirDificultadEmpiezaLaRondaYLaAplica() {
        val e = engine()
        e.newDaily(1, test = true)
        assertEquals(Phase.CURSE, e.run!!.phase)
        assertEquals(3, e.run!!.choices.distinct().size)
        val elegida = e.run!!.choices[0]
        e.pickCurse(0)
        assertEquals(Phase.BATTLE, e.run!!.phase)
        assertEquals(listOf(elegida.id), e.run!!.picks)
    }

    @Test fun retoDiarioGastaUnIntento() {
        val save = SaveData(day = "2026-12-02")
        engine(save).newDaily()
        assertEquals(1, save.used)
        assertEquals(2, save.triesLeft)
    }

    @Test fun cambioDeDiaRenuevaIntentosYBajaAmenazaSiPerdiste() {
        val s = SaveData(day = "2026-12-01", used = 3, won = false, threat = 2)
        s.rollDay("2026-12-02")
        assertEquals(0, s.used); assertEquals(1, s.threat); assertFalse(s.won)
        val ganador = SaveData(day = "2026-12-01", used = 1, won = true, threat = 2)
        ganador.rollDay("2026-12-02")
        assertEquals(2, ganador.threat)
    }

    @Test fun armeriaCobraGemasYRespetaDesbloqueos() {
        val save = SaveData(gems = 40)
        val e = engine(save)
        assertTrue(e.upgrade(CASTILLO))
        assertEquals(25, save.gems); assertEquals(1, save.armLevel(CASTILLO))
        assertFalse("el Gigante aún no está desbloqueado", e.upgrade("gigante"))
        assertFalse("no alcanzan las gemas", e.upgrade(CASTILLO).also { e.upgrade(CASTILLO) })
    }

    @Test fun formacionMiraHaciaLaTorreSinEnemigos() {
        val e = engine()
        e.startLevel(1)
        e.run!!.coins = 1000f
        repeat(4) { e.buy("espadachin"); repeat(60) { e.update(.05f) } }
        val tropas = e.run!!.units.filter { it.player && it.type != MINERO }
        assertTrue(tropas.isNotEmpty())
        assertTrue(tropas.all { it.face == 1 })
    }

    @Test fun todasLasDificultadesTienenPeso() {
        assertTrue(CURSES.all { it.w in 1..3 })
    }
}
