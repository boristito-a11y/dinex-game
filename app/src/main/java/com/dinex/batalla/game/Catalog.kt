package com.dinex.batalla.game

/** Números de dificultad: todo el ajuste del juego vive aquí. */
object Cfg {
    var edge = 1.05f
    var roundStep = .02f
    var lateStep = 0f
    var wavePts = 3f
    var wavePerRound = .42f
    var waveLate = 0f
    var waveGrow = .06f
    var waveCap = 1.3f
    var waveInt = 10f
    var waveIntStep = .2f
    var waveIntMin = 8f
    var bossWave = .7f
    var tower = 350f
    var towerPer = 60f
    var towerDmg = 12f
    var towerAtk = .8f
    var towerRange = 195f
    var startCoins = 70f
    var passive = 2f
    var pigCoins = 13f
    var prep = 25f
    var bossDelay = 6f
    var threatStep = .06f
}

/** Medidas del mundo en unidades del juego (la cámara las escala a la pantalla). */
object World {
    const val W = 1560f
    const val H = 240f
    const val BASE_X = 90f
    const val TOWER_X = W - 90f
    const val GY0 = 152f
    const val GY1 = 212f
    const val HORIZON = 126f
    const val GROUND = 214f
    const val LANES = 5
    const val VIEW_H = 204f
    const val PAR = .45f
    const val MINE_X = BASE_X + 118f
    const val MINE_Y = GY0 + 28f
    val SPOTS = listOf(-34f to -6f, -34f to 12f, -18f to -22f, -18f to 26f, 18f to -22f, 18f to 26f)
    fun laneY(i: Int) = GY0 + i * (GY1 - GY0) / (LANES - 1)
}

/** Ficha de una tropa o enemigo. cls = puesto en la formación: 0 frente pesado, 1 cuerpo a cuerpo, 2 a distancia, 3 apoyo. */
data class UnitDef(
    val id: String, val name: String, val role: String, val hp: Float, val speed: Float, val r: Float,
    val dmg: Float = 0f, val atk: Float = 1f, val range: Float = 0f,
    val cost: Int = 0, val cdSpawn: Float = 0f, val cls: Int = 0, val unlock: Int = 0,
    val shield: Boolean = false, val ranged: Boolean = false, val healer: Boolean = false, val heal: Float = 0f,
    val pts: Float = 0f, val steal: Int = 0, val pass: Boolean = false, val revive: Boolean = false,
    val jumper: Boolean = false, val splits: Boolean = false, val grows: Boolean = false,
    val boss: Boolean = false, val hide: Boolean = false, val desc: String = "",
)

const val MINERO = "minero"

val TROOPS: Map<String, UnitDef> = listOf(
    UnitDef(MINERO, "Minero", "Economía", hp = 45f, speed = 30f, r = 8f, cost = 30, cdSpawn = 2f, unlock = 1,
        desc = "Pica oro en la veta y lo lleva al Castillo. Sin oro no hay ejército."),
    UnitDef("espadachin", "Espadachín", "Cuerpo a cuerpo", hp = 95f, speed = 72f, r = 9f, dmg = 10f, atk = .8f, range = 26f,
        cost = 40, cdSpawn = 2.2f, cls = 1, unlock = 1, shield = true, desc = "Rápido y valiente. Su escudo detiene el primer golpe que recibe."),
    UnitDef("escudero", "Escudero", "Defensa", hp = 270f, speed = 50f, r = 11f, dmg = 5f, atk = 1f, range = 26f,
        cost = 80, cdSpawn = 4f, cls = 0, unlock = 1, desc = "La muralla del frente. Aguanta mucho y reduce el daño a los aliados cercanos."),
    UnitDef("arquero", "Arquero", "A distancia", hp = 48f, speed = 65f, r = 8f, dmg = 15f, atk = 1.15f, range = 170f,
        cost = 60, cdSpawn = 2.5f, cls = 2, unlock = 3, ranged = true, desc = "Dispara desde atrás de la formación. Frágil, pero con mucho alcance."),
    UnitDef("sanador", "Sanador", "Apoyo", hp = 58f, speed = 58f, r = 8f, atk = 1f, range = 110f, heal = 5f,
        cost = 70, cdSpawn = 4f, cls = 3, unlock = 5, healer = true, desc = "Cura a las tropas que tiene cerca durante toda la batalla."),
    UnitDef("lancero", "Lancero", "Cuerpo a cuerpo", hp = 80f, speed = 70f, r = 9f, dmg = 16f, atk = 1f, range = 42f,
        cost = 70, cdSpawn = 2.6f, cls = 1, unlock = 7, desc = "Su lanza atraviesa al enemigo y hiere también al que viene detrás."),
    UnitDef("gigante", "Gigante", "Pesado", hp = 620f, speed = 41f, r = 16f, dmg = 42f, atk = 1.8f, range = 34f,
        cost = 200, cdSpawn = 10f, cls = 0, unlock = 10, desc = "Lento y caro, pero cada golpe aplasta a varios enemigos a la vez."),
).associateBy { it.id }

val TROOP_ORDER = TROOPS.keys.toList()

val ENEMIES: Map<String, UnitDef> = listOf(
    UnitDef("hormiga", "Hormigas Ladronas", "Enjambre", hp = 20f, speed = 110f, r = 6f, dmg = 4f, atk = .55f, range = 20f,
        pts = 1f, steal = 3, pass = true, desc = "Llegan en enjambre y le roban oro a tus Mineros."),
    UnitDef("suscripcion", "Espectro Suscripción", "Revive", hp = 68f, speed = 68f, r = 9f, dmg = 9f, atk = .9f, range = 26f,
        pts = 3f, revive = true, desc = "Se vuelve a levantar una vez si no lo rematas a tiempo."),
    UnitDef("antojo", "Bandido Antojo", "Asesino", hp = 52f, speed = 149f, r = 8f, dmg = 13f, atk = .85f, range = 24f,
        pts = 3f, jumper = true, pass = true, desc = "Salta tu primera línea y ataca a los de atrás."),
    UnitDef("oferta", "Mercader Tramposo", "Se divide", hp = 78f, speed = 74f, r = 11f, dmg = 10f, atk = .9f, range = 26f,
        pts = 4f, splits = true, desc = "Al caer se parte en dos mercaderes más pequeños."),
    UnitDef("cuota", "Ogro Cuota", "Tanque", hp = 190f, speed = 41f, r = 12f, dmg = 11f, atk = 1.1f, range = 28f,
        pts = 7f, grows = true, desc = "Lento y resistente. Pega más fuerte mientras más dura la pelea."),
    UnitDef("mini", "Medio mercader", "", hp = 32f, speed = 89f, r = 8f, dmg = 6f, atk = .8f, range = 22f, pts = .5f, hide = true),
    UnitDef("impulso", "Barón Impulso", "Jefe", hp = 480f, speed = 53f, r = 18f, dmg = 18f, atk = 1.2f, range = 36f,
        pts = 40f, boss = true, pass = true, desc = "Embiste sin aviso y te roba oro al golpear tu Castillo. La Torre es inmune mientras él viva."),
    UnitDef("finmes", "Rey Fin de Mes", "Jefe final", hp = 4200f, speed = 32f, r = 22f, dmg = 32f, atk = 1.3f, range = 40f,
        pts = 60f, boss = true, pass = true, desc = "Invoca hormigas, congela tus ingresos y al final entra en furia."),
).associateBy { it.id }

fun defOf(type: String): UnitDef = TROOPS[type] ?: ENEMIES.getValue(type)

/** p = poder de las oleadas y la Torre; m = poder de cada enemigo; bm = poder del jefe. */
data class LevelDef(val name: String, val p: Float, val m: Float, val roster: List<String>, val boss: String? = null, val bm: Float = 1f)

private val ALL5 = listOf("hormiga", "suscripcion", "antojo", "oferta", "cuota")
val LEVELS = listOf(
    LevelDef("Primer sueldo", 1f, .9f, listOf("hormiga")),
    LevelDef("Cobro automático", 1.6f, 1f, listOf("hormiga", "suscripcion")),
    LevelDef("Tentación", 2.2f, 1.1f, listOf("hormiga", "antojo")),
    LevelDef("El Barón Impulso", 2.6f, 1.15f, listOf("hormiga", "suscripcion"), "impulso", .8f),
    LevelDef("Rebajas", 3.4f, 1.3f, listOf("suscripcion", "antojo", "oferta")),
    LevelDef("Cuotas sin interés", 4f, 1.45f, listOf("hormiga", "oferta", "cuota")),
    LevelDef("Mercado negro", 4.6f, 1.6f, listOf("antojo", "cuota", "suscripcion")),
    LevelDef("Regreso del Barón", 5f, 1.7f, listOf("oferta", "cuota", "hormiga"), "impulso", 1.4f),
    LevelDef("Tarjeta al límite", 5.8f, 1.85f, ALL5),
    LevelDef("Sin respiro", 6.5f, 2f, ALL5),
    LevelDef("Víspera de quincena", 7.2f, 2.15f, ALL5),
    LevelDef("Rey Fin de Mes", 7.6f, 2.3f, ALL5, "finmes", .58f),
)

val ERAS = listOf("Valle del Primer Sueldo", "Mercado de las Tentaciones", "Pantano de las Cuotas", "Ciudadela del Fin de Mes")

/** Enemigo que aparece por primera vez en cada ronda del Reto diario. */
val DAILY_INTRO = mapOf(1 to "hormiga", 2 to "suscripcion", 3 to "antojo", 4 to "oferta", 5 to "impulso", 6 to "cuota", 10 to "finmes")

class Mods {
    var income = 1f
    var cost = 1f
    var strikeCd = 5f
    var espd = 1f
    var ehp = 1f
    var edmg = 1f
    var tower = 1f
    var plague = 0
}

/** Dificultades del Reto diario: eliges una antes de cada ronda; w = cuánto pesa (más gemas). */
class Curse(val id: String, val w: Int, val name: String, val desc: String, val apply: (Mods, Run) -> Unit)

val CURSES = listOf(
    Curse("prisa", 1, "Prisa", "Los gastos se mueven 8% más rápido.") { m, _ -> m.espd *= 1.08f },
    Curse("coraza", 2, "Coraza", "Los gastos tienen 10% más vida.") { m, _ -> m.ehp *= 1.1f },
    Curse("furia", 2, "Furia", "Los gastos hacen 10% más daño.") { m, _ -> m.edmg *= 1.1f },
    Curse("torre", 1, "Torre reforzada", "La Torre del Derroche tiene 20% más vida.") { m, _ -> m.tower *= 1.2f },
    Curse("sequia", 2, "Sequía", "Tu oro llega 10% más lento.") { m, _ -> m.income *= .9f },
    Curse("inflacion", 2, "Inflación", "Tus tropas cuestan 8% más.") { m, _ -> m.cost *= 1.08f },
    Curse("apagon", 1, "Apagón", "Tu Lluvia de monedas tarda 1,5 s más en recargar.") { m, _ -> m.strikeCd += 1.5f },
    Curse("plaga", 1, "Plaga", "Cada oleada trae 1 hormiga extra.") { m, _ -> m.plague += 1 },
    Curse("grietas", 3, "Grietas", "Tu Castillo pierde 60 de vida máxima.") { _, g ->
        g.baseMax = maxOf(250f, g.baseMax - 60f); g.baseHp = minOf(g.baseHp, g.baseMax)
    },
)

val TIPS = listOf(
    "Anota tus gastos el mismo día. Lo que no se anota, se olvida.",
    "Los gastos hormiga parecen chicos, pero juntos se comen el mes.",
    "Antes de comprar por impulso, espera 24 horas.",
    "Separa tu ahorro apenas te pagan, no con lo que sobre.",
    "Revisa tus suscripciones cada mes y cancela las que no usas.",
    "Un fondo de emergencia te salva de endeudarte.",
    "Una meta con monto y fecha se cumple más que un \"algún día\".",
)

val TUTORIAL = listOf(
    "¡Hola! Soy Michi, el hermanito de Dinex. Tu Castillo Dorado está a la izquierda. La Torre del Derroche está al otro extremo del mapa.",
    "Desliza el dedo por el campo para mover la cámara, o toca el mapa pequeño de arriba para saltar a un punto.",
    "Antes de cada batalla tienes 25 segundos. Saca Mineros para juntar oro y arma tu ejército con los botones de abajo.",
    "Tus tropas se forman solas en 5 carriles. Usa Defender, Avanzar o Replegar para mandarlas.",
    "Toca el campo para lanzar una Lluvia de monedas. Derriba la Torre para ganar. ¡Vamos!",
)

const val ARM_MAX = 5
const val CASTILLO = "castillo"
fun armCost(lv: Int) = 15 + 15 * lv
const val MAX_TRIES = 3
