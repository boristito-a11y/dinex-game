package com.dinex.batalla.data

import android.content.Context
import com.dinex.batalla.game.SaveData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Fuente única del progreso del jugador. Guarda en el almacenamiento local del teléfono
 * (SharedPreferences) en un hilo de fondo para no trabar el juego.
 */
class SaveRepository(context: Context) {
    private val prefs = context.getSharedPreferences("batalla", Context.MODE_PRIVATE)

    suspend fun load(): SaveData = withContext(Dispatchers.IO) {
        prefs.getString(KEY, null)?.let { runCatching { fromJson(JSONObject(it)) }.getOrNull() } ?: SaveData()
    }

    suspend fun store(save: SaveData) = withContext(Dispatchers.IO) {
        prefs.edit().putString(KEY, toJson(save).toString()).apply()
    }

    companion object {
        private const val KEY = "save_v1"

        fun toJson(s: SaveData) = JSONObject().apply {
            put("tutorial", s.tutorial); put("gems", s.gems); put("camp", s.camp); put("plus", s.plus)
            put("arm", JSONObject(s.arm.toMap())); put("stars", JSONArray(s.stars.toList()))
        }

        fun fromJson(o: JSONObject): SaveData {
            val arm = o.optJSONObject("arm")
            val stars = o.optJSONArray("stars")
            return SaveData(
                tutorial = o.optBoolean("tutorial"), gems = o.optInt("gems"), camp = o.optInt("camp", 1), plus = o.optInt("plus"),
                arm = arm?.keys()?.asSequence()?.associateWith { arm.getInt(it) }?.toMutableMap() ?: mutableMapOf(),
                stars = stars?.let { a -> (0 until a.length()).map { a.getInt(it) }.toMutableSet() } ?: mutableSetOf(),
            )
        }
    }
}
