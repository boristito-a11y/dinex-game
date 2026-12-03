package com.dinex.batalla.data

import android.content.Context
import com.dinex.batalla.game.SaveData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/**
 * Fuente única del progreso del jugador. Guarda en el almacenamiento local del teléfono
 * (SharedPreferences) en un hilo de fondo para no trabar el juego.
 */
class SaveRepository(context: Context) {
    private val prefs = context.getSharedPreferences("batalla", Context.MODE_PRIVATE)

    suspend fun load(): SaveData = withContext(Dispatchers.IO) {
        val save = prefs.getString(KEY, null)?.let { runCatching { fromJson(JSONObject(it)) }.getOrNull() } ?: SaveData()
        save.rollDay(today())
        save
    }

    suspend fun store(save: SaveData) = withContext(Dispatchers.IO) {
        prefs.edit().putString(KEY, toJson(save).toString()).apply()
    }

    companion object {
        private const val KEY = "save_v1"

        fun today(): String {
            val c = Calendar.getInstance()
            return "%04d-%02d-%02d".format(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
        }

        fun toJson(s: SaveData) = JSONObject().apply {
            put("day", s.day); put("used", s.used); put("won", s.won); put("threat", s.threat); put("tutorial", s.tutorial)
            put("best", s.best); put("gems", s.gems); put("camp", s.camp)
            put("arm", JSONObject(s.arm.toMap())); put("stars", JSONArray(s.stars.toList()))
        }

        fun fromJson(o: JSONObject): SaveData {
            val arm = o.optJSONObject("arm")
            val stars = o.optJSONArray("stars")
            return SaveData(
                day = o.optString("day"), used = o.optInt("used"), won = o.optBoolean("won"), threat = o.optInt("threat"),
                tutorial = o.optBoolean("tutorial"), best = o.optInt("best"), gems = o.optInt("gems"), camp = o.optInt("camp", 1),
                arm = arm?.keys()?.asSequence()?.associateWith { arm.getInt(it) }?.toMutableMap() ?: mutableMapOf(),
                stars = stars?.let { a -> (0 until a.length()).map { a.getInt(it) }.toMutableSet() } ?: mutableSetOf(),
            )
        }
    }
}
