package com.dinex.batalla.game

/** Progreso del jugador. Lo guarda y lo lee el repositorio (data/SaveRepository). */
data class SaveData(
    var day: String = "",
    var used: Int = 0,
    var won: Boolean = false,
    var threat: Int = 0,
    var tutorial: Boolean = false,
    var best: Int = 0,
    var gems: Int = 0,
    val arm: MutableMap<String, Int> = mutableMapOf(),
    var camp: Int = 1,
    val stars: MutableSet<Int> = mutableSetOf(),
) {
    /**
     * Cambio de día: se renuevan los intentos del Reto diario.
     * Si ayer jugaste y no ganaste, la Amenaza baja un nivel.
     */
    fun rollDay(today: String) {
        if (day == today) return
        if (day.isNotEmpty() && used > 0 && !won) threat = maxOf(0, threat - 1)
        day = today
        used = 0
        won = false
    }

    val triesLeft get() = MAX_TRIES - used
    fun armLevel(id: String) = arm[id] ?: 0
}
