package com.dinex.batalla.game

/** Progreso del jugador. Lo guarda y lo lee el repositorio (data/SaveRepository). */
data class SaveData(
    var tutorial: Boolean = false,
    var gems: Int = 0,
    val arm: MutableMap<String, Int> = mutableMapOf(),
    var camp: Int = 1,
    val stars: MutableSet<Int> = mutableSetOf(),
    /** Días de Dinex Plus ganados al vencer jefes. */
    var plus: Int = 0,
) {
    fun armLevel(id: String) = arm[id] ?: 0
}
