package com.ertigaos.headunit.data

import android.content.Context
import org.json.JSONArray

data class IndiaCity(val name: String, val lat: Double, val lon: Double)

/** Offline Indian major cities coordinate list loaded from assets/data/india_cities.json. */
object IndiaCities {
    @Volatile
    private var cached: List<IndiaCity>? = null

    fun list(ctx: Context): List<IndiaCity> {
        cached?.let { return it }
        val loaded = try {
            val text = ctx.assets.open("data/india_cities.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(text)
            (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                IndiaCity(o.getString("name"), o.getDouble("lat"), o.getDouble("lon"))
            }
        } catch (_: Throwable) {
            listOf(IndiaCity("New Delhi", 28.6139, 77.2090))
        }
        cached = loaded
        return loaded
    }
}
