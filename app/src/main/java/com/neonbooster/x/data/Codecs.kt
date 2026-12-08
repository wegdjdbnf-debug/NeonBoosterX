package com.neonbooster.x.data

import com.neonbooster.x.domain.ActiveSession
import com.neonbooster.x.domain.GameCategory
import com.neonbooster.x.domain.GameEntry
import com.neonbooster.x.domain.GameProfile
import com.neonbooster.x.domain.GameSession
import com.neonbooster.x.domain.GraphicsPreset
import com.neonbooster.x.domain.Sample
import org.json.JSONArray
import org.json.JSONObject

inline fun <reified E : Enum<E>> enumOr(value: String?, default: E): E =
    if (value == null) default else runCatching { enumValueOf<E>(value) }.getOrDefault(default)

/** Serialisasi JSON manual (org.json bawaan Android) — tanpa library tambahan. */
object Codecs {

    fun encodeGames(list: List<GameEntry>): String {
        val arr = JSONArray()
        list.forEach { g ->
            arr.put(JSONObject().apply {
                put("id", g.id)
                put("name", g.name)
                put("pkg", g.packageName ?: "")
                put("cat", g.category.name)
                put("added", g.addedAt)
                put("last", g.lastPlayedAt)
                put("count", g.launchCount)
                put("brk", g.profile.breakMinutes)
                put("dnd", g.profile.suggestDnd)
                put("gfx", g.profile.graphics.name)
                put("note", g.profile.note)
            })
        }
        return arr.toString()
    }

    fun decodeGames(raw: String?): List<GameEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                GameEntry(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    packageName = o.optString("pkg", "").ifBlank { null },
                    category = enumOr(o.optString("cat"), GameCategory.OTHER),
                    addedAt = o.optLong("added"),
                    lastPlayedAt = o.optLong("last"),
                    launchCount = o.optInt("count"),
                    profile = GameProfile(
                        breakMinutes = o.optInt("brk"),
                        suggestDnd = o.optBoolean("dnd"),
                        graphics = enumOr(o.optString("gfx"), GraphicsPreset.BALANCED),
                        note = o.optString("note", "")
                    )
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encodeSessions(list: List<GameSession>): String {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("name", s.gameName)
                put("start", s.startMillis)
                put("end", s.endMillis)
            })
        }
        return arr.toString()
    }

    fun decodeSessions(raw: String?): List<GameSession> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                GameSession(o.getString("id"), o.getString("name"), o.getLong("start"), o.getLong("end"))
            }
        }.getOrDefault(emptyList())
    }

    private fun JSONObject.putFloat(key: String, v: Float?) {
        put(key, v?.toDouble() ?: JSONObject.NULL)
    }

    private fun JSONObject.floatOrNull(key: String): Float? =
        if (isNull(key)) null else optDouble(key).toFloat()

    fun encodeSamples(list: List<Sample>): String {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().apply {
                put("t", s.t)
                putFloat("ram", s.ram)
                putFloat("bat", s.battery)
                putFloat("tmp", s.tempC)
                putFloat("sto", s.storageUsed)
                putFloat("fps", s.fps)
            })
        }
        return arr.toString()
    }

    fun decodeSamples(raw: String?): List<Sample> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Sample(
                    t = o.getLong("t"),
                    ram = o.floatOrNull("ram"),
                    battery = o.floatOrNull("bat"),
                    tempC = o.floatOrNull("tmp"),
                    storageUsed = o.floatOrNull("sto"),
                    fps = o.floatOrNull("fps")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encodeActive(a: ActiveSession?): String = if (a == null) "" else JSONObject().apply {
        put("name", a.gameName)
        put("gid", a.gameId ?: "")
        put("start", a.startMillis)
        put("brk", a.breakMinutes)
    }.toString()

    fun decodeActive(raw: String?): ActiveSession? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val o = JSONObject(raw)
            ActiveSession(o.getString("name"), o.optString("gid", "").ifBlank { null }, o.getLong("start"), o.optInt("brk"))
        }.getOrNull()
    }
}
